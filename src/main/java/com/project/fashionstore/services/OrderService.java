package com.project.fashionstore.services;

import com.project.fashionstore.dtos.OrderDTO;
import com.project.fashionstore.entity.Order;
import com.project.fashionstore.entity.PaymentMethod;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.responses.AnalysisRfmResponse;
import com.project.fashionstore.responses.OrderResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(OrderDTO orderDTO) throws Exception;

    OrderResponse getOrder(Long id, User requester);

    OrderResponse updateOrder(Long id, OrderDTO orderDTO, User requester) throws Exception;

    void cancelOrder(Long id, String reason, User requester);

    List<OrderResponse> findByUserId(Long userId, User requester);

    Page<OrderResponse> findByUserId(Long userId, PageRequest pageRequest);

    Page<OrderResponse> getOrdersOfUser(Long userId, String keyword, String status, Pageable pageable, User requester);

    Page<OrderResponse> getOrdersOfAdmin(String keyword, String status, Pageable pageable);

    OrderResponse updateOrderStatus(Long orderId, String status, String reason);

    List<PaymentMethod> getPaymentMethod();

    List<AnalysisRfmResponse> getRfmnData();

    List<AnalysisRfmResponse> getRetentionData();

    Order getOrderEntity(Long orderId, User user);
}