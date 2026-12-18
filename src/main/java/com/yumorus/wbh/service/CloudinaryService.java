package com.yumorus.wbh.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * Service dùng chung để upload và xóa ảnh trên Cloudinary (sản phẩm, đánh giá).
 */
@Service
public class CloudinaryService {

    @Value("${cloudinary.cloud-name:}")
    private String cloudName;

    @Value("${cloudinary.api-key:}")
    private String apiKey;

    @Value("${cloudinary.api-secret:}")
    private String apiSecret;

    private Cloudinary cloudinary;

    @PostConstruct
    public void init() {
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
    }

    /**
     * Upload ảnh lên Cloudinary vào thư mục chỉ định (mặc định "yumorus").
     *
     * @param file   tệp ảnh MultipartFile
     * @param folder tên thư mục trên Cloudinary (vd: "yumorus/products", "yumorus/reviews")
     * @return URL bảo mật (https) của ảnh đã upload
     */
    public String uploadImage(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File ảnh không được để trống.");
        }
        String targetFolder = (folder != null && !folder.isBlank()) ? folder : "yumorus";
        @SuppressWarnings("unchecked")
        Map<String, Object> uploadResult = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                        "folder", targetFolder,
                        "resource_type", "image"
                )
        );
        return uploadResult.get("secure_url").toString();
    }

    /**
     * Upload ảnh mặc định vào thư mục "yumorus".
     */
    public String uploadImage(MultipartFile file) throws IOException {
        return uploadImage(file, "yumorus");
    }

    /**
     * Xóa ảnh trên Cloudinary theo publicId.
     */
    public void deleteImage(String publicId) throws IOException {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
    }
}
