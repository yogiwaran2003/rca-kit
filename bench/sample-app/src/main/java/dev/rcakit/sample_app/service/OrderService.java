package dev.rcakit.sample_app.service;

import dev.rcakit.sample_app.domain.Customer;
import dev.rcakit.sample_app.domain.CustomerOrder;
import dev.rcakit.sample_app.domain.Payment;
import dev.rcakit.sample_app.domain.Product;
import dev.rcakit.sample_app.repo.CustomerRepository;
import dev.rcakit.sample_app.repo.OrderRepository;
import dev.rcakit.sample_app.repo.PaymentRepository;
import dev.rcakit.sample_app.repo.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final PaymentRepository payments;

    public OrderService(OrderRepository orders, CustomerRepository customers,
                        ProductRepository products, PaymentRepository payments) {
        this.orders = orders;
        this.customers = customers;
        this.products = products;
        this.payments = payments;
    }

    @Transactional(readOnly = true)
    public OrderView getOrder(long id) {
        return orders.findWithItems(id)
                .map(OrderView::from)
                .orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<OrderView> listOrders() {
        return orders.findAllWithItems().stream().map(OrderView::from).toList();
    }

    @Transactional
    public OrderView placeOrder(PlaceOrderRequest request) {
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new NotFoundException("Customer " + request.customerId() + " not found"));

        CustomerOrder order = new CustomerOrder(customer);
        for (PlaceOrderRequest.Line line : request.items()) {
            Product product = products.findById(line.productId())
                    .orElseThrow(() -> new NotFoundException("Product " + line.productId() + " not found"));
            product.removeStock(line.quantity());
            order.addItem(product, line.quantity());
        }

        orders.save(order);
        payments.save(new Payment(order, order.total()));
        order.markPaid();
        return OrderView.from(order);
    }
}