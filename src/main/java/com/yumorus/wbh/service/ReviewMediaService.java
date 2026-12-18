package com.yumorus.wbh.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.yumorus.wbh.exception.AppException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Upload anh/video cho danh gia va yeu cau tra hang.
 * - Anh: dung CloudinaryService co san (uploadImage).
 * - Video: CloudinaryService chi ho tro anh (resource_type=image) va la file goc khong duoc sua,
 *   nen video upload qua 1 Cloudinary client rieng dung CHUNG cau hinh cloudinary.* .
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewMediaService {

    public static final int MAX_IMAGES = 5;
    public static final int MAX_VIDEOS = 1;
    public static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    public static final long MAX_VIDEO_BYTES = 5L * 1024 * 1024; // gioi han multipart cua du an: 5MB/file

    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final Set<String> IMAGE_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Set<String> VIDEO_TYPES = Set.of("video/mp4", "video/webm", "video/quicktime");
    private static final Set<String> VIDEO_EXT = Set.of("mp4", "webm", "mov");

    private final CloudinaryService cloudinaryService;

    @Value("${cloudinary.cloud-name:}")
    private String cloudName;
    @Value("${cloudinary.api-key:}")
    private String apiKey;
    @Value("${cloudinary.api-secret:}")
    private String apiSecret;

    private Cloudinary videoClient;

    @PostConstruct
    void init() {
        videoClient = new Cloudinary(ObjectUtils.asMap("cloud_name", cloudName, "api_key", apiKey,
                "api_secret", apiSecret, "secure", true));
    }

    public boolean isConfigured() {
        return notBlank(cloudName) && notBlank(apiKey) && notBlank(apiSecret)
                && !cloudName.startsWith("YOUR_") && !apiKey.startsWith("YOUR_");
    }

    /** Kiem tra tat ca file truoc khi upload (tranh upload nua chung roi loi). */
    public void validate(List<MultipartFile> files) {
        int images = 0, videos = 0;
        for (MultipartFile f : nonEmpty(files)) {
            Kind k = kindOf(f);
            if (k == Kind.IMAGE) {
                images++;
                if (f.getSize() > MAX_IMAGE_BYTES) {
                    throw bad("Ảnh \"" + f.getOriginalFilename() + "\" vượt quá 5MB");
                }
            } else {
                videos++;
                if (f.getSize() > MAX_VIDEO_BYTES) {
                    throw bad("Video \"" + f.getOriginalFilename() + "\" vượt quá 5MB");
                }
            }
        }
        if (images > MAX_IMAGES) {
            throw bad("Tối đa " + MAX_IMAGES + " ảnh");
        }
        if (videos > MAX_VIDEOS) {
            throw bad("Tối đa " + MAX_VIDEOS + " video");
        }
        if ((images > 0 || videos > 0) && !isConfigured()) {
            throw bad("Chức năng tải ảnh/video chưa được cấu hình (Cloudinary)");
        }
    }

    /** Upload va tra ve danh sach URL (anh truoc, video sau). Goi validate() truoc. */
    public List<String> upload(List<MultipartFile> files, String folder) {
        List<String> urls = new ArrayList<>();
        try {
            for (MultipartFile f : nonEmpty(files)) {
                if (kindOf(f) == Kind.IMAGE) {
                    urls.add(cloudinaryService.uploadImage(f, folder));
                } else {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> r = videoClient.uploader().upload(f.getBytes(),
                            ObjectUtils.asMap("folder", folder, "resource_type", "video"));
                    urls.add(String.valueOf(r.get("secure_url")));
                }
            }
        } catch (Exception e) {
            log.warn("Upload Cloudinary that bai: {}", e.getMessage());
            throw new AppException(HttpStatus.BAD_GATEWAY, "Tải ảnh/video lên không thành công, vui lòng thử lại");
        }
        return urls;
    }

    private enum Kind { IMAGE, VIDEO }

    private static Kind kindOf(MultipartFile f) {
        String type = f.getContentType() == null ? "" : f.getContentType().toLowerCase(Locale.ROOT);
        String name = f.getOriginalFilename() == null ? "" : f.getOriginalFilename().toLowerCase(Locale.ROOT);
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1) : "";
        if (IMAGE_TYPES.contains(type) && IMAGE_EXT.contains(ext)) {
            return Kind.IMAGE;
        }
        if (VIDEO_TYPES.contains(type) && VIDEO_EXT.contains(ext)) {
            return Kind.VIDEO;
        }
        throw bad("File \"" + f.getOriginalFilename() + "\" không hợp lệ. Chỉ nhận ảnh JPG/PNG/WEBP/GIF hoặc video MP4/WEBM/MOV");
    }

    private static List<MultipartFile> nonEmpty(List<MultipartFile> files) {
        return files == null ? List.of() : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
    }

    private static AppException bad(String msg) {
        return new AppException(HttpStatus.BAD_REQUEST, msg);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
