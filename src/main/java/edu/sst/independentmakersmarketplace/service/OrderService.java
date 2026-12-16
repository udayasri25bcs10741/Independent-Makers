package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.OrderItemResponse;
import edu.sst.independentmakersmarketplace.dto.OrderResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.MarketplaceOrder;
import edu.sst.independentmakersmarketplace.entity.OrderStatus;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.MarketplaceOrderRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {
    private final MarketplaceOrderRepository orders;
    private final CurrentUserService currentUser;
    private final NotificationService notifications;

    public OrderService(MarketplaceOrderRepository orders, CurrentUserService currentUser, NotificationService notifications) {
        this.orders = orders; this.currentUser = currentUser; this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findMine() {
        UserAccount user = currentUser.requireUser();
        if (user.getRole() == AccountRole.SHOPPER) {
            return orders.findByShopper_IdOrderByCreatedAtDesc(user.getId()).stream().map(this::toResponse).toList();
        }
        var seller = currentUser.requireSellerProfile(user);
        return orders.findBySeller_IdOrderByCreatedAtDesc(seller.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        MarketplaceOrder order = orders.findDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + id + " was not found"));
        requireParticipant(order);
        return toResponse(order);
    }

    public OrderResponse updateStatus(Long id, OrderStatus requestedStatus) {
        MarketplaceOrder order = orders.findForUpdateById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + id + " was not found"));
        UserAccount sellerUser = currentUser.requireRole(AccountRole.SELLER);
        if (order.getSeller().getUserAccount() == null || !order.getSeller().getUserAccount().getId().equals(sellerUser.getId())) {
            throw new AccessDeniedException("You do not own this order");
        }
        if (requestedStatus.ordinal() != order.getStatus().ordinal() + 1) {
            throw new InvalidRequestException("Order status must advance one step at a time");
        }
        order.setStatus(requestedStatus);
        notifications.create(order.getShopper(), "Order " + order.getId() + " is now " + requestedStatus + ".");
        return toResponse(order);
    }

    private void requireParticipant(MarketplaceOrder order) {
        UserAccount user = currentUser.requireUser();
        boolean shopper = order.getShopper().getId().equals(user.getId());
        boolean seller = order.getSeller().getUserAccount() != null && order.getSeller().getUserAccount().getId().equals(user.getId());
        if (!shopper && !seller) throw new AccessDeniedException("You cannot view this order");
    }

    private OrderResponse toResponse(MarketplaceOrder order) {
        List<OrderItemResponse> items = order.getItems().stream().map(item -> new OrderItemResponse(item.getProductId(),
                item.getProductName(), item.getUnitPrice(), item.getQuantity(),
                item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))).toList();
        return new OrderResponse(order.getId(), order.getShopper().getId(), order.getSeller().getId(),
                order.getSeller().getShopName(), order.getStatus(), order.getTotal(), order.getPaymentReference(),
                order.getCreatedAt(), items);
    }
}
