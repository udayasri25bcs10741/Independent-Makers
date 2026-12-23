package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Lab 02 requires only name, description, categoryTags, and sellerId. The remaining
 * fields belong to later labs and are optional; services apply safe defaults when
 * they are omitted.
 */
public record ProductCreateRequest(
        @NotBlank @Size(min=2, max=100) String name,
        @NotBlank @Size(min=5, max=1000) String description,
        @NotNull @Size(max=10) List<@NotBlank @Size(min=1, max=40) String> categoryTags,
        @NotNull @Positive Long sellerId,
        BigDecimal price,
        Integer stockQuantity,
        String photoUrl,
        String status) { }

