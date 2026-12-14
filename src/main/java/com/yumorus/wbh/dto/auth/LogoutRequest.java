package com.yumorus.wbh.dto.auth;

/**
 * refreshToken tuy chon: co -> chi thu hoi refresh token do (dang xuat thiet bi hien tai);
 * khong co -> thu hoi toan bo refresh token cua user (dang xuat moi thiet bi).
 */
public record LogoutRequest(String refreshToken) {
}
