package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.dto.checkout.CheckoutForm;
import com.yumorus.wbh.dto.checkout.CheckoutGroupDto;
import com.yumorus.wbh.dto.form.AddressForm;
import com.yumorus.wbh.entity.Address;
import com.yumorus.wbh.entity.OrderPayment;
import com.yumorus.wbh.entity.ShippingCarrier;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.AddressService;
import com.yumorus.wbh.service.CheckoutService;
import com.yumorus.wbh.service.ShippingCarrierService;
import com.yumorus.wbh.service.VnpayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Trang Thanh toan cua User. */
@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final AddressService addressService;
    private final ShippingCarrierService carrierService;
    private final VnpayService vnpayService;

    @GetMapping("/checkout")
    public String checkout(@AuthenticationPrincipal UserPrincipal me,
                           @RequestParam(name = "items", required = false) List<Long> items,
                           Model model, RedirectAttributes ra) {
        List<CheckoutGroupDto> groups;
        try {
            groups = checkoutService.preview(me.getId(), items);
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/cart";
        }
        List<Address> addresses = addressService.list(me.getId());
        List<ShippingCarrier> carriers = carrierService.activeCarriers();
        if (carriers.isEmpty()) {
            ra.addFlashAttribute("error", "Hiện chưa có nhà vận chuyển hoạt động, vui lòng thử lại sau");
            return "redirect:/cart";
        }
        Long selectedAddress = model.containsAttribute("selectedAddressId") ? (Long) model.getAttribute("selectedAddressId")
                : addresses.stream().filter(Address::isDefaultAddress).map(Address::getId).findFirst()
                .orElse(addresses.isEmpty() ? null : addresses.get(0).getId());

        model.addAttribute("pageTitle", "Thanh toán");
        model.addAttribute("groups", groups);
        model.addAttribute("items", groups.stream().flatMap(g -> g.getLines().stream()).map(l -> l.getItemId()).toList());
        model.addAttribute("subtotal", groups.stream().map(CheckoutGroupDto::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("addresses", addresses);
        model.addAttribute("selectedAddressId", selectedAddress);
        model.addAttribute("canAddAddress", addresses.size() < AddressService.MAX_ADDRESSES);
        model.addAttribute("carriers", carriers);
        model.addAttribute("vnpayReady", vnpayService.isConfigured());
        if (!model.containsAttribute("addressForm")) {
            model.addAttribute("addressForm", new AddressForm());
        }
        return "user/checkout";
    }

    /** Them nhanh dia chi ngay tren trang thanh toan (dung lai AddressService cua phan he Profile). */
    @PostMapping("/checkout/address")
    public String addAddress(@AuthenticationPrincipal UserPrincipal me,
                             @RequestParam(name = "items", required = false) List<Long> items,
                             @Valid @ModelAttribute("addressForm") AddressForm form, BindingResult binding,
                             RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.addressForm", binding);
            ra.addFlashAttribute("addressForm", form);
            ra.addFlashAttribute("openAddressModal", true);
            ra.addFlashAttribute("error", "Vui lòng kiểm tra lại thông tin địa chỉ");
            return redirectToCheckout(items);
        }
        try {
            Address a = addressService.create(me.getId(), form);
            ra.addFlashAttribute("selectedAddressId", a.getId());
            ra.addFlashAttribute("success", "Đã thêm địa chỉ nhận hàng");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return redirectToCheckout(items);
    }

    @PostMapping("/checkout/place")
    public String place(@AuthenticationPrincipal UserPrincipal me, @ModelAttribute CheckoutForm form,
                        HttpServletRequest request, RedirectAttributes ra) {
        CheckoutService.PlaceResult result;
        try {
            result = checkoutService.place(me.getId(), form, vnpayService.isConfigured());
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
            ra.addFlashAttribute("selectedAddressId", form.getAddressId());
            return redirectToCheckout(form.getItems());
        }
        if (CheckoutService.VNPAY.equals(result.paymentMethod())) {
            String url = vnpayService.buildPaymentUrl(result.txnRef(), result.total(),
                    "Thanh toan don hang YUMORUS " + result.txnRef(), request);
            return "redirect:" + url;
        }
        return "redirect:/checkout/result/" + result.txnRef();
    }

    @GetMapping("/checkout/result/{txnRef:[A-Za-z0-9]{6,40}}")
    public String result(@AuthenticationPrincipal UserPrincipal me, @PathVariable String txnRef, Model model) {
        List<OrderPayment> payments = checkoutService.paymentsOf(me.getId(), txnRef);
        model.addAttribute("pageTitle", "Kết quả đặt hàng");
        model.addAttribute("payments", payments);
        model.addAttribute("txnRef", txnRef);
        model.addAttribute("paymentMethod", payments.get(0).getPaymentMethod());
        model.addAttribute("paymentStatus", payments.get(0).getPaymentStatus());
        model.addAttribute("total", payments.stream().map(p -> p.getOrder().getTotalCost()).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("gatewayMessage", payments.get(0).getGatewayResponseCode() == null ? null
                : VnpayService.describe(payments.get(0).getGatewayResponseCode()));
        return "user/checkout-result";
    }

    static String redirectToCheckout(List<Long> items) {
        UriComponentsBuilder b = UriComponentsBuilder.fromPath("/checkout");
        if (items != null) {
            items.stream().filter(Objects::nonNull).distinct().limit(CheckoutService.MAX_ITEMS).forEach(i -> b.queryParam("items", i));
        }
        return "redirect:" + b.toUriString();
    }
}
