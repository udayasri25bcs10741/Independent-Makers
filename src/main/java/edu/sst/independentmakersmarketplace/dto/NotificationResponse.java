package edu.sst.independentmakersmarketplace.dto;

import java.time.Instant;

public record NotificationResponse(Long id, String message, Instant createdAt, Instant readAt) { }
