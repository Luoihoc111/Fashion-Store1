package com.project.fashionstore.responses;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TopThumbnailResponse {
    private Long id;
    private String name;
    private String thumbnailUrl;
    private String discountBadge;
    private String categoryName;
}