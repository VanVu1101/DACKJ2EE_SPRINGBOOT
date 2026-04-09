package com.example.DACKJ2EE.Model;

public class StockUpdatePayload {
    private Long productId;
    private int quantity;

    public StockUpdatePayload() {
    }

    public StockUpdatePayload(Long productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}

