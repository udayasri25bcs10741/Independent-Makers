package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.NotificationResponse;
import edu.sst.independentmakersmarketplace.service.NotificationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service = service; }

    @GetMapping
    public List<NotificationResponse> findMine() { return service.findMine(); }

    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id) { return service.markRead(id); }
}
