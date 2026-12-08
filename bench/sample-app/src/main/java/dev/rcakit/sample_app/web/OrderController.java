package dev.rcakit.sample_app.web;

import dev.rcakit.sample_app.service.OrderService;
import dev.rcakit.sample_app.service.OrderView;
import dev.rcakit.sample_app.service.PlaceOrderRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public OrderView get(@PathVariable long id) {
        return service.getOrder(id);
    }

    @GetMapping
    public List<OrderView> list() {
        return service.listOrders();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView place(@Valid @RequestBody PlaceOrderRequest request) {
        return service.placeOrder(request);
    }
}