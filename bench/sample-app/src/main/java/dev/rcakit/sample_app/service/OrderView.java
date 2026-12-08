package dev.rcakit.sample_app.service;

import dev.rcakit.sample_app.domain.CustomerOrder;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderView(Long id, String customerName, String status, Instant createdAt,
                        List<ItemView> items, BigDecimal total) {

    public record ItemView(String product, int quantity, BigDecimal unitPrice) {}

    public static OrderView from(CustomerOrder o) {
        return new OrderView(
                o.getId(),
                o.getCustomer().getName(),
                o.getStatus().name(),
                o.getCreatedAt(),
                o.getItems().stream()
                        .map(i -> new ItemView(i.getProduct().getName(), i.getQuantity(), i.getUnitPrice()))
                        .toList(),
                o.total());
    }
}