package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.NotificationResponse;
import edu.sst.independentmakersmarketplace.entity.InboxNotification;
import edu.sst.independentmakersmarketplace.entity.MarketplaceOrder;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.InboxNotificationRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {
    private final InboxNotificationRepository notifications;
    private final CurrentUserService currentUser;

    public NotificationService(InboxNotificationRepository notifications, CurrentUserService currentUser) {
        this.notifications = notifications; this.currentUser = currentUser;
    }

    public void create(UserAccount recipient, MarketplaceOrder order, String message) {
        notifications.save(new InboxNotification(recipient, order, message));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findMine() {
        UserAccount user = currentUser.requireUser();
        return notifications.findByRecipient_IdOrderByCreatedAtDesc(user.getId()).stream().map(this::toResponse).toList();
    }

    public NotificationResponse markRead(Long id) {
        UserAccount user = currentUser.requireUser();
        InboxNotification notification = notifications.findByIdAndRecipient_Id(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification " + id + " was not found"));
        notification.markRead();
        return toResponse(notifications.save(notification));
    }

    private NotificationResponse toResponse(InboxNotification notification) {
        Long orderId = notification.getOrder() == null ? null : notification.getOrder().getId();
        return new NotificationResponse(notification.getId(), orderId, notification.getMessage(), notification.isRead(), notification.getCreatedAt());
    }
}
