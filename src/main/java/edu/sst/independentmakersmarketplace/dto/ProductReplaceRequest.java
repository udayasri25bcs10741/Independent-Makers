package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public record ProductReplaceRequest(
        @NotBlank String name,
        String description,
        List<@NotBlank String> categoryTags,
        @NotNull Long sellerId,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @Min(0) int inventory) { }
