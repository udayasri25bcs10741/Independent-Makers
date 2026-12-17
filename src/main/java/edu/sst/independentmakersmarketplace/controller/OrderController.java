package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.OrderResponse;
import edu.sst.independentmakersmarketplace.service.OrderService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service) { this.service = service; }

    @GetMapping("/orders")
    public List<OrderResponse> findMine() { return service.findMine(); }

    @GetMapping("/orders/{id}")
    public OrderResponse findById(@PathVariable Long id) { return service.findById(id); }

    @GetMapping("/orders/{id}/tracking")
    public OrderResponse track(@PathVariable Long id) { return service.track(id); }

    @GetMapping("/seller/orders")
    public List<OrderResponse> findSellerOrders() { return service.findSellerOrders(); }

    @PatchMapping("/seller/orders/{id}/ship")
    public OrderResponse shipOrder(@PathVariable Long id) { return service.shipOrder(id); }
}
