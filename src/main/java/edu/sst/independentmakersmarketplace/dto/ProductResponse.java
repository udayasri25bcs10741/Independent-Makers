package edu.sst.independentmakersmarketplace.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductResponse(Long id, String name, String description, List<String> categoryTags,
                              Long sellerId, BigDecimal price, int stockQuantity, String photoUrl, String status) { }
