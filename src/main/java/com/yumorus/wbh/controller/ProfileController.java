package com.yumorus.wbh.controller;

import com.yumorus.wbh.dto.form.AddressForm;
import com.yumorus.wbh.dto.form.ChangePasswordForm;
import com.yumorus.wbh.dto.form.ProfileForm;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.AuthenticationRefresher;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.AddressService;
import com.yumorus.wbh.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Trang ho so ca nhan: sua thong tin, doi mat khau, quan ly nhieu dia chi nhan hang. */
@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;
    private final AddressService addressService;
    private final AuthenticationRefresher authenticationRefresher;

    @GetMapping
    public String profile(@AuthenticationPrincipal UserPrincipal me, Model model) {
        User user = profileService.getUser(me.getId());
        if (!model.containsAttribute("profileForm")) {
            ProfileForm form = new ProfileForm();
            form.setFullName(user.getFullName());
            form.setPhone(user.getPhone());
            model.addAttribute("profileForm", form);
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new ChangePasswordForm());
        }
        model.addAttribute("user", user);
        model.addAttribute("activeTab", "info");
        return "profile/index";
    }

    @PostMapping
    public String updateProfile(@AuthenticationPrincipal UserPrincipal me,
                                @Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult result,
                                Model model, RedirectAttributes ra,
                                HttpServletRequest request, HttpServletResponse response) {
        if (result.hasErrors()) {
            model.addAttribute("user", profileService.getUser(me.getId()));
            model.addAttribute("passwordForm", new ChangePasswordForm());
            model.addAttribute("activeTab", "info");
            return "profile/index";
        }
        User user = profileService.updateProfile(me.getId(), form);
        authenticationRefresher.refresh(user, request, response); // cap nhat ten tren header
        ra.addFlashAttribute("success", "Cập nhật thông tin thành công");
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(@AuthenticationPrincipal UserPrincipal me,
                                 @Valid @ModelAttribute("passwordForm") ChangePasswordForm form, BindingResult result,
                                 Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                profileService.changePassword(me.getId(), form);
                ra.addFlashAttribute("success", "Đổi mật khẩu thành công");
                return "redirect:/profile";
            } catch (AppException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        User user = profileService.getUser(me.getId());
        ProfileForm profileForm = new ProfileForm();
        profileForm.setFullName(user.getFullName());
        profileForm.setPhone(user.getPhone());
        model.addAttribute("profileForm", profileForm);
        model.addAttribute("user", user);
        model.addAttribute("activeTab", "password");
        return "profile/index";
    }

    // ===================== DIA CHI NHAN HANG =====================

    @GetMapping("/addresses")
    public String addresses(@AuthenticationPrincipal UserPrincipal me, Model model) {
        model.addAttribute("addresses", addressService.list(me.getId()));
        if (!model.containsAttribute("addressForm")) {
            model.addAttribute("addressForm", new AddressForm());
        }
        model.addAttribute("maxAddresses", AddressService.MAX_ADDRESSES);
        return "profile/addresses";
    }

    @GetMapping("/addresses/{id}/edit")
    public String editAddress(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, Model model) {
        model.addAttribute("addressForm", AddressForm.from(addressService.get(me.getId(), id)));
        return addresses(me, model);
    }

    @PostMapping("/addresses")
    public String saveAddress(@AuthenticationPrincipal UserPrincipal me,
                              @Valid @ModelAttribute("addressForm") AddressForm form, BindingResult result,
                              Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return addresses(me, model);
        }
        try {
            if (form.getId() == null) {
                addressService.create(me.getId(), form);
                ra.addFlashAttribute("success", "Đã thêm địa chỉ mới");
            } else {
                addressService.update(me.getId(), form.getId(), form);
                ra.addFlashAttribute("success", "Đã cập nhật địa chỉ");
            }
        } catch (AppException e) {
            model.addAttribute("error", e.getMessage());
            return addresses(me, model);
        }
        return "redirect:/profile/addresses";
    }

    @PostMapping("/addresses/{id}/default")
    public String setDefault(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, RedirectAttributes ra) {
        addressService.setDefault(me.getId(), id);
        ra.addFlashAttribute("success", "Đã đặt làm địa chỉ mặc định");
        return "redirect:/profile/addresses";
    }

    @PostMapping("/addresses/{id}/delete")
    public String deleteAddress(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, RedirectAttributes ra) {
        addressService.delete(me.getId(), id);
        ra.addFlashAttribute("success", "Đã xóa địa chỉ");
        return "redirect:/profile/addresses";
    }
}
