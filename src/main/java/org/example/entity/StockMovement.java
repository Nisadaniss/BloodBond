package org.example.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "stock_movements")
public class StockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long stockId;
    private int quantity;
    private String reason;

    protected StockMovement() {
    }

    public StockMovement(Long stockId, int quantity, String reason) {
        this.stockId = stockId;
        this.quantity = quantity;
        this.reason = reason;
    }
}