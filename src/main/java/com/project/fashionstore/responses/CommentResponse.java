package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.base.BaseResponse;
import com.project.fashionstore.entity.Comment;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CommentResponse extends BaseResponse {
    @JsonProperty("id")
    private Long id;

    @JsonProperty("product_id")
    private Long productId;

    @JsonProperty("user_id")
    private Long userId;

    @JsonProperty("user_name")
    private String userName;

    @JsonProperty("content")
    private String content;

    @JsonProperty("rating")
    private Integer rating;

    @JsonProperty("user")
    private UserResponse userResponse;

    public static CommentResponse fromComment(Comment comment) {
        UserResponse userResponse = new UserResponse();
        userResponse.setId(comment.getUser().getId());
        userResponse.setFullName(comment.getUser().getFullName());

        CommentResponse response = CommentResponse.builder()
                .id(comment.getId())
                .productId(comment.getProduct() != null ? comment.getProduct().getId() : null)
                .userId(comment.getUser().getId())
                .userName(comment.getUser().getFullName())
                .content(comment.getContent())
                .rating(comment.getRating() != null ? comment.getRating() : 5)
                .userResponse(userResponse)
                .build();

        response.setCreatedAt(comment.getCreatedAt());
        response.setUpdatedAt(comment.getUpdatedAt());

        return response;
    }
}