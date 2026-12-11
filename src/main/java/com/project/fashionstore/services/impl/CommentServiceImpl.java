package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.CommentDTO;
import com.project.fashionstore.entity.Comment;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.enums.OrderStatus;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.repositories.CommentRepository;
import com.project.fashionstore.repositories.OrderRepository;
import com.project.fashionstore.repositories.ProductRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.responses.CommentResponse;
import com.project.fashionstore.services.CommentService;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class CommentServiceImpl implements CommentService {

    private static final List<OrderStatus> REVIEWABLE_STATUSES = List.of(
            OrderStatus.DELIVERED,
            OrderStatus.COMPLETED
    );

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final LocalizationUtils localizationUtils;

    @Override
    public List<CommentResponse> getCommentsByProduct(Long productId) {
        Sort sort = Sort.by(Sort.Direction.DESC, "id");
        List<Comment> comments = commentRepository.findByProductId(productId, sort);

        return comments.stream()
                .map(CommentResponse::fromComment)
                .collect(Collectors.toList());
    }

    @Override
    public List<CommentResponse> getCommentsByUserAndProduct(Long userId, Long productId) {
        List<Comment> comments = commentRepository.findByUserIdAndProductId(userId, productId);

        return comments.stream()
                .map(CommentResponse::fromComment)
                .collect(Collectors.toList());
    }

    @Override
    public boolean canUserReviewProduct(Long userId, Long productId) {
        if (userId == null || productId == null) {
            return false;
        }
        return orderRepository.existsPurchasedProductWithStatuses(userId, productId, REVIEWABLE_STATUSES);
    }

    @Override
    @Transactional
    public CommentResponse insertComment(CommentDTO dto, Long currentUserId) {
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new AppException(
                        ErrorCode.USER_NOT_EXISTED,
                        localizationUtils.getMessage("user.error.not_found")
                ));

        Product product = productRepository.findById(dto.getProductId())
                .orElseThrow(() -> new AppException(
                        ErrorCode.PRODUCT_NOT_AVAILABLE,
                        localizationUtils.getMessage("product.error.not_found")
                ));

        if (!canUserReviewProduct(currentUserId, product.getId())) {
            throw new AppException(
                    ErrorCode.FORBIDDEN,
                    "Chỉ khách hàng đã mua và giao hàng thành công mới có thể đánh giá sản phẩm này."
            );
        }

        int normalizedRating = normalizeRating(dto.getRating());
        Comment comment = Comment.builder()
                .user(user)
                .product(product)
                .content(dto.getContent().trim())
                .rating(normalizedRating)
                .build();

        try {
            Comment savedComment = commentRepository.save(comment);
            return CommentResponse.fromComment(savedComment);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("comment.error.create_failed"));
        }
    }

    @Override
    @Transactional
    public CommentResponse updateCommentByUser(Long commentId, CommentDTO dto, Long currentUserId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(
                        ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("comment.error.not_found" )
                ));

        if (!Objects.equals(comment.getUser().getId(), currentUserId)) {
            throw new AppException(
                    ErrorCode.OPERATION_NOT_ALLOWED,
                    localizationUtils.getMessage("comment.error.not_owner")
            );
        }

        comment.setContent(dto.getContent().trim());
        if (dto.getRating() != null) {
            comment.setRating(normalizeRating(dto.getRating()));
        }

        try {
            Comment updatedComment = commentRepository.save(comment);
            return CommentResponse.fromComment(updatedComment);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("comment.error.update_failed"));
        }
    }

    private int normalizeRating(Integer rating) {
        if (rating == null) {
            return 5;
        }
        return Math.max(1, Math.min(5, rating));
    }

    @Override
    @Transactional
    public void deleteCommentByUser(Long commentId, Long currentUserId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(
                        ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("comment.error.not_found")
                ));

        if (!Objects.equals(comment.getUser().getId(), currentUserId)) {
            throw new AppException(
                    ErrorCode.OPERATION_NOT_ALLOWED,
                    localizationUtils.getMessage("comment.error.not_owner")
            );
        }

        try {
            commentRepository.delete(comment);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("comment.error.delete_failed"));
        }
    }

    @Override
    @Transactional
    public void deleteCommentByAdmin(Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(
                        ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("comment.error.not_found")
                ));

        try {
            commentRepository.delete(comment);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("comment.error.delete_failed"));
        }
    }
}