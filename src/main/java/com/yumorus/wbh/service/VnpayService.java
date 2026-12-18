package com.yumorus.wbh.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.TreeMap;

/**
 * Cong thanh toan VNPAY (moi truong sandbox) theo tai lieu tich hop VNPAY phien ban 2.1.0.
 * Khoa doc tu application-secret.properties: vnpay.tmn-code, vnpay.hash-secret (khong ghi vao code).
 */
@Service
public class VnpayService {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Value("${vnpay.tmn-code:}")
    private String tmnCode;

    @Value("${vnpay.hash-secret:}")
    private String hashSecret;

    @Value("${vnpay.pay-url:https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html}")
    private String payUrl;

    @Value("${vnpay.return-url:http://localhost:8080/payment/vnpay/return}")
    private String returnUrl;

    @Value("${vnpay.expire-minutes:15}")
    private int expireMinutes;

    public record VerifyResult(boolean validSignature, boolean success, String txnRef, BigDecimal amount,
                               String responseCode, String transactionNo) {
    }

    public boolean isConfigured() {
        return tmnCode != null && !tmnCode.isBlank() && hashSecret != null && !hashSecret.isBlank();
    }

    /** Tao URL chuyen huong sang trang thanh toan VNPAY. amount tinh bang VND. */
    public String buildPaymentUrl(String txnRef, BigDecimal amount, String orderInfo, HttpServletRequest request) {
        ZonedDateTime now = ZonedDateTime.now(VN);
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", amount.setScale(0, java.math.RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).toPlainString());
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_OrderInfo", orderInfo);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", clientIp(request));
        params.put("vnp_CreateDate", now.format(FMT));
        params.put("vnp_ExpireDate", now.plusMinutes(expireMinutes).format(FMT));

        String query = encode(params);
        return payUrl + "?" + query + "&vnp_SecureHash=" + hmacSha512(hashSecret, query);
    }

    /** Kiem tra chu ky + ket qua tu VNPAY (dung cho ReturnUrl va IPN). */
    public VerifyResult verify(Map<String, String> raw) {
        Map<String, String> params = new TreeMap<>();
        raw.forEach((k, v) -> {
            if (k != null && k.startsWith("vnp_") && v != null && !v.isEmpty()
                    && !k.equals("vnp_SecureHash") && !k.equals("vnp_SecureHashType")) {
                params.put(k, v);
            }
        });
        String given = raw.getOrDefault("vnp_SecureHash", "");
        boolean valid = isConfigured() && !given.isBlank()
                && MessageDigest.isEqual(hmacSha512(hashSecret, encode(params)).getBytes(StandardCharsets.US_ASCII),
                given.toLowerCase().getBytes(StandardCharsets.US_ASCII));
        BigDecimal amount = null;
        try {
            amount = new BigDecimal(params.getOrDefault("vnp_Amount", "0")).divide(BigDecimal.valueOf(100));
        } catch (NumberFormatException ignored) {
            // de amount = null -> se bi tu choi khi doi chieu so tien
        }
        String code = params.get("vnp_ResponseCode");
        boolean success = "00".equals(code) && "00".equals(params.getOrDefault("vnp_TransactionStatus", "00"));
        return new VerifyResult(valid, success, params.get("vnp_TxnRef"), amount, code, params.get("vnp_TransactionNo"));
    }

    /** Thong bao than thien cho ma loi pho bien cua VNPAY. */
    public static String describe(String code) {
        if (code == null) return "Không nhận được kết quả từ VNPAY";
        return switch (code) {
            case "00" -> "Giao dịch thành công";
            case "07" -> "Giao dịch bị nghi ngờ gian lận";
            case "09" -> "Thẻ/Tài khoản chưa đăng ký Internet Banking";
            case "10" -> "Xác thực thông tin thẻ không đúng quá 3 lần";
            case "11" -> "Đã hết hạn chờ thanh toán";
            case "12" -> "Thẻ/Tài khoản bị khóa";
            case "13" -> "Nhập sai mật khẩu xác thực (OTP)";
            case "24" -> "Bạn đã hủy giao dịch";
            case "51" -> "Tài khoản không đủ số dư";
            case "65" -> "Tài khoản vượt quá hạn mức giao dịch trong ngày";
            case "75" -> "Ngân hàng thanh toán đang bảo trì";
            default -> "Giao dịch không thành công (mã " + code + ")";
        };
    }

    private static String encode(Map<String, String> sorted) {
        StringBuilder sb = new StringBuilder();
        sorted.forEach((k, v) -> {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(k, StandardCharsets.US_ASCII)).append('=')
                    .append(URLEncoder.encode(v, StandardCharsets.US_ASCII));
        });
        return sb.toString();
    }

    private static String hmacSha512(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Không tạo được chữ ký VNPAY", e);
        }
    }

    private static String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) {
            ip = ip.split(",")[0].trim();
        } else {
            ip = request.getRemoteAddr();
        }
        return ip == null || ip.isBlank() || ip.contains(":") ? "127.0.0.1" : ip;
    }
}
