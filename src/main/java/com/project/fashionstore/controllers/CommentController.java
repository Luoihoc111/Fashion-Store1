package com.project.fashionstore.controllers;

import com.project.fashionstore.components.SecurityUtils;
import com.project.fashionstore.dtos.CommentDTO;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.responses.CommentResponse;
import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.services.CommentService;
import com.project.fashionstore.utils.LocalizationUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${api.prefix}/comments")
@RequiredArgsConstructor
public class CommentController {
    private final CommentService commentService;
    private final SecurityUtils securityUtils;
    private final LocalizationUtils localizationUtils;

    @GetMapping("/user/can-review")
    public ResponseEntity<ResponseObject> canReviewProduct(
            @RequestParam("product_id") Long productId
    ) {
        User loginUser = securityUtils.getLoggedInUser();
        boolean canReview = commentService.canUserReviewProduct(loginUser.getId(), productId);
        List<CommentResponse> myReviews = commentService.getCommentsByUserAndProduct(loginUser.getId(), productId);

        return ResponseEntity.ok(ResponseObject.builder()
                .status(HttpStatus.OK)
                .data(Map.of(
                        "can_review", canReview,
                        "my_reviews", myReviews
                ))
                .build());
    }

    @GetMapping("/public/get-all")
    public ResponseEntity<ResponseObject> getAllComments(
            @RequestParam(value = "user_id", required = false) Long userId,
            @RequestParam("product_id") Long productId
    ) {
        List<CommentResponse> commentResponses;
        if (userId == null) {
            commentResponses = commentService.getCommentsByProduct(productId);
        } else {
            commentResponses = commentService.getCommentsByUserAndProduct(userId, productId);
        }
        return ResponseEntity.ok().body(ResponseObject.builder()
                .status(HttpStatus.OK)
                .data(commentResponses)
                .build());
    }

    @PostMapping("/user/create")
    public ResponseEntity<ResponseObject> insertComment(
            @Valid @RequestBody CommentDTO commentDTO
    ) {
        User loginUser = securityUtils.getLoggedInUser();

        CommentResponse commentResponse = commentService.insertComment(commentDTO, loginUser.getId());

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .status(HttpStatus.OK)
                        .data(commentResponse)
                        .build());
    }

    @PutMapping("/user/update/{id}")
    public ResponseEntity<ResponseObject> updateCommentByUser(
            @PathVariable("id") Long commentId,
            @Valid @RequestBody CommentDTO commentDTO
    ) {
        User loginUser = securityUtils.getLoggedInUser();

        CommentResponse commentResponse = commentService.updateCommentByUser(commentId, commentDTO, loginUser.getId());

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .status(HttpStatus.OK)
                        .data(commentResponse)
                        .build());
    }

    @DeleteMapping("/user/delete/{id}")
    public ResponseEntity<ResponseObject> deleteCommentByUser(@PathVariable("id") Long commentId) {
        User loginUser = securityUtils.getLoggedInUser();
        commentService.deleteCommentByUser(commentId, loginUser.getId());

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .message(localizationUtils.getMessage("comment.delete.success"))
                        .status(HttpStatus.OK)
                        .build());
    }
    @PreAuthorize("hasAuthority('COMMENT_MODERATE')")
    @DeleteMapping("/admin/delete/{id}")
    public ResponseEntity<ResponseObject> deleteCommentByAdmin(@PathVariable("id") Long commentId) {
        commentService.deleteCommentByAdmin(commentId);

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .message(localizationUtils.getMessage("comment.delete.success"))
                        .status(HttpStatus.OK)
                        .build());
    }
}