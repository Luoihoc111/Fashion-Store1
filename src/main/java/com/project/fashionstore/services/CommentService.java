package com.project.fashionstore.services;

import com.project.fashionstore.dtos.CommentDTO;
import com.project.fashionstore.responses.CommentResponse;
import java.util.List;

public interface CommentService {
    List<CommentResponse> getCommentsByProduct(Long productId);

    List<CommentResponse> getCommentsByUserAndProduct(Long userId, Long productId);

    boolean canUserReviewProduct(Long userId, Long productId);

    CommentResponse insertComment(CommentDTO dto, Long currentUserId);

    CommentResponse updateCommentByUser(Long commentId, CommentDTO dto, Long currentUserId);

    void deleteCommentByUser(Long commentId, Long currentUserId);

    void deleteCommentByAdmin(Long commentId);
}