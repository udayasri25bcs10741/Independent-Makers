package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * Lab 02 requires only name, description, categoryTags, and sellerId. The remaining
 * fields belong to later labs and are optional; services apply safe defaults when
 * they are omitted.
 */
public record ProductCreateRequest(
        @NotBlank String name,
        String description,
        List<@NotBlank String> categoryTags,
        @NotNull Long sellerId,
        BigDecimal price,
        Integer stockQuantity,
        String photoUrl,
        String status) { }
