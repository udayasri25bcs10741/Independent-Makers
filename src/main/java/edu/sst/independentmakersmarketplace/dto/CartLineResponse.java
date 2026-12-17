package edu.sst.independentmakersmarketplace.dto;

import java.math.BigDecimal;

public record CartLineResponse(Long productId, String productName, Long sellerId, String sellerName,
                               BigDecimal unitPrice, int availableStock, int quantity, BigDecimal lineTotal) { }
