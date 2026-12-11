package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.CommentDTO;
import com.project.fashionstore.entity.Comment;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.repositories.CommentRepository;
import com.project.fashionstore.repositories.OrderRepository;
import com.project.fashionstore.repositories.ProductRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.responses.CommentResponse;
import com.project.fashionstore.utils.LocalizationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceImplTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private LocalizationUtils localizationUtils;

    private CommentServiceImpl service;
    private User user;
    private Product product;

    @BeforeEach
    void setUp() {
        service = new CommentServiceImpl(
                commentRepository,
                userRepository,
                productRepository,
                orderRepository,
                localizationUtils
        );
        user = User.builder().id(13L).fullName("Đoàn Tiến Đạt").phoneNumber("0378253676").build();
        product = Product.builder().id(12L).name("Giày Adidas Gamecourt 3").price(1290000.0).build();
    }

    @Test
    void insertComment_rejectsWhenUserHasNotDeliveredOrder() {
        when(userRepository.findById(13L)).thenReturn(Optional.of(user));
        when(productRepository.findById(12L)).thenReturn(Optional.of(product));
        when(orderRepository.existsPurchasedProductWithStatuses(eq(13L), eq(12L), anyList())).thenReturn(false);

        CommentDTO dto = new CommentDTO(12L, "Đẹp quá", 5);

        AppException ex = assertThrows(AppException.class, () -> service.insertComment(dto, 13L));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(commentRepository, never()).save(any());
    }

    @Test
    void insertComment_succeedsWithClampedRatingWhenDeliveredOrderExists() {
        when(userRepository.findById(13L)).thenReturn(Optional.of(user));
        when(productRepository.findById(12L)).thenReturn(Optional.of(product));
        when(orderRepository.existsPurchasedProductWithStatuses(eq(13L), eq(12L), anyList())).thenReturn(true);
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(99L);
            return c;
        });

        CommentDTO dto = new CommentDTO(12L, "  Giày đi rất êm chân  ", 5);
        CommentResponse res = service.insertComment(dto, 13L);

        assertEquals(99L, res.getId());
        assertEquals(12L, res.getProductId());
        assertEquals("Giày đi rất êm chân", res.getContent());
        assertEquals(5, res.getRating());
        assertEquals("Đoàn Tiến Đạt", res.getUserName());
    }
}
