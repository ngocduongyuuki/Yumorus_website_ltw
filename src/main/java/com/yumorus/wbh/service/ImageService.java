package com.yumorus.wbh.service;

import com.yumorus.wbh.exception.AppException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

/** Kiem tra file anh roi upload len Cloudinary (dung lai CloudinaryService chung cua nhom). */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    private final CloudinaryService cloudinaryService;

    /** @return URL anh moi, hoac null neu khong chon file. */
    public String uploadIfPresent(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getContentType() == null || !ALLOWED_TYPES.contains(file.getContentType())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Chỉ chấp nhận ảnh JPG, PNG, WEBP hoặc GIF");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Ảnh tối đa 5MB");
        }
        try {
            return cloudinaryService.uploadImage(file, folder);
        } catch (Exception e) {
            log.error("Upload Cloudinary thất bại: {}", e.getMessage());
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Không upload được ảnh lên Cloudinary (kiểm tra cấu hình cloudinary.* trong application-secret.properties)");
        }
    }
}
