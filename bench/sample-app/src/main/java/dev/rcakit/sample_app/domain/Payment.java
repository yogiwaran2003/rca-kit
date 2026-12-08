package dev.rcakit.sample_app.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class Payment {

    public enum Status { CAPTURED, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private CustomerOrder order;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private Status status;

    private Instant createdAt;

    protected Payment() {}

    public Payment(CustomerOrder order, BigDecimal amount) {
        this.order = order;
        this.amount = amount;
        this.status = Status.CAPTURED;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public Status getStatus() { return status; }
}