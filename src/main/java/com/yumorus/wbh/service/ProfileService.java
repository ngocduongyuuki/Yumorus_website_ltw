package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.form.ChangePasswordForm;
import com.yumorus.wbh.dto.form.ProfileForm;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional(readOnly = true)
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
    }

    @Transactional
    public User updateProfile(Long userId, ProfileForm form) {
        User user = getUser(userId);
        user.setFullName(form.getFullName().trim());
        user.setPhone(StringUtils.hasText(form.getPhone()) ? form.getPhone().trim() : null);
        return userRepository.save(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordForm form) {
        User user = getUser(userId);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPassword())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mật khẩu nhập lại không khớp");
        }
        if (passwordEncoder.matches(form.getNewPassword(), user.getPassword())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPassword(passwordEncoder.encode(form.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        userRepository.save(user);
        // Vo hieu hoa token API (JWT) tren cac thiet bi khac
        tokenService.revokeAllRefreshTokens(userId);
    }
}
