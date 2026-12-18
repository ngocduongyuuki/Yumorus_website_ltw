package com.yumorus.wbh.controller;

import com.yumorus.wbh.dto.auth.VerifyOtpRequest;
import com.yumorus.wbh.dto.form.RegisterForm;
import com.yumorus.wbh.dto.form.ResetPasswordForm;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Cac trang xac thuc (Thymeleaf): dang nhap, dang ky + OTP, quen / dat lai mat khau.
 * POST /login va POST /logout do Spring Security xu ly (xem SecurityConfig).
 */
@Controller
@RequiredArgsConstructor
public class AuthPageController {

    private final AuthService authService;

    // ---------- Dang nhap ----------
    @GetMapping("/login")
    public String login(Model model) {
        if (isLoggedIn()) {
            return "redirect:/";
        }
        model.addAttribute("pageTitle", "Đăng nhập");
        return "auth/login";
    }

    // ---------- Dang ky ----------
    @GetMapping("/register")
    public String registerForm(Model model) {
        if (isLoggedIn()) {
            return "redirect:/";
        }
        model.addAttribute("form", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result,
                           Model model, RedirectAttributes ra) {
        if (!result.hasFieldErrors("confirmPassword") && form.getPassword() != null
                && !form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Mật khẩu nhập lại không khớp");
        }
        if (result.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.register(form.toRequest());
        } catch (AppException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register";
        }
        ra.addAttribute("email", form.getEmail().trim().toLowerCase());
        ra.addFlashAttribute("success", "Đăng ký thành công! Mã OTP 6 số đã được gửi tới email của bạn.");
        return "redirect:/verify-otp";
    }

    // ---------- Xac thuc OTP dang ky ----------
    @GetMapping("/verify-otp")
    public String verifyOtpForm(@RequestParam(required = false) String email, Model model) {
        model.addAttribute("email", email);
        return "auth/verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(@RequestParam String email, @RequestParam String otp, Model model, RedirectAttributes ra) {
        try {
            authService.verifyRegisterOtp(new VerifyOtpRequest(email, otp == null ? "" : otp.trim()));
        } catch (AppException e) {
            model.addAttribute("email", email);
            model.addAttribute("error", e.getMessage());
            return "auth/verify-otp";
        }
        ra.addFlashAttribute("success", "Kích hoạt tài khoản thành công! Mời bạn đăng nhập.");
        return "redirect:/login";
    }

    @PostMapping("/resend-otp")
    public String resendOtp(@RequestParam String email, RedirectAttributes ra) {
        try {
            authService.resendRegisterOtp(email);
            ra.addFlashAttribute("success", "Đã gửi lại mã OTP mới tới email của bạn.");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        ra.addAttribute("email", email);
        return "redirect:/verify-otp";
    }

    // ---------- Quen mat khau ----------
    @GetMapping("/forgot-password")
    public String forgotPasswordForm() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam String email, Model model, RedirectAttributes ra) {
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            model.addAttribute("error", "Email không hợp lệ");
            return "auth/forgot-password";
        }
        try {
            authService.forgotPassword(email);
        } catch (AppException e) {
            model.addAttribute("email", email);
            model.addAttribute("error", e.getMessage());
            return "auth/forgot-password";
        }
        ra.addAttribute("email", email.trim().toLowerCase());
        ra.addFlashAttribute("success",
                "Nếu email tồn tại trong hệ thống, mã OTP đặt lại mật khẩu đã được gửi tới email đó.");
        return "redirect:/reset-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordForm(@RequestParam(required = false) String email, Model model) {
        ResetPasswordForm form = new ResetPasswordForm();
        form.setEmail(email);
        model.addAttribute("form", form);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@Valid @ModelAttribute("form") ResetPasswordForm form, BindingResult result,
                                Model model, RedirectAttributes ra) {
        if (!result.hasFieldErrors("confirmPassword") && form.getNewPassword() != null
                && !form.getNewPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Mật khẩu nhập lại không khớp");
        }
        if (result.hasErrors()) {
            return "auth/reset-password";
        }
        try {
            authService.resetPassword(form.toRequest());
        } catch (AppException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/reset-password";
        }
        ra.addFlashAttribute("success", "Đặt lại mật khẩu thành công! Mời bạn đăng nhập bằng mật khẩu mới.");
        return "redirect:/login";
    }

    private static boolean isLoggedIn() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }
}
