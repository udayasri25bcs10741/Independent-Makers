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
        return sellerOrdersFor(user);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findSellerOrders() {
        UserAccount sellerUser = currentUser.requireRole(AccountRole.SELLER);
        return sellerOrdersFor(sellerUser);
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        MarketplaceOrder order = orders.findDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + id + " was not found"));
        requireParticipant(order);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse track(Long id) {
        MarketplaceOrder order = orders.findDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + id + " was not found"));
        UserAccount user = currentUser.requireRole(AccountRole.SHOPPER);
        if (!order.getShopper().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot view this order");
        }
        return toResponse(order);
    }

    public OrderResponse shipOrder(Long id) {
        MarketplaceOrder order = orders.findForUpdateById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + id + " was not found"));
        UserAccount sellerUser = currentUser.requireRole(AccountRole.SELLER);
        if (order.getSeller().getUserAccount() == null || !order.getSeller().getUserAccount().getId().equals(sellerUser.getId())) {
            throw new AccessDeniedException("You do not own this order");
        }
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new InvalidRequestException("Only placed orders can be marked as shipped");
        }
        order.setStatus(OrderStatus.SHIPPED);
        notifications.create(order.getShopper(), order, "Order " + order.getId() + " has been shipped.");
        return toResponse(order);
    }

    private List<OrderResponse> sellerOrdersFor(UserAccount sellerUser) {
        List<Long> sellerProfileIds = currentUser.requireSellerProfileIds(sellerUser);
        return orders.findBySeller_IdInOrderByCreatedAtDesc(sellerProfileIds).stream().map(this::toResponse).toList();
    }

    private void requireParticipant(MarketplaceOrder order) {
        UserAccount user = currentUser.requireUser();
        boolean shopper = order.getShopper().getId().equals(user.getId());
        boolean seller = order.getSeller().getUserAccount() != null && order.getSeller().getUserAccount().getId().equals(user.getId());
        if (!shopper && !seller) throw new AccessDeniedException("You cannot view this order");
    }

    private OrderResponse toResponse(MarketplaceOrder order) {
        List<OrderItemResponse> items = order.getItems().stream().map(item -> new OrderItemResponse(item.getProduct().getId(),
                item.getProductName(), item.getUnitPrice(), item.getQuantity(), item.getSubtotal())).toList();
        return new OrderResponse(order.getId(), order.getShopper().getId(), order.getSeller().getId(),
                order.getSeller().getShopName(), order.getStatus().name(), order.getPaymentStatus().name(), order.getTotalAmount(),
                order.getPaymentReference(), order.getCreatedAt(), items);
    }
}
