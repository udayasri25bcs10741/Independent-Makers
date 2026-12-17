package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * PATCH request for a seller profile.
 *
 * <p>Every field is optional. An omitted field and an explicitly supplied JSON null
 * are both treated as "not supplied", so the existing value is preserved. To clear
 * a field, use PUT with the complete replacement state.</p>
 */
public record SellerProfilePatchRequest(
        String shopName,
        String contactEmail,
        String shopDescription,
        List<String> makerCategories) { }
