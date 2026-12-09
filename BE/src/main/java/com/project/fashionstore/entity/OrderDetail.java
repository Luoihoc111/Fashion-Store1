package com.project.fashionstore.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "order_details")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties({"order"})
public class OrderDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "order_id")
    @JsonBackReference
    private Order order;

    @ManyToOne
    @JoinColumn(name = "product_id")
    @JsonIgnoreProperties("product")
    private Product product;

    @Column(name = "cost")
    private Double cost;

    @ManyToOne
    @JoinColumn(name = "size_id")
    private SizeProduct sizeProduct;


    @Column(name = "totalcost", nullable = true)
    private Double totalcost;

    @Column(name = "price", nullable = false)
    private Double price;

    @Column(name = "number_of_products", nullable = false)
    private int numberOfProducts;

    @Column(name = "total_money", nullable = false)
    private Double totalMoney;

    @ManyToOne
    @JoinColumn(name = "coupon_id")
    private Coupon coupon;
}