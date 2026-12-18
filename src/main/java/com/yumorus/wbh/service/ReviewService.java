package com.yumorus.wbh.service;

import com.yumorus.wbh.entity.OrderDetail;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.entity.ProductReview;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.MyOrderQueryRepository;
import com.yumorus.wbh.repository.ProductReviewRepository;
import com.yumorus.wbh.repository.ReturnRequestRepository;
import com.yumorus.wbh.repository.ReviewQueryRepository;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Danh gia & binh luan san pham DA MUA: don phai thuoc nguoi dung, da giao, chua tra hang;
 * moi nguoi danh gia 1 lan / san pham; noi dung >= 50 ky tu; anh/video qua Cloudinary.
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    public static final int MIN_LENGTH = 50;
    public static final int MAX_LENGTH = 2000;

    private final MyOrderQueryRepository orderQueryRepository;
    private final ReturnRequestRepository returnRepository;
    private final ReviewQueryRepository reviewQueryRepository;
    private final ProductReviewRepository productReviewRepository;
    private final UserRepository userRepository;
    private final ReviewMediaService mediaService;

    /** Kiem tra quyen danh gia, tra ve san pham. */
    @Transactional(readOnly = true)
    public Product requireReviewable(Long userId, Long orderId, Long productId) {
        if (orderId == null || productId == null
                || orderQueryRepository.countDeliveredLine(userId, orderId, productId) == 0) {
            throw new AppException(HttpStatus.FORBIDDEN, "Bạn chỉ đánh giá được sản phẩm trong đơn hàng đã giao thành công của mình");
        }
        if (returnRepository.existsByOrderId(orderId)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Đơn hàng đang/đã trả hàng nên không thể đánh giá");
        }
        if (reviewQueryRepository.existsByUserIdAndProductId(userId, productId)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Bạn đã đánh giá sản phẩm này rồi");
        }
        return findProduct(orderId, productId);
    }

    private Product findProduct(Long orderId, Long productId) {
        return orderQueryRepository.findById(orderId).orElseThrow().getOrderDetails().stream()
                .map(OrderDetail::getProduct).filter(p -> p.getId().equals(productId)).findFirst()
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    @Transactional
    public ProductReview create(Long userId, Long orderId, Long productId, Integer rating, String comment,
                                List<MultipartFile> media) {
        Product product = requireReviewable(userId, orderId, productId);
        if (rating == null || rating < 1 || rating > 5) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn số sao từ 1 đến 5");
        }
        String text = normalize(comment);
        int len = text.codePointCount(0, text.length());
        if (len < MIN_LENGTH) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Nội dung đánh giá tối thiểu " + MIN_LENGTH + " ký tự (hiện có " + len + ")");
        }
        if (len > MAX_LENGTH) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Nội dung đánh giá tối đa " + MAX_LENGTH + " ký tự");
        }
        if (text.chars().distinct().count() < 8) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Nội dung đánh giá chưa có ý nghĩa, vui lòng mô tả trải nghiệm thật của bạn");
        }
        mediaService.validate(media);
        List<String> urls = mediaService.upload(media, "yumorus/reviews");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ"));
        return productReviewRepository.save(ProductReview.builder()
                .product(product)
                .user(user)
                .userName(user.getFullName() == null || user.getFullName().isBlank() ? user.getEmail() : user.getFullName())
                .userEmail(user.getEmail())
                .rating(rating)
                .comment(text)
                .verifiedPurchase(true)
                .imageUrls(urls.isEmpty() ? null : String.join(",", urls))
                .createdAt(LocalDateTime.now())
                .build());
    }

    /** Bo khoang trang thua; giu xuong dong (toi da 2 dong trong lien tiep). */
    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\r\n", "\n").replaceAll("[ \\t\\x0B\\f]+", " ").replaceAll("\n{3,}", "\n\n").trim();
    }
}
