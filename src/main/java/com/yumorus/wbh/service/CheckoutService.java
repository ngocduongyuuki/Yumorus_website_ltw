package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.cart.CartLineDto;
import com.yumorus.wbh.dto.cart.CartShopGroupDto;
import com.yumorus.wbh.dto.cart.CartViewDto;
import com.yumorus.wbh.dto.checkout.CheckoutForm;
import com.yumorus.wbh.dto.checkout.CheckoutGroupDto;
import com.yumorus.wbh.entity.*;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Thanh toan: chon dia chi, nha van chuyen, voucher theo shop, COD / VNPAY.
 * Moi shop tao 1 don rieng (Order.shop). Tru ton kho co khoa ban ghi; huy thanh toan VNPAY -> hoan kho.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckoutService {

    public static final String COD = "COD";
    public static final String VNPAY = "VNPAY";
    public static final int MAX_ITEMS = CartService.MAX_LINES;
    public static final int NOTE_MAX = 255;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_FMT = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private final CartService cartService;
    private final CartItemQueryRepository cartQueryRepository;
    private final CartItemRepository cartItemRepository;
    private final CheckoutProductRepository checkoutProductRepository;
    private final OrderRepository orderRepository;
    private final OrderPaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final AddressService addressService;
    private final ShippingCarrierService carrierService;
    private final VoucherService voucherService;
    private final VoucherRepository voucherRepository;
    private final NotificationService notificationService;

    public record PlaceResult(String txnRef, List<Long> orderIds, BigDecimal total, String paymentMethod) {
    }

    public record VoucherCheck(BigDecimal subtotal, BigDecimal discount, String code) {
    }

    // ------------------------------------------------------------------ Hien thi trang thanh toan

    /** Cac nhom (shop) cua nhung san pham duoc chon. Bao loi neu co san pham khong mua duoc. */
    @Transactional(readOnly = true)
    public List<CheckoutGroupDto> preview(Long userId, List<Long> itemIds) {
        List<Long> ids = normalizeIds(itemIds);
        CartViewDto cart = cartService.view(userId);
        List<CheckoutGroupDto> groups = new ArrayList<>();
        int found = 0;
        for (CartShopGroupDto g : cart.groups()) {
            List<CartLineDto> lines = g.getLines().stream().filter(l -> ids.contains(l.getItemId())).toList();
            if (lines.isEmpty()) {
                continue;
            }
            for (CartLineDto l : lines) {
                if (!l.isCheckoutable()) {
                    throw new AppException(HttpStatus.BAD_REQUEST, "\"" + l.getName() + "\": "
                            + (l.getWarning() != null ? l.getWarning() : "không thể thanh toán"));
                }
            }
            found += lines.size();
            BigDecimal subtotal = lines.stream().map(CartLineDto::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            groups.add(CheckoutGroupDto.builder()
                    .shopId(g.getShopId())
                    .shopName(g.getShopName())
                    .lines(lines)
                    .subtotal(subtotal)
                    .vouchers(usableVouchers(g.getShopId(), subtotal))
                    .build());
        }
        if (found != ids.size()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Giỏ hàng đã thay đổi, vui lòng chọn lại sản phẩm");
        }
        return groups;
    }

    /** Kiem tra ma giam gia cua 1 shop voi cac san pham dang chon (AJAX). */
    @Transactional(readOnly = true)
    public VoucherCheck checkVoucher(Long userId, List<Long> itemIds, Long shopId, String code) {
        if (!StringUtils.hasText(code)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng nhập mã giảm giá");
        }
        String c = code.trim();
        if (c.length() > 30 || !c.matches("[A-Za-z0-9_-]+")) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mã giảm giá không hợp lệ");
        }
        CheckoutGroupDto group = preview(userId, itemIds).stream()
                .filter(g -> Objects.equals(g.getShopId(), shopId)).findFirst()
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Shop không có trong đơn hàng"));
        BigDecimal discount = voucherService.calculateDiscount(shopId, c, group.getSubtotal());
        return new VoucherCheck(group.getSubtotal(), discount, c.toUpperCase());
    }

    private List<Voucher> usableVouchers(Long shopId, BigDecimal subtotal) {
        return voucherService.list(shopId).stream()
                .filter(Voucher::isUsable)
                .sorted(Comparator.comparing(Voucher::getMinOrderValue))
                .limit(5)
                .toList();
    }

    // ------------------------------------------------------------------ Dat hang

    @Transactional
    public PlaceResult place(Long userId, CheckoutForm form, boolean vnpayReady) {
        List<Long> ids = normalizeIds(form.getItems());
        String method = form.getPaymentMethod() == null ? "" : form.getPaymentMethod().trim().toUpperCase();
        if (!COD.equals(method) && !VNPAY.equals(method)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn phương thức thanh toán");
        }
        if (VNPAY.equals(method) && !vnpayReady) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Thanh toán VNPAY chưa được cấu hình, vui lòng chọn COD");
        }
        if (form.getAddressId() == null) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn địa chỉ nhận hàng");
        }
        String note = form.getNote() == null ? null : form.getNote().trim();
        if (note != null && note.length() > NOTE_MAX) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Ghi chú tối đa " + NOTE_MAX + " ký tự");
        }
        Address address = addressService.get(userId, form.getAddressId());
        ShippingCarrier carrier = carrierService.requireActive(form.getCarrierId());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ"));

        // 1. Lay dung cac dong gio hang cua nguoi dung
        List<CartItem> items = cartQueryRepository.findCartWithProducts(userId).stream()
                .filter(ci -> ids.contains(ci.getId())).toList();
        if (items.size() != ids.size()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Giỏ hàng đã thay đổi, vui lòng kiểm tra lại");
        }

        // 2. Khoa san pham + kiem tra ton kho tai thoi diem dat
        Map<Long, Product> locked = new HashMap<>();
        checkoutProductRepository.lockForCheckout(items.stream().map(ci -> ci.getProduct().getId()).toList())
                .forEach(p -> locked.put(p.getId(), p));
        Map<Long, List<CartItem>> byShop = new LinkedHashMap<>();
        for (CartItem ci : items) {
            Product p = locked.get(ci.getProduct().getId());
            if (p == null || !CartService.isShopActive(p.getShop())) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Sản phẩm \"" + ci.getProduct().getName() + "\" đã ngừng kinh doanh");
            }
            if (p.getShop().getOwner() != null && Objects.equals(p.getShop().getOwner().getId(), userId)) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Bạn không thể mua sản phẩm của chính shop mình");
            }
            int stock = CartService.stockOf(p);
            if (ci.getQuantity() < 1 || ci.getQuantity() > stock) {
                throw new AppException(HttpStatus.BAD_REQUEST, stock <= 0
                        ? "Sản phẩm \"" + p.getName() + "\" vừa hết hàng"
                        : "Sản phẩm \"" + p.getName() + "\" chỉ còn " + stock + ", vui lòng cập nhật giỏ hàng");
            }
            byShop.computeIfAbsent(p.getShop().getId(), k -> new ArrayList<>()).add(ci);
        }

        // 3. Tao don theo tung shop
        String txnRef = newTxnRef();
        String[] names = splitName(address.getReceiverName());
        List<Order> orders = new ArrayList<>();
        List<String[]> usedVouchers = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (Map.Entry<Long, List<CartItem>> e : byShop.entrySet()) {
            Long shopId = e.getKey();
            Shop shop = locked.get(e.getValue().get(0).getProduct().getId()).getShop();
            Order order = Order.builder()
                    .user(user)
                    .shop(shop)
                    .firstName(names[1])
                    .lastName(names[0])
                    .email(user.getEmail())
                    .phone(address.getPhone())
                    .address(truncate(address.getDetailAddress() + ", " + address.getWard() + ", " + address.getDistrict(), 200))
                    .country("Việt Nam")
                    .province(truncate(address.getProvince(), 100))
                    .shippingProvince(truncate(address.getProvince(), 100))
                    .shippingFee(carrier.getFee())
                    .paymentMethod(method)
                    .customerTier(user.getTier() == null ? "Regular" : user.getTier())
                    .orderStatus(OrderStatus.PENDING)
                    .dateOrdered(LocalDateTime.now())
                    .totalCost(BigDecimal.ZERO)
                    .build();

            BigDecimal subtotal = BigDecimal.ZERO;
            for (CartItem ci : e.getValue()) {
                Product p = locked.get(ci.getProduct().getId());
                BigDecimal unit = p.getPriceAfterDiscount();
                order.getOrderDetails().add(OrderDetail.builder()
                        .order(order).product(p).quantity(ci.getQuantity())
                        .unitPrice(unit).discount(p.getDiscount() == null ? 0 : p.getDiscount())
                        .build());
                subtotal = subtotal.add(unit.multiply(BigDecimal.valueOf(ci.getQuantity())));
                // tru ton kho (2 cot giong cach VendorOrderService hoan kho)
                p.setQuantity(CartService.stockOf(p) - ci.getQuantity());
                p.setStockQuantity(Math.max(0, (p.getStockQuantity() == null ? 0 : p.getStockQuantity()) - ci.getQuantity()));
            }

            String code = form.getVouchers() == null ? null : form.getVouchers().get(shopId);
            BigDecimal discount = BigDecimal.ZERO;
            String appliedCode = null;
            if (StringUtils.hasText(code)) {
                try {
                    discount = voucherService.calculateDiscount(shopId, code.trim(), subtotal);
                } catch (AppException ex) {
                    throw new AppException(HttpStatus.BAD_REQUEST, "Shop " + shop.getName() + ": " + ex.getMessage());
                }
                appliedCode = code.trim().toUpperCase();
                usedVouchers.add(new String[]{String.valueOf(shopId), code.trim()});
            }
            BigDecimal total = subtotal.subtract(discount).add(carrier.getFee()).max(BigDecimal.ZERO);
            order.setTotalCost(total);
            Order saved = orderRepository.save(order);
            orders.add(saved);
            grandTotal = grandTotal.add(total);

            paymentRepository.save(OrderPayment.builder()
                    .order(saved)
                    .txnRef(txnRef)
                    .paymentMethod(method)
                    .paymentStatus(COD.equals(method) ? PaymentStatus.UNPAID : PaymentStatus.PENDING)
                    .carrierId(carrier.getId())
                    .carrierName(carrier.getName())
                    .subtotal(subtotal)
                    .voucherCode(appliedCode)
                    .discountAmount(discount)
                    .note(StringUtils.hasText(note) ? note : null)
                    .build());
        }

        // 4. Danh dau voucher da dung + xoa khoi gio
        for (String[] v : usedVouchers) {
            voucherService.markUsed(Long.valueOf(v[0]), v[1]);
        }
        cartItemRepository.deleteAll(items);

        // 5. Bao shop co don moi (sau khi luu DB thanh cong). VNPAY: bao sau khi thanh toan xong.
        if (COD.equals(method)) {
            notifyAfterCommit(orders);
        }
        return new PlaceResult(txnRef, orders.stream().map(Order::getId).toList(), grandTotal, method);
    }

    // ------------------------------------------------------------------ Ket qua VNPAY

    /**
     * Ghi nhan ket qua VNPAY (goi tu ReturnUrl/IPN, chay nhieu lan van an toan).
     * Thanh cong -> PAID + bao shop. That bai -> FAILED, huy don, hoan kho, tra san pham ve gio.
     * Tra ve danh sach thanh toan sau khi cap nhat (rong neu txnRef khong ton tai).
     */
    @Transactional
    public List<OrderPayment> applyVnpayResult(String txnRef, BigDecimal paidAmount, boolean success,
                                               String responseCode, String transactionNo) {
        List<OrderPayment> payments = paymentRepository.findByTxnRefWithOrder(txnRef == null ? "" : txnRef);
        if (payments.isEmpty() || !VNPAY.equals(payments.get(0).getPaymentMethod())) {
            return List.of();
        }
        if (payments.stream().anyMatch(p -> p.getPaymentStatus() != PaymentStatus.PENDING)) {
            return payments; // da xu ly truoc do
        }
        BigDecimal expected = payments.stream().map(p -> p.getOrder().getTotalCost()).reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean amountOk = paidAmount != null && paidAmount.compareTo(expected) == 0;
        boolean ok = success && amountOk;
        if (success && !amountOk) {
            log.warn("VNPAY txn {}: so tien {} khac so tien don {}", txnRef, paidAmount, expected);
        }
        List<Order> orders = new ArrayList<>();
        for (OrderPayment p : payments) {
            p.setGatewayResponseCode(responseCode);
            p.setGatewayTransactionNo(transactionNo);
            Order o = p.getOrder();
            if (ok) {
                p.setPaymentStatus(PaymentStatus.PAID);
                p.setPaidAt(LocalDateTime.now());
            } else {
                p.setPaymentStatus(PaymentStatus.FAILED);
                cancelUnpaid(o, "Thanh toán VNPAY không thành công: " + VnpayService.describe(responseCode));
            }
            orders.add(o);
        }
        paymentRepository.saveAll(payments);
        if (ok) {
            notifyAfterCommit(orders);
        }
        return payments;
    }

    /** Don cua lan thanh toan (chi chu don xem duoc). */
    @Transactional(readOnly = true)
    public List<OrderPayment> paymentsOf(Long userId, String txnRef) {
        List<OrderPayment> list = paymentRepository.findByTxnRefWithOrder(txnRef == null ? "" : txnRef);
        if (list.isEmpty() || list.get(0).getOrder().getUser() == null
                || !Objects.equals(list.get(0).getOrder().getUser().getId(), userId)) {
            throw new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        }
        list.forEach(p -> p.getOrder().getOrderDetails().size()); // nap chi tiet de hien thi
        return list;
    }

    private void cancelUnpaid(Order order, String reason) {
        cancelAndRestock(order, reason, true);
    }

    /** Huy don dang "Cho xac nhan": hoan ton kho, (tuy chon) tra san pham ve gio. */
    @Transactional
    public void cancelAndRestock(Order order, String reason, boolean backToCart) {
        if (order.getOrderStatus() != OrderStatus.PENDING) {
            return;
        }
        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setCancelReason(truncate(reason, 255));
        for (OrderDetail d : order.getOrderDetails()) {
            Product p = d.getProduct();
            p.setQuantity(CartService.stockOf(p) + d.getQuantity());
            p.setStockQuantity((p.getStockQuantity() == null ? 0 : p.getStockQuantity()) + d.getQuantity());
            // tra san pham ve gio de nguoi mua thanh toan lai
            if (backToCart && order.getUser() != null) {
                CartItem ci = cartItemRepository.findByUserIdAndProductId(order.getUser().getId(), p.getId())
                        .orElseGet(() -> CartItem.builder().user(order.getUser()).product(p).quantity(0)
                                .createdAt(LocalDateTime.now()).build());
                ci.setQuantity(Math.min(CartService.MAX_PER_ITEM, ci.getQuantity() + d.getQuantity()));
                cartItemRepository.save(ci);
            }
        }
        orderRepository.save(order);
    }

    /**
     * Thanh toan lai don VNPAY chua tra tien: cap ma giao dich moi cho ca nhom don (VNPAY khong nhan trung TxnRef).
     */
    @Transactional
    public PlaceResult prepareRepay(Long userId, Long orderId, boolean vnpayReady) {
        if (!vnpayReady) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Cổng VNPAY chưa được cấu hình");
        }
        OrderPayment pay = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        Order o = pay.getOrder();
        if (o.getUser() == null || !Objects.equals(o.getUser().getId(), userId)) {
            throw new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        }
        if (!VNPAY.equals(pay.getPaymentMethod()) || pay.getPaymentStatus() != PaymentStatus.PENDING
                || o.getOrderStatus() != OrderStatus.PENDING) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Đơn hàng này không cần thanh toán lại");
        }
        List<OrderPayment> group = paymentRepository.findByTxnRefWithOrder(pay.getTxnRef()).stream()
                .filter(p -> p.getPaymentStatus() == PaymentStatus.PENDING
                        && p.getOrder().getOrderStatus() == OrderStatus.PENDING).toList();
        String ref = newTxnRef();
        BigDecimal total = BigDecimal.ZERO;
        for (OrderPayment p : group) {
            p.setTxnRef(ref);
            p.setCreatedAt(LocalDateTime.now());
            total = total.add(p.getOrder().getTotalCost());
        }
        paymentRepository.saveAll(group);
        return new PlaceResult(ref, group.stream().map(p -> p.getOrder().getId()).toList(), total, VNPAY);
    }

    // ------------------------------------------------------------------ Tien ich

    private void notifyAfterCommit(List<Order> orders) {
        Runnable send = () -> orders.forEach(o -> {
            try {
                notificationService.notifyNewOrder(o);
            } catch (RuntimeException ex) {
                log.warn("Không gửi được thông báo đơn #{}: {}", o.getId(), ex.getMessage());
            }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    static List<Long> normalizeIds(List<Long> itemIds) {
        if (itemIds == null) {
            itemIds = List.of();
        }
        List<Long> ids = itemIds.stream().filter(Objects::nonNull).filter(id -> id > 0).distinct().toList();
        if (ids.isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn ít nhất 1 sản phẩm để thanh toán");
        }
        if (ids.size() > MAX_ITEMS) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mỗi lần thanh toán tối đa " + MAX_ITEMS + " sản phẩm");
        }
        return ids;
    }

    /** "Nguyen Minh Anh" -> [ho = "Nguyen", ten = "Minh Anh"] (Order luu lastName + firstName). */
    static String[] splitName(String full) {
        String s = full == null ? "" : full.trim().replaceAll("\\s+", " ");
        int i = s.indexOf(' ');
        if (i < 0) {
            return new String[]{truncate(s.isEmpty() ? "Khách" : s, 50), "."};
        }
        return new String[]{truncate(s.substring(0, i), 50), truncate(s.substring(i + 1), 50)};
    }

    private String newTxnRef() {
        String ref;
        do {
            ref = "YM" + LocalDateTime.now().format(REF_FMT) + String.format("%04d", RANDOM.nextInt(10_000));
        } while (paymentRepository.existsByTxnRef(ref));
        return ref;
    }

    private static String truncate(String s, int max) {
        return s == null ? null : (s.length() <= max ? s : s.substring(0, max));
    }
}
