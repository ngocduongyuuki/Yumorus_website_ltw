package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.auth.UserResponse;
import com.yumorus.wbh.entity.Role;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse updateRole(Long userId, Role role) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
        user.setRole(role);
        return UserResponse.from(userRepository.save(user));
    }
}
