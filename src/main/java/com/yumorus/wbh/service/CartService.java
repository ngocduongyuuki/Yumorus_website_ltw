package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.cart.CartLineDto;
import com.yumorus.wbh.dto.cart.CartShopGroupDto;
import com.yumorus.wbh.dto.cart.CartViewDto;
import com.yumorus.wbh.entity.CartItem;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.entity.ShopStatus;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.CartItemQueryRepository;
import com.yumorus.wbh.repository.CartItemRepository;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Gio hang luu DB (bang cart_items co san): them / sua so luong / xoa, kiem tra ton kho, nhom theo shop.
 */
@Service
@RequiredArgsConstructor
public class CartService {

    /** Gioi han moi san pham trong 1 gio (chong dat so luong bat thuong). */
    public static final int MAX_PER_ITEM = 99;
    /** So dong toi da trong gio. */
    public static final int MAX_LINES = 50;

    private final CartItemRepository cartItemRepository;
    private final CartItemQueryRepository cartQueryRepository;
    private final UserRepository userRepository;
    private final ProductDetailService productDetailService;

    public record CartSummary(long lines, long quantity) {
    }

    /** Them vao gio: neu da co thi cong don so luong. Tra ve so luong moi cua dong do. */
    @Transactional
    public int add(Long userId, Long productId, Integer quantity) {
        int qty = requireValidQuantity(quantity);
        Product product = productDetailService.requireActiveProduct(productId);
        ensureNotOwnShop(userId, product);
        int stock = stockOf(product);
        if (stock <= 0) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Sản phẩm \"" + product.getName() + "\" đã hết hàng");
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId).orElse(null);
        int current = item == null ? 0 : item.getQuantity();
        int limit = Math.min(stock, MAX_PER_ITEM);
        if (current + qty > limit) {
            int canAdd = Math.max(0, limit - current);
            String msg = current > 0
                    ? "Giỏ hàng đã có " + current + " sản phẩm này. Bạn chỉ có thể thêm tối đa " + canAdd + " nữa (còn " + stock + " trong kho)."
                    : "Chỉ còn " + stock + " sản phẩm trong kho, vui lòng chọn số lượng nhỏ hơn.";
            if (stock > MAX_PER_ITEM && current + qty > MAX_PER_ITEM) {
                msg = "Mỗi sản phẩm chỉ được đặt tối đa " + MAX_PER_ITEM + " trong một giỏ hàng.";
            }
            throw new AppException(HttpStatus.BAD_REQUEST, msg);
        }

        if (item == null) {
            if (cartQueryRepository.countLines(userId) >= MAX_LINES) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Giỏ hàng tối đa " + MAX_LINES + " sản phẩm khác nhau");
            }
            item = CartItem.builder()
                    .user(userRepository.getReferenceById(userId))
                    .product(product)
                    .quantity(qty)
                    .createdAt(LocalDateTime.now())
                    .build();
        } else {
            item.setQuantity(current + qty);
        }
        cartItemRepository.save(item);
        return item.getQuantity();
    }

    /** Sua so luong 1 dong (chi chu gio moi sua duoc). */
    @Transactional
    public void updateQuantity(Long userId, Long itemId, Integer quantity) {
        int qty = requireValidQuantity(quantity);
        CartItem item = requireOwned(userId, itemId);
        Product product = item.getProduct();
        if (!isShopActive(product.getShop())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Shop của sản phẩm này đang tạm ngừng bán");
        }
        int stock = stockOf(product);
        if (stock <= 0) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Sản phẩm \"" + product.getName() + "\" đã hết hàng, vui lòng xóa khỏi giỏ");
        }
        int limit = Math.min(stock, MAX_PER_ITEM);
        if (qty > limit) {
            throw new AppException(HttpStatus.BAD_REQUEST, stock < MAX_PER_ITEM
                    ? "Chỉ còn " + stock + " sản phẩm \"" + product.getName() + "\" trong kho"
                    : "Mỗi sản phẩm chỉ được đặt tối đa " + MAX_PER_ITEM);
        }
        item.setQuantity(qty);
        cartItemRepository.save(item);
    }

    @Transactional
    public void remove(Long userId, Long itemId) {
        cartItemRepository.delete(requireOwned(userId, itemId));
    }

    /** Xoa tat ca san pham cua 1 shop khoi gio. */
    @Transactional
    public int removeShop(Long userId, Long shopId) {
        List<CartItem> items = cartQueryRepository.findCartWithProducts(userId).stream()
                .filter(ci -> Objects.equals(ci.getProduct().getShop().getId(), shopId)).toList();
        cartItemRepository.deleteAll(items);
        return items.size();
    }

    /** Xoa cac dong het hang / shop ngung ban. */
    @Transactional
    public int removeUnavailable(Long userId) {
        List<CartItem> items = cartQueryRepository.findCartWithProducts(userId).stream()
                .filter(ci -> !isShopActive(ci.getProduct().getShop()) || stockOf(ci.getProduct()) <= 0).toList();
        cartItemRepository.deleteAll(items);
        return items.size();
    }

    @Transactional
    public void clear(Long userId) {
        cartItemRepository.deleteAll(cartQueryRepository.findCartWithProducts(userId));
    }

    @Transactional(readOnly = true)
    public CartSummary summary(Long userId) {
        if (userId == null) {
            return new CartSummary(0, 0);
        }
        return new CartSummary(cartQueryRepository.countLines(userId), cartQueryRepository.sumQuantity(userId));
    }

    @Transactional(readOnly = true)
    public int quantityInCart(Long userId, Long productId) {
        if (userId == null) {
            return 0;
        }
        return cartItemRepository.findByUserIdAndProductId(userId, productId).map(CartItem::getQuantity).orElse(0);
    }

    /** Gio hang nhom theo shop (giu thu tu shop xuat hien). */
    @Transactional(readOnly = true)
    public CartViewDto view(Long userId) {
        Map<Long, List<CartLineDto>> lines = new LinkedHashMap<>();
        Map<Long, Shop> shops = new LinkedHashMap<>();
        for (CartItem ci : cartQueryRepository.findCartWithProducts(userId)) {
            Shop shop = ci.getProduct().getShop();
            shops.putIfAbsent(shop.getId(), shop);
            lines.computeIfAbsent(shop.getId(), k -> new ArrayList<>()).add(toLine(ci));
        }
        List<CartShopGroupDto> groups = new ArrayList<>();
        shops.forEach((id, shop) -> groups.add(CartShopGroupDto.builder()
                .shopId(id)
                .shopName(shop.getName())
                .shopLogo(shop.getLogoUrl())
                .lines(lines.get(id))
                .build()));
        return new CartViewDto(groups);
    }

    /** Lay cac dong gio hang theo id (dung cho trang thanh toan). Bo qua id khong thuoc nguoi dung. */
    @Transactional(readOnly = true)
    public List<CartItem> itemsForCheckout(Long userId, List<Long> itemIds) {
        if (itemIds == null || itemIds.isEmpty()) {
            return List.of();
        }
        return cartQueryRepository.findCartWithProducts(userId).stream()
                .filter(ci -> itemIds.contains(ci.getId())).toList();
    }

    // ------------------------------------------------------------------

    private CartLineDto toLine(CartItem ci) {
        Product p = ci.getProduct();
        int stock = stockOf(p);
        boolean shopActive = isShopActive(p.getShop());
        boolean available = shopActive && stock > 0;
        int max = Math.max(0, Math.min(stock, MAX_PER_ITEM));
        String warning = null;
        if (!shopActive) {
            warning = "Shop đang tạm ngừng bán";
        } else if (stock <= 0) {
            warning = "Sản phẩm đã hết hàng";
        } else if (ci.getQuantity() > max) {
            warning = "Chỉ còn " + stock + " sản phẩm, vui lòng giảm số lượng";
        } else if (stock <= 5) {
            warning = "Sắp hết hàng (còn " + stock + ")";
        }
        return CartLineDto.builder()
                .itemId(ci.getId())
                .productId(p.getId())
                .name(p.getName())
                .imageUrl(p.getImageLocation() != null && !p.getImageLocation().isBlank()
                        ? p.getImageLocation() : CatalogService.DEFAULT_IMAGE)
                .unitPrice(p.getPriceAfterDiscount())
                .originalPrice(p.getPrice())
                .discount(p.getDiscount() == null ? 0 : p.getDiscount())
                .quantity(ci.getQuantity())
                .stock(stock)
                .maxQuantity(max)
                .available(available)
                .warning(warning)
                .build();
    }

    private CartItem requireOwned(Long userId, Long itemId) {
        if (itemId == null) {
            throw new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng");
        }
        return cartQueryRepository.findOwned(itemId, userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"));
    }

    private static int requireValidQuantity(Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Số lượng phải từ 1 trở lên");
        }
        if (quantity > MAX_PER_ITEM) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mỗi sản phẩm chỉ được đặt tối đa " + MAX_PER_ITEM);
        }
        return quantity;
    }

    private static void ensureNotOwnShop(Long userId, Product product) {
        Shop shop = product.getShop();
        if (shop != null && shop.getOwner() != null && Objects.equals(shop.getOwner().getId(), userId)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Bạn không thể mua sản phẩm của chính shop mình");
        }
    }

    static int stockOf(Product p) {
        return p.getQuantity() == null ? 0 : p.getQuantity();
    }

    static boolean isShopActive(Shop shop) {
        return shop != null && shop.getStatus() == ShopStatus.ACTIVE;
    }
}
