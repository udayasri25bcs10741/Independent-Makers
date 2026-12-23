package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SellerProfileReplaceRequest(
        @NotBlank @Size(min=2, max=100) String shopName,
        @NotBlank @Email @Size(max=254) String contactEmail,
        @NotBlank @Size(min=5, max=1000) String shopDescription,
        @NotNull @Size(max=10) List<@NotBlank @Size(min=1, max=40) String> makerCategories) { }

