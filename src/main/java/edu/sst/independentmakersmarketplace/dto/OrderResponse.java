package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, Long shopperId, Long sellerId, String sellerName,
                            OrderStatus status, BigDecimal total, String paymentReference,
                            Instant createdAt, List<OrderItemResponse> items) { }
