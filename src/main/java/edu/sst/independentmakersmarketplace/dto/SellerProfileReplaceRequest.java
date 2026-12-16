package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record SellerProfileReplaceRequest(
        @NotBlank String shopName,
        @NotBlank @Email String contactEmail,
        String shopDescription,
        List<@NotBlank String> makerCategories) { }
