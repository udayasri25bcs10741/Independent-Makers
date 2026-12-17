package edu.sst.independentmakersmarketplace.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * PATCH request for a product listing.
 *
 * <p>Every field is optional. An omitted field and an explicitly supplied JSON null
 * are both treated as "not supplied", so the existing value is preserved. To clear
 * an editable field, use PUT with the complete replacement state.</p>
 */
public record ProductPatchRequest(
        String name,
        String description,
        List<String> categoryTags,
        Long sellerId,
        BigDecimal price,
        Integer stockQuantity,
        String photoUrl,
        String status) { }
