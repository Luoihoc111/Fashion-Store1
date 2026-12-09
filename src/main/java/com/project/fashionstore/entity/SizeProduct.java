package com.project.fashionstore.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "size_product")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SizeProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private  Product product;

    @Column(name = "size_name", length = 100)
    private String sizeName;

    @Column(name = "color", length = 100)
    private String color;

    @Column(name = "total")
    private Long total;

}
