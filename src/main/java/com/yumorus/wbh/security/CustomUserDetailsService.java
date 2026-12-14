package com.yumorus.wbh.security;

import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tim user theo email (dung cho JWT filter va formLogin cua trang web). */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String value = email == null ? "" : email.trim().toLowerCase();
        return userRepository.findByEmail(value)
                .map(UserPrincipal::from)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy người dùng: " + value));
    }
}
