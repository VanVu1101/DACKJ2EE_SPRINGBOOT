package com.example.DACKJ2EE.Model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "order_details")
@Getter
@Setter
public class OrderDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    private int quantity;
    private double price; // Price at the time of purchase
    private String size;

    public OrderDetail() {
    }

    public OrderDetail(Order order, Product product, int quantity, double price, String size) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.price = price;
        this.size = size;
    }
}
