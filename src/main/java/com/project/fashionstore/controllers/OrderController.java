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

    @PostMapping("/user/create")
    public ResponseEntity<ResponseObject> createOrder(
            @Valid @RequestBody OrderDTO orderDTO,
            @RequestHeader("Authorization") String authorizationHeader
    ) throws Exception {
        String extractedToken = authorizationHeader.substring(7);
        User user = userService.getUserDetailsFromToken(extractedToken);

        orderDTO.setUserId(user.getId());

        OrderResponse order = orderService.createOrder(orderDTO);

        log.info("User {} created order {}", user.getId(), order.getId());

        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("order.create.success"),
                HttpStatus.CREATED,
                order
        ));
    }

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
            User requester = userService.getUserDetailsFromToken(extractedToken);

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

    @GetMapping("/user/detail/{id}")
    public ResponseEntity<ResponseObject> getOrder(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        String extractedToken = authorizationHeader.substring(7);
        User user = userService.getUserDetailsFromToken(extractedToken);

        OrderResponse order = orderService.getOrder(id, user);

        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("order.get.success"), HttpStatus.OK, order));
    }

    @PutMapping("/user/cancel/{id}")
    public ResponseEntity<ResponseObject> cancelOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        String extractedToken = authorizationHeader.substring(7);
        User user = userService.getUserDetailsFromToken(extractedToken);

        orderService.cancelOrder(id, reason, user);

        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("order.cancel.success"), HttpStatus.OK, null));
    }

    @PatchMapping("/user/update/{id}")
    public ResponseEntity<ResponseObject> updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody OrderDTO orderDTO,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken);

            orderDTO.setUserId(user.getId());

            OrderResponse updatedOrder = orderService.updateOrder(id, orderDTO, user);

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

    @PreAuthorize("hasAuthority('ORDER_UPDATE')")
    @PatchMapping("/admin/update/{id}")
    public ResponseEntity<ResponseObject> updateOrderAdmin(
            @PathVariable Long id,
            @Valid @RequestBody OrderDTO orderDTO,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken);

            if (orderDTO.getUserId() == null) {
                orderDTO.setUserId(user.getId());
            }

            OrderResponse updatedOrder = orderService.updateOrder(id, orderDTO, user);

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

        OrderResponse updatedOrder = orderService.updateOrderStatus(id, status, reason);

        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("order.update_status.success"),
                HttpStatus.OK,
                updatedOrder
        ));
    }

    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/analytics/rfm")
    public ResponseEntity<ResponseObject> getRfmAnalytics() {
        List<AnalysisRfmResponse> rfmData = orderService.getRfmnData();
        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("analytics.rfm.success"), HttpStatus.OK, rfmData));
    }

    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/analytics/retention")
    public ResponseEntity<ResponseObject> getRetentionAnalytics() {
        List<AnalysisRfmResponse> retentionData = orderService.getRetentionData();
        return ResponseEntity.ok(new ResponseObject(localizationUtils.getMessage("analytics.retention.success"), HttpStatus.OK, retentionData));
    }

    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/revenue/products")
    public ResponseEntity<RevenueReportResponse> getProductRevenueStats(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) Long categoryId
    ) {
        RevenueReportResponse result =
                revenueService.getProductRevenueStats(page, limit, start, end, categoryId);

        return ResponseEntity.ok(result);
    }

    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/revenue/products/export")
    public ResponseEntity<?> exportProductRevenueExcel(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(required = false) Long categoryId
    ) {
        try {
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

    @PreAuthorize("hasAuthority('REVENUE_VIEW')")
    @GetMapping("/admin/revenue/chart")
    public ResponseEntity<List<MonthlyRevenueResponse>> getRevenueChart(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(required = false) Long categoryId
    ) {
        List<MonthlyRevenueResponse> result = revenueService.getRevenueChartData(start, end, categoryId);

        return ResponseEntity.ok(result);
    }

    @PreAuthorize("hasAuthority('ORDER_UPDATE_PAYMENT')")
    @PatchMapping("/admin/order/{orderId}/payment-status")
    public ResponseEntity<ResponseObject> updatePaymentStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdatePaymentStatusDTO dto,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User admin = userService.getUserDetailsFromToken(extractedToken);

            PaymentStatus paymentStatus;
            try {
                paymentStatus = PaymentStatus.valueOf(dto.getPaymentStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("payment.status.invalid"));
            }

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
