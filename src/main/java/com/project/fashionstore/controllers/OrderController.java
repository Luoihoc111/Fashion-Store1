package com.project.fashionstore.controllers;

import com.project.fashionstore.base.PageResponse;
import com.project.fashionstore.enums.PaymentStatus;
import com.project.fashionstore.services.PaymentService;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.dtos.*;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.responses.*;
import com.project.fashionstore.services.OrderService;
import com.project.fashionstore.services.RevenueService;
import com.project.fashionstore.services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("${api.prefix}/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final LocalizationUtils localizationUtils;
    private final RevenueService revenueService;
    private final UserService userService;
    private final PaymentService paymentService;

    // User tao don hang moi (lay userId tu token de chong gia mao nguoi khac)
    @PostMapping("/user/create")
    public ResponseEntity<ResponseObject> createOrder(
            @Valid @RequestBody OrderDTO orderDTO,
            @RequestHeader("Authorization") String authorizationHeader
    ) throws Exception {
        String extractedToken = authorizationHeader.substring(7);
        User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

        orderDTO.setUserId(user.getId());

        // Goi createOrder() o OrderServiceImpl.java (dong 65)
        OrderResponse order = orderService.createOrder(orderDTO);

        log.info("User {} created order {}", user.getId(), order.getId());

        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("order.create.success"),
                HttpStatus.CREATED,
                order
        ));
    }

    // User xem lich su don hang cua minh (co tim kiem va loc theo trang thai)
    @GetMapping("/user/{userId}")
    public ResponseEntity<PageResponse<OrderResponse>> getOrdersByUserId(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "", required = false) String keyword,
            @RequestParam(defaultValue = "", required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User requester = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            if (page < 0) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT, localizationUtils.getMessage("common.error.page_invalid"));
            }
            if (limit <= 0 || limit > 100) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT, localizationUtils.getMessage("common.error.limit_invalid"));
            }

            String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty())
                    ? keyword.trim()
                    : "";

            PageRequest pageRequest = PageRequest.of(page, limit, Sort.by("id").descending());

            // Goi getOrdersOfUser() o OrderServiceImpl.java (dong 326)
            Page<OrderResponse> orderPage = orderService.getOrdersOfUser(
                    userId,
                    trimmedKeyword,
                    status,
                    pageRequest,
                    requester
            );

            log.info("User {} retrieved {} orders for userId {}",
                    requester.getId(), orderPage.getTotalElements(), userId);

            return ResponseEntity.ok(PageResponse.of(orderPage));

        } catch (AppException e) {
            log.error("Error getting orders for user {}: {}", userId, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error getting orders for user {}: {}", userId, e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, localizationUtils.getMessage("order.get.invalid"));
        }
    }

    // Admin lay danh sach tat ca don hang (can quyen ORDER_VIEW_ALL)
    @PreAuthorize("hasAuthority('ORDER_VIEW_ALL')")
    @GetMapping("/admin/get-all-orders")
    public ResponseEntity<?> getAllOrders(
            @RequestParam(defaultValue = "", required = false) String keyword,
            @RequestParam(defaultValue = "", required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
        try {
            if (page < 0) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT, localizationUtils.getMessage("common.error.page_invalid"));
            }
            if (limit <= 0 || limit > 100) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT, localizationUtils.getMessage("common.error.limit_invalid"));
            }

            String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty())
                    ? keyword.trim()
                    : "";

            PageRequest pageRequest = PageRequest.of(page, limit, Sort.by("id").descending());

            // Goi getOrdersOfAdmin() o OrderServiceImpl.java (dong 303)
            Page<OrderResponse> orderPage = orderService.getOrdersOfAdmin(
                    trimmedKeyword,
                    status,
                    pageRequest
            );

            log.info("Admin retrieved {} orders with keyword: '{}', status: '{}'",
                    orderPage.getTotalElements(), trimmedKeyword, status);

            return ResponseEntity.ok(PageResponse.of(orderPage));

        } catch (AppException e) {
            log.error("Error getting all orders: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error getting all orders: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, localizationUtils.getMessage("order.get.invalid"));
        }
    }

    // User xem chi tiet 1 don hang
    @GetMapping("/user/detail/{id}")
    public ResponseEntity<ResponseObject> getOrder(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        String extractedToken = authorizationHeader.substring(7);
        User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

        OrderResponse order = orderService.getOrder(id, user); // Goi getOrder() o OrderServiceImpl.java (dong 163)

        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("order.get.success"), HttpStatus.OK, order));
    }

    // User huy don hang cua minh (hoan lai ton kho)
    @PutMapping("/user/cancel/{id}")
    public ResponseEntity<ResponseObject> cancelOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        String extractedToken = authorizationHeader.substring(7);
        User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

        orderService.cancelOrder(id, reason, user); // Goi cancelOrder() o OrderServiceImpl.java (dong 497)

        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("order.cancel.success"), HttpStatus.OK, null));
    }

    // User sua thong tin don hang khi con dang PENDING
    @PatchMapping("/user/update/{id}")
    public ResponseEntity<ResponseObject> updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody OrderDTO orderDTO,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            orderDTO.setUserId(user.getId());

            OrderResponse updatedOrder = orderService.updateOrder(id, orderDTO, user); // Goi updateOrder() o OrderServiceImpl.java (dong 176)

            return ResponseEntity.ok(new ResponseObject(
                    localizationUtils.getMessage("order.update.success"),
                    HttpStatus.OK,
                    updatedOrder
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    new ResponseObject(e.getMessage(), HttpStatus.BAD_REQUEST, null)
            );
        }
    }

    // Admin cap nhat thong tin don hang bat ky (can quyen ORDER_UPDATE)
    @PreAuthorize("hasAuthority('ORDER_UPDATE')")
    @PatchMapping("/admin/update/{id}")
    public ResponseEntity<ResponseObject> updateOrderAdmin(
            @PathVariable Long id,
            @Valid @RequestBody OrderDTO orderDTO,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            if (orderDTO.getUserId() == null) {
                orderDTO.setUserId(user.getId());
            }

            OrderResponse updatedOrder = orderService.updateOrder(id, orderDTO, user); // Goi updateOrder() o OrderServiceImpl.java (dong 176)

            return ResponseEntity.ok(new ResponseObject(
                    localizationUtils.getMessage("order.update.success"),
                    HttpStatus.OK,
                    updatedOrder
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    new ResponseObject(e.getMessage(), HttpStatus.BAD_REQUEST, null)
            );
        }
    }

    // Admin doi trang thai don hang (can quyen ORDER_UPDATE_STATUS)
    @PreAuthorize("hasAuthority('ORDER_UPDATE_STATUS')")
    @PatchMapping("/admin/order/{id}/status")
    public ResponseEntity<ResponseObject> updateOrderStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload
    ) {
        String status = payload.get("status");
        if (status == null || status.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT, localizationUtils.getMessage("order.error.status_required"));
        }

        String reason = payload.get("reason");

        if ("CANCELLED".equalsIgnoreCase(status) &&
                (reason == null || reason.trim().isEmpty())) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("order.error.cancel_reason_required_status"));
        }

        // Goi updateOrderStatus() o OrderServiceImpl.java (dong 442)
        OrderResponse updatedOrder = orderService.updateOrderStatus(id, status, reason);

        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("order.update_status.success"),
                HttpStatus.OK,
                updatedOrder
        ));
    }

    // Bao cao phan tich khach hang RFM (can quyen REVENUE_VIEW)
    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/analytics/rfm")
    public ResponseEntity<ResponseObject> getRfmAnalytics() {
        List<AnalysisRfmResponse> rfmData = orderService.getRfmnData(); // Goi getRfmnData() o OrderServiceImpl.java (dong 372)
        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("analytics.rfm.success"), HttpStatus.OK, rfmData));
    }

    // Bao cao ty le quay lai mua hang Retention (can quyen REVENUE_VIEW)
    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/analytics/retention")
    public ResponseEntity<ResponseObject> getRetentionAnalytics() {
        List<AnalysisRfmResponse> retentionData = orderService.getRetentionData(); // Goi getRetentionData() o OrderServiceImpl.java (dong 407)
        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("analytics.retention.success"), HttpStatus.OK, retentionData));
    }

    // Thong ke doanh thu & loi nhuan theo san pham (can quyen REVENUE_VIEW)
    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/revenue/products")
    public ResponseEntity<RevenueReportResponse> getProductRevenueStats(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) Long categoryId
    ) {
        // Goi getProductRevenueStats() o RevenueServiceImpl.java (dong 71)
        RevenueReportResponse result =
                revenueService.getProductRevenueStats(page, limit, start, end, categoryId);

        return ResponseEntity.ok(result);
    }

    // Xuat bao cao doanh thu ra file Excel .xlsx (can quyen REVENUE_VIEW)
    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/revenue/products/export")
    public ResponseEntity<?> exportProductRevenueExcel(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(required = false) Long categoryId
    ) {
        try {
            // Goi exportProductRevenueExcel() o RevenueServiceImpl.java (dong 121)
            byte[] excelFile = revenueService.exportProductRevenueExcel(start, end, categoryId);

            String suffix = (start != null && end != null) ? start + "_to_" + end : "all_time";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=DoanhThu_" + suffix + ".xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(excelFile);

        } catch (AppException e) {
            return ResponseEntity.badRequest().body(e.getMessage());

        } catch (Exception exception) {
            exception.printStackTrace();
            return ResponseEntity.internalServerError().body("Lỗi hệ thống: " + exception.getMessage());
        }
    }

    // Lay du lieu bieu do doanh thu theo thang (can quyen REVENUE_VIEW)
    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/revenue/chart")
    public ResponseEntity<List<MonthlyRevenueResponse>> getRevenueChart(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(required = false) Long categoryId
    ) {
        // Goi getRevenueChartData() o RevenueServiceImpl.java (dong 110)
        List<MonthlyRevenueResponse> result = revenueService.getRevenueChartData(start, end, categoryId);

        return ResponseEntity.ok(result);
    }

    // Admin xac nhan da thu tien cho don COD (can quyen ORDER_UPDATE_PAYMENT)
    @PreAuthorize("hasAuthority('ORDER_UPDATE_PAYMENT')")
    @PatchMapping("/admin/order/{orderId}/payment-status")
    public ResponseEntity<ResponseObject> updatePaymentStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdatePaymentStatusDTO dto,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User admin = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            PaymentStatus paymentStatus;
            try {
                paymentStatus = PaymentStatus.valueOf(dto.getPaymentStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("payment.status.invalid"));
            }

            // Goi updateOrderPaymentStatus() o PaymentServiceImpl.java (dong 544)
            paymentService.updateOrderPaymentStatus(orderId, paymentStatus, admin);

            String messageKey = paymentStatus == PaymentStatus.PAID
                    ? "payment.status.update.success.paid"
                    : "payment.status.update.success.unpaid";
            String message = localizationUtils.getMessage(messageKey);

            log.info("Admin {} updated order {} payment status to {}",
                    admin.getId(), orderId, paymentStatus);

            return ResponseEntity.ok(new ResponseObject(message, HttpStatus.OK, null));

        } catch (AppException e) {
            log.error("Error updating payment status for order {}: {}", orderId, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error updating payment status: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION,
                    localizationUtils.getMessage("payment.status.update.failed"));
        }
    }
}
