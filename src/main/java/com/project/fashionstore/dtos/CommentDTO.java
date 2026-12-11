package com.project.fashionstore.dtos;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CommentDTO {

    @NotNull(message = "product_id không được để trống")
    @JsonProperty("product_id")
    private Long productId;

    @NotBlank(message = "Nội dung đánh giá không được để trống")
    @JsonProperty("content")
    private String content;

    @Min(value = 1, message = "Số sao tối thiểu là 1")
    @Max(value = 5, message = "Số sao tối đa là 5")
    @JsonProperty("rating")
    private Integer rating;
}
