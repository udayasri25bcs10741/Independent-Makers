package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.CheckoutRequest;
import edu.sst.independentmakersmarketplace.dto.OrderItemResponse;
import edu.sst.independentmakersmarketplace.dto.OrderResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.Cart;
import edu.sst.independentmakersmarketplace.entity.CartItem;
import edu.sst.independentmakersmarketplace.entity.MarketplaceOrder;
import edu.sst.independentmakersmarketplace.entity.OrderItem;
import edu.sst.independentmakersmarketplace.entity.PaymentStatus;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.ProductStatus;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.CartRepository;
import edu.sst.independentmakersmarketplace.repository.MarketplaceOrderRepository;
import edu.sst.independentmakersmarketplace.repository.ProductLockRepository;
import edu.sst.independentmakersmarketplace.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutService {
    private final CartRepository carts;
    private final UserAccountRepository users;
    private final ProductLockRepository lockedProducts;
    private final MarketplaceOrderRepository orders;
    private final CurrentUserService currentUser;
    private final SimulatedPaymentService payments;
    private final NotificationService notifications;

    public CheckoutService(CartRepository carts, UserAccountRepository users, ProductLockRepository lockedProducts,
                           MarketplaceOrderRepository orders, CurrentUserService currentUser,
                           SimulatedPaymentService payments, NotificationService notifications) {
        this.carts = carts; this.users = users; this.lockedProducts = lockedProducts; this.orders = orders;
        this.currentUser = currentUser; this.payments = payments; this.notifications = notifications;
    }

    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {
        UserAccount shopper = currentUser.requireRole(AccountRole.SHOPPER);
        users.findForUpdateById(shopper.getId()).orElseThrow(() -> new ResourceNotFoundException("Shopper account was not found"));
        Cart cart = carts.findForUpdateByShopperId(shopper.getId())
                .orElseThrow(() -> new InvalidRequestException("The shopping cart is empty"));
        if (cart.getItems().isEmpty()) throw new InvalidRequestException("The shopping cart is empty");

        List<Long> productIds = cart.getItems().stream().map(item -> item.getProduct().getId()).distinct().toList();
        List<Product> products = lockedProducts.findAllByIdInOrderByIdForUpdate(productIds);
        Map<Long, Product> productById = new HashMap<>();
        products.forEach(product -> productById.put(product.getId(), product));
        if (productById.size() != productIds.size()) throw new ResourceNotFoundException("A cart product no longer exists");

        Long sellerId = null;
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            Product product = productById.get(item.getProduct().getId());
            if (product.getStatus() != ProductStatus.PUBLISHED) {
                throw new InvalidRequestException("Product " + product.getId() + " is not available for purchase");
            }
            if (sellerId == null) sellerId = product.getOwner().getId();
            else if (!sellerId.equals(product.getOwner().getId())) {
                throw new InvalidRequestException("Checkout supports products from one seller at a time");
            }
            if (item.getQuantity() > product.getStockQuantity()) {
                throw new ConflictException("Insufficient inventory for product " + product.getId());
            }
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        String paymentReference = payments.authorize(request.paymentToken());
        MarketplaceOrder order = new MarketplaceOrder(shopper, products.get(0).getOwner(), total, paymentReference);
        order.setPaymentStatus(PaymentStatus.SUCCESS);
        for (CartItem item : cart.getItems()) {
            Product product = productById.get(item.getProduct().getId());
            product.setStockQuantity(product.getStockQuantity() - item.getQuantity());
            order.addItem(new OrderItem(product, product.getName(), product.getPrice(), item.getQuantity()));
        }
        MarketplaceOrder saved = orders.save(order);
        cart.clear();
        carts.save(cart);
        notifications.create(shopper, saved, "Order " + saved.getId() + " was placed successfully.");
        notifications.create(saved.getSeller().getUserAccount(), saved, "A new order was placed for your shop.");
        return toResponse(saved);
    }

    private OrderResponse toResponse(MarketplaceOrder order) {
        List<OrderItemResponse> items = order.getItems().stream().map(item -> new OrderItemResponse(item.getProduct().getId(),
                item.getProductName(), item.getUnitPrice(), item.getQuantity(), item.getSubtotal())).toList();
        return new OrderResponse(order.getId(), order.getShopper().getId(), order.getSeller().getId(),
                order.getSeller().getShopName(), order.getStatus().name(), order.getPaymentStatus().name(), order.getTotalAmount(),
                order.getPaymentReference(), order.getCreatedAt(), items);
    }
}
