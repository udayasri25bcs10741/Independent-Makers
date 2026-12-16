package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.List;

public record ProductPatchRequest(@NotBlank String name, String description, List<@NotBlank String> categoryTags,
                                  Long sellerId, @DecimalMin("0.01") BigDecimal price,
                                  @Min(0) Integer inventory) { }
