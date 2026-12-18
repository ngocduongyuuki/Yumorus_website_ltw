package com.yumorus.wbh.dto.catalog;

import com.yumorus.wbh.entity.ProductReview;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** 1 danh gia hien thi tren trang chi tiet. media: anh/video luu trong ProductReview.imageUrls (cach nhau dau phay). */
@Getter
public class ReviewDto {

    private final Long id;
    private final String userName;
    private final int rating;
    private final String comment;
    private final LocalDateTime createdAt;
    private final boolean verifiedPurchase;
    private final List<Media> media;

    public record Media(String url, boolean video) {
    }

    public ReviewDto(ProductReview r) {
        this.id = r.getId();
        this.userName = maskName(r.getUserName());
        this.rating = r.getRating() == null ? 0 : r.getRating();
        this.comment = r.getComment();
        this.createdAt = r.getCreatedAt();
        this.verifiedPurchase = r.isVerifiedPurchase();
        this.media = parseMedia(r.getImageUrls());
    }

    public static List<Media> parseMedia(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split("[,\\n]"))
                .map(String::trim)
                .filter(s -> s.startsWith("http") || s.startsWith("/"))
                .map(s -> new Media(s, isVideo(s)))
                .toList();
    }

    public static boolean isVideo(String url) {
        String u = url.toLowerCase();
        return u.contains("/video/upload/") || u.endsWith(".mp4") || u.endsWith(".webm") || u.endsWith(".mov");
    }

    /** "Nguyen Minh Anh" -> "Nguyễn M*** Anh" (an bot thong tin ca nhan). */
    private static String maskName(String name) {
        if (name == null || name.isBlank()) return "Khách hàng";
        String[] parts = name.trim().split("\\s+");
        if (parts.length < 3) return parts[0] + (parts.length == 2 ? " " + parts[1].charAt(0) + "***" : "");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length - 1; i++) sb.append(' ').append(parts[i].charAt(0)).append("***");
        return sb.append(' ').append(parts[parts.length - 1]).toString();
    }
}
