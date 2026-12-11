package com.project.fashionstore.entity;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.project.fashionstore.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "comments")
@Data//toString
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Comment extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_id")
    @JsonBackReference
    private Product product;

    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonBackReference
    private User user;

    @Column(name = "content", length = 1000 )
    private String content;

    @Column(name = "rating")
    @Builder.Default
    private Integer rating = 5;
}
