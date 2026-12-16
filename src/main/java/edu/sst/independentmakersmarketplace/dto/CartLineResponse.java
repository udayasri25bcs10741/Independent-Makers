package edu.sst.independentmakersmarketplace.dto;

import java.math.BigDecimal;

public record CartLineResponse(Long productId, String productName, Long sellerId, String sellerName,
                               BigDecimal unitPrice, int availableInventory, int quantity, BigDecimal lineTotal) { }
