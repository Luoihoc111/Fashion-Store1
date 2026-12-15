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
    // Lay toan bo danh gia cua 1 san pham (moi nhat len truoc)
    public List<CommentResponse> getCommentsByProduct(Long productId) {
        Sort sort = Sort.by(Sort.Direction.DESC, "id");
        List<Comment> comments = commentRepository.findByProductId(productId, sort);

        return comments.stream()
                .map(CommentResponse::fromComment)
                .collect(Collectors.toList());
    }

    @Override
    // Lay danh gia cua 1 user cu the cho 1 san pham
    public List<CommentResponse> getCommentsByUserAndProduct(Long userId, Long productId) {
        List<Comment> comments = commentRepository.findByUserIdAndProductId(userId, productId);

        return comments.stream()
                .map(CommentResponse::fromComment)
                .collect(Collectors.toList());
    }

    @Override
    // Kiem tra user da mua san pham va don co trang thai DELIVERED/COMPLETED chua moi cho phep danh gia
    public boolean canUserReviewProduct(Long userId, Long productId) {
        if (userId == null || productId == null) {
            return false;
        }
        return orderRepository.existsPurchasedProductWithStatuses(userId, productId, REVIEWABLE_STATUSES);
    }

    @Override
    @Transactional
    // Dang danh gia moi (chi cho phep khi da mua va giao hang thanh cong)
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

        // Chan khach chua mua hoac don chua giao danh gia (goi canUserReviewProduct() o CommentServiceImpl.java dong 64)
        if (!canUserReviewProduct(currentUserId, product.getId())) {
            throw new AppException(
                    ErrorCode.FORBIDDEN,
                    "Chỉ khách hàng đã mua và giao hàng thành công mới có thể đánh giá sản phẩm này."
            );
        }

        // Kep so sao trong khoang 1..5 (goi normalizeRating() o CommentServiceImpl.java dong 141)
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
    // User tu sua danh gia cua chinh minh (kiem tra dung chu so huu comment)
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
            comment.setRating(normalizeRating(dto.getRating())); // Goi normalizeRating() dong 141
        }

        try {
            Comment updatedComment = commentRepository.save(comment);
            return CommentResponse.fromComment(updatedComment);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("comment.error.update_failed"));
        }
    }

    // Chuan hoa so sao danh gia nam trong khoang 1 den 5
    private int normalizeRating(Integer rating) {
        if (rating == null) {
            return 5;
        }
        return Math.max(1, Math.min(5, rating));
    }

    // Nguoi dung tu xoa binh luan cua chinh minh (kiem tra dung chu so huu moi cho xoa)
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

    // Admin xoa binh luan vi pham cua bat ky ai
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