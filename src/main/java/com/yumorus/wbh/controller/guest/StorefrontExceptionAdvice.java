package com.yumorus.wbh.controller.guest;

import com.yumorus.wbh.exception.AppException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** Loi nghiep vu tren cac trang Guest/User -> trang loi than thien, dung HTTP status. */
@ControllerAdvice(basePackages = {"com.yumorus.wbh.controller.guest", "com.yumorus.wbh.controller.user"})
public class StorefrontExceptionAdvice {

    @ExceptionHandler(AppException.class)
    public String handle(AppException e, Model model, HttpServletResponse response) {
        response.setStatus(e.getStatus().value());
        model.addAttribute("error", e.getMessage());
        return "error";
    }
}
