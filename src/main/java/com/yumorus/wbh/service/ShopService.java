package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.form.ShopForm;
import com.yumorus.wbh.entity.Role;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.entity.ShopStatus;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.ShopRepository;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ShopService {

    private final ShopRepository shopRepository;
    private final UserRepository userRepository;
    private final ImageService imageService;

    /**
     * USER dang ky mo shop -> tao Shop + nang role len VENDOR (VENDOR van giu quyen USER).
     * @return User da cap nhat role (de lam moi session dang nhap).
     */
    @Transactional
    public User register(Long userId, ShopForm form, MultipartFile logo) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
        if (user.getRole() != Role.USER) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Chỉ tài khoản khách hàng mới có thể đăng ký mở shop");
        }
        if (shopRepository.existsByOwnerId(userId)) {
            throw new AppException(HttpStatus.CONFLICT, "Bạn đã có shop");
        }
        String name = form.getName().trim();
        if (shopRepository.existsByNameIgnoreCase(name)) {
            throw new AppException(HttpStatus.CONFLICT, "Tên shop đã được sử dụng");
        }
        Shop shop = Shop.builder()
                .owner(user)
                .name(name)
                .description(trimOrNull(form.getDescription()))
                .phone(form.getPhone().trim())
                .address(form.getAddress().trim())
                .logoUrl(imageService.uploadIfPresent(logo, "yumorus/shops"))
                .status(ShopStatus.ACTIVE)
                .build();
        shopRepository.save(shop);

        user.setRole(Role.VENDOR);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public Shop requireShopOf(Long ownerId) {
        Shop shop = shopRepository.findByOwnerId(ownerId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Bạn chưa có shop"));
        if (shop.getStatus() == ShopStatus.SUSPENDED) {
            throw new AppException(HttpStatus.FORBIDDEN, "Shop của bạn đang bị tạm khóa, vui lòng liên hệ quản trị viên");
        }
        return shop;
    }

    @Transactional(readOnly = true)
    public Shop getActiveShop(Long shopId) {
        return shopRepository.findById(shopId)
                .filter(s -> s.getStatus() == ShopStatus.ACTIVE)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Shop không tồn tại hoặc đang tạm khóa"));
    }

    @Transactional
    public Shop update(Long ownerId, ShopForm form, MultipartFile logo, MultipartFile banner) {
        Shop shop = requireShopOf(ownerId);
        String name = form.getName().trim();
        if (shopRepository.existsByNameIgnoreCaseAndIdNot(name, shop.getId())) {
            throw new AppException(HttpStatus.CONFLICT, "Tên shop đã được sử dụng");
        }
        shop.setName(name);
        shop.setDescription(trimOrNull(form.getDescription()));
        shop.setPhone(form.getPhone().trim());
        shop.setAddress(form.getAddress().trim());
        String logoUrl = imageService.uploadIfPresent(logo, "yumorus/shops");
        if (logoUrl != null) shop.setLogoUrl(logoUrl);
        String bannerUrl = imageService.uploadIfPresent(banner, "yumorus/shops");
        if (bannerUrl != null) shop.setBannerUrl(bannerUrl);
        return shopRepository.save(shop);
    }

    private static String trimOrNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
