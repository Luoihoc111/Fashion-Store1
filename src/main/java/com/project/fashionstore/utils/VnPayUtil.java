package com.project.fashionstore.utils;

import jakarta.servlet.http.HttpServletRequest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Tiện ích ký HMAC-SHA512, xây dựng query URL và kiểm tra chữ ký cho cổng thanh toán VNPay 2.1.0.
 */
public final class VnPayUtil {

    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VNPAY_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private VnPayUtil() {
    }

    /**
     * Ký dữ liệu bằng thuật toán HMAC-SHA512 và trả về chuỗi hex chữ thường.
     */
    public static String hmacSHA512(String key, String data) {
        // Kiem tra khoa bi mat va chuoi du lieu khong duoc rong
        if (key == null || data == null) {
            throw new IllegalArgumentException("Key and data must not be null");
        }
        try {
            // Khoi tao bo bam HMAC-SHA512 voi khoa secretKey
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac512.init(secretKey);
            byte[] result = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));
            // Doi mang byte ket qua sang chuoi hex chu thuong (128 ky tu)
            StringBuilder sb = new StringBuilder(result.length * 2);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute HMAC-SHA512", e);
        }
    }

    /**
     * Xây dựng chuỗi hashData chuẩn VNPay (các tham số sắp xếp tăng dần theo key, URL-encoded).
     */
    public static String buildHashData(Map<String, String> params) {
        // Sap xep ten tham so theo thu tu bang chu cai A-Z (bat buoc theo chuan VNPay)
        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);

        StringJoiner hashData = new StringJoiner("&");
        for (String fieldName : fieldNames) {
            // Bo qua 2 truong chu ky de khong tu ky len chinh chu ky
            if ("vnp_SecureHash".equals(fieldName) || "vnp_SecureHashType".equals(fieldName)) {
                continue;
            }
            String fieldValue = params.get(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                // Noi cap key=value da ma hoa URL (goi encode() o VnPayUtil.java dong 199)
                hashData.add(encode(fieldName) + "=" + encode(fieldValue));
            }
        }
        return hashData.toString();
    }

    /**
     * Tạo URL thanh toán hoàn chỉnh kèm tham số vnp_SecureHash.
     */
    public static String buildPaymentUrl(String baseUrl, Map<String, String> params, String hashSecret) {
        // Sap xep cac tham so theo A-Z truoc khi ky va ghep query URL
        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);

        StringJoiner hashData = new StringJoiner("&");
        StringJoiner query = new StringJoiner("&");

        for (String fieldName : fieldNames) {
            if ("vnp_SecureHash".equals(fieldName) || "vnp_SecureHashType".equals(fieldName)) {
                continue;
            }
            String fieldValue = params.get(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                // Ma hoa URL cho ca key va value (goi encode() o VnPayUtil.java dong 199)
                String encodedKey = encode(fieldName);
                String encodedValue = encode(fieldValue);
                hashData.add(encodedKey + "=" + encodedValue);
                query.add(encodedKey + "=" + encodedValue);
            }
        }

        // Ky chuoi hashData bang ham hmacSHA512() o VnPayUtil.java (dong 29) roi gan vao vnp_SecureHash
        String secureHash = hmacSHA512(hashSecret, hashData.toString());
        return baseUrl + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    /**
     * Kiểm tra chữ ký vnp_SecureHash nhận về từ VNPay Return/IPN.
     * Chỉ hash các tham số bắt đầu bằng "vnp_" (ngoại trừ vnp_SecureHash và vnp_SecureHashType).
     */
    public static boolean verifySignature(Map<String, String> params, String hashSecret) {
        if (params == null || hashSecret == null || hashSecret.isBlank()) {
            return false;
        }
        // Lay chu ky VNPay gui kem trong callback
        String receivedHash = params.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) {
            return false;
        }

        // Chi loc lay cac tham so bat dau bang "vnp_" (bo qua vnp_SecureHash va vnp_SecureHashType)
        Map<String, String> vnpParams = new HashMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            if (key != null && key.startsWith("vnp_")
                    && !"vnp_SecureHash".equals(key)
                    && !"vnp_SecureHashType".equals(key)) {
                vnpParams.put(key, entry.getValue());
            }
        }

        // Tu tinh lai chu ky phia server de so sanh voi receivedHash (goi buildHashData() dong 55 va hmacSHA512() dong 29)
        String hashData = buildHashData(vnpParams);
        String computedHash = hmacSHA512(hashSecret, hashData);

        // So sanh an toan (chong timing attack) xem du lieu co bi sua tren duong truyen khong
        return MessageDigest.isEqual(
                computedHash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
                receivedHash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Format thời gian theo múi giờ Việt Nam (GMT+7) đúng chuẩn yyyyMMddHHmmss của VNPay.
     */
    public static String formatVietnamTime(ZonedDateTime dateTime) {
        return dateTime.withZoneSameInstant(VIETNAM_ZONE).format(VNPAY_DATE_FORMAT);
    }

    public static ZonedDateTime nowInVietnam() {
        return ZonedDateTime.now(VIETNAM_ZONE);
    }

    /**
     * Lấy địa chỉ IP client từ HttpServletRequest, fallback về 127.0.0.1 nếu không xác định được.
     */
    public static String getClientIpAddress(HttpServletRequest request) {
        if (request == null) {
            return "127.0.0.1";
        }
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        if (ip == null || ip.isBlank() || "0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return "127.0.0.1";
        }
        return ip;
    }

    /**
     * Diễn giải mã phản hồi từ VNPay sang thông báo tiếng Việt dễ hiểu.
     */
    public static String getResponseMessage(String responseCode) {
        if (responseCode == null) {
            return "Không có mã phản hồi từ VNPay";
        }
        return switch (responseCode) {
            case "00" -> "Giao dịch thanh toán thành công";
            case "07" -> "Trừ tiền thành công. Giao dịch bị nghi ngờ (liên quan tới lừa đảo, giao dịch bất thường)";
            case "09" -> "Thẻ/Tài khoản của khách hàng chưa đăng ký dịch vụ InternetBanking tại ngân hàng";
            case "10" -> "Khách hàng xác thực thông tin thẻ/tài khoản không đúng quá 3 lần";
            case "11" -> "Đã hết hạn chờ thanh toán. Xin quý khách vui lòng thực hiện lại giao dịch";
            case "12" -> "Thẻ/Tài khoản của khách hàng bị khóa";
            case "13" -> "Quý khách nhập sai mật khẩu xác thực giao dịch (OTP)";
            case "24" -> "Khách hàng hủy giao dịch";
            case "51" -> "Tài khoản của quý khách không đủ số dư để thực hiện giao dịch";
            case "65" -> "Tài khoản của quý khách đã vượt quá hạn mức giao dịch trong ngày";
            case "75" -> "Ngân hàng thanh toán đang bảo trì";
            case "79" -> "Quý khách nhập sai mật khẩu thanh toán quá số lần quy định";
            case "99" -> "Lỗi không xác định từ cổng thanh toán VNPay";
            default -> "Giao dịch thất bại (Mã lỗi VNPay: " + responseCode + ")";
        };
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}

