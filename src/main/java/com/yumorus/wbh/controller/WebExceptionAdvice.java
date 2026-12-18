package com.yumorus.wbh.controller;

import com.yumorus.wbh.exception.AppException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** Loi nghiep vu tren cac trang Profile / Shop -> trang loi than thien voi dung HTTP status (vd 404). */
@ControllerAdvice(assignableTypes = {ProfileController.class, ShopController.class})
public class WebExceptionAdvice {

    @ExceptionHandler(AppException.class)
    public String handle(AppException e, Model model, HttpServletResponse response) {
        response.setStatus(e.getStatus().value());
        model.addAttribute("error", e.getMessage());
        return "error";
    }
}
