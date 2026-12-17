package edu.sst.independentmakersmarketplace.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, Long shopperId, Long sellerId, String sellerName,
                            String status, String paymentStatus, BigDecimal totalAmount,
                            String paymentReference, Instant createdAt, List<OrderItemResponse> items) { }
