package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(@NotNull OrderStatus status) { }
