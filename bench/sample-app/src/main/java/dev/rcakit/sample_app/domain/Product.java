package dev.rcakit.sample_app.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private BigDecimal price;
    private int stock;

    @Version
    private Long version;

    protected Product() {}

    public void removeStock(int quantity) {
        if (quantity > stock) {
            throw new OutOfStockException(name, stock, quantity);
        }
        stock -= quantity;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
}