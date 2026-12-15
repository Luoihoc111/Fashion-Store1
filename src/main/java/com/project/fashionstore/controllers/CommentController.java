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

    // Kiem tra user hien tai co quyen danh gia san pham nay khong (chi khi da mua & giao thanh cong)
    @GetMapping("/user/can-review")
    public ResponseEntity<ResponseObject> canReviewProduct(
            @RequestParam("product_id") Long productId
    ) {
        User loginUser = securityUtils.getLoggedInUser(); // Goi getLoggedInUser() o components/SecurityUtils.java (dong 11)
        boolean canReview = commentService.canUserReviewProduct(loginUser.getId(), productId); // Goi canUserReviewProduct() o CommentServiceImpl.java (dong 64)
        List<CommentResponse> myReviews = commentService.getCommentsByUserAndProduct(loginUser.getId(), productId); // Goi getCommentsByUserAndProduct() dong 55

        return ResponseEntity.ok(ResponseObject.builder()
                .status(HttpStatus.OK)
                .data(Map.of(
                        "can_review", canReview,
                        "my_reviews", myReviews
                ))
                .build());
    }

    // Cong khai: lay tat ca danh gia cua 1 san pham (hoac loc theo userId)
    @GetMapping("/public/get-all")
    public ResponseEntity<ResponseObject> getAllComments(
            @RequestParam(value = "user_id", required = false) Long userId,
            @RequestParam("product_id") Long productId
    ) {
        List<CommentResponse> commentResponses;
        if (userId == null) {
            commentResponses = commentService.getCommentsByProduct(productId); // Goi getCommentsByProduct() o CommentServiceImpl.java (dong 44)
        } else {
            commentResponses = commentService.getCommentsByUserAndProduct(userId, productId); // Goi getCommentsByUserAndProduct() dong 55
        }
        return ResponseEntity.ok().body(ResponseObject.builder()
                .status(HttpStatus.OK)
                .data(commentResponses)
                .build());
    }

    // User dang danh gia san pham moi
    @PostMapping("/user/create")
    public ResponseEntity<ResponseObject> insertComment(
            @Valid @RequestBody CommentDTO commentDTO
    ) {
        User loginUser = securityUtils.getLoggedInUser(); // Goi getLoggedInUser() o components/SecurityUtils.java (dong 11)

        CommentResponse commentResponse = commentService.insertComment(commentDTO, loginUser.getId()); // Goi insertComment() o CommentServiceImpl.java (dong 74)

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .status(HttpStatus.OK)
                        .data(commentResponse)
                        .build());
    }

    // User sua danh gia cua chinh minh
    @PutMapping("/user/update/{id}")
    public ResponseEntity<ResponseObject> updateCommentByUser(
            @PathVariable("id") Long commentId,
            @Valid @RequestBody CommentDTO commentDTO
    ) {
        User loginUser = securityUtils.getLoggedInUser(); // Goi getLoggedInUser() o components/SecurityUtils.java (dong 11)

        CommentResponse commentResponse = commentService.updateCommentByUser(commentId, commentDTO, loginUser.getId()); // Goi updateCommentByUser() o CommentServiceImpl.java (dong 114)

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .status(HttpStatus.OK)
                        .data(commentResponse)
                        .build());
    }

    // User tu xoa danh gia cua minh
    @DeleteMapping("/user/delete/{id}")
    public ResponseEntity<ResponseObject> deleteCommentByUser(@PathVariable("id") Long commentId) {
        User loginUser = securityUtils.getLoggedInUser(); // Goi getLoggedInUser() o components/SecurityUtils.java (dong 11)
        commentService.deleteCommentByUser(commentId, loginUser.getId()); // Goi deleteCommentByUser() o CommentServiceImpl.java (dong 151)

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .message(localizationUtils.getMessage("comment.delete.success"))
                        .status(HttpStatus.OK)
                        .build());
    }
    // Admin xoa binh luan vi pham (can quyen COMMENT_MODERATE)
    @PreAuthorize("hasAuthority('COMMENT_MODERATE')")
    @DeleteMapping("/admin/delete/{id}")
    public ResponseEntity<ResponseObject> deleteCommentByAdmin(@PathVariable("id") Long commentId) {
        commentService.deleteCommentByAdmin(commentId); // Goi deleteCommentByAdmin() o CommentServiceImpl.java (dong 174)

        return ResponseEntity.ok(
                ResponseObject.builder()
                        .message(localizationUtils.getMessage("comment.delete.success"))
                        .status(HttpStatus.OK)
                        .build());
    }
}