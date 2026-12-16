package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.CartItemRequest;
import edu.sst.independentmakersmarketplace.dto.CartQuantityRequest;
import edu.sst.independentmakersmarketplace.dto.CartResponse;
import edu.sst.independentmakersmarketplace.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CartService service;
    public CartController(CartService service) { this.service = service; }

    @GetMapping
    public CartResponse getCart() { return service.getCart(); }

    @PostMapping("/items")
    public CartResponse addItem(@Valid @RequestBody CartItemRequest request) { return service.addItem(request); }

    @PatchMapping("/items/{productId}")
    public CartResponse updateItem(@PathVariable Long productId, @Valid @RequestBody CartQuantityRequest request) {
        return service.updateItem(productId, request);
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(@PathVariable Long productId) { return service.removeItem(productId); }
}
