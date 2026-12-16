package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public record SellerProfileResponse(Long id, String shopName, String contactEmail,
                                    String shopDescription, List<String> makerCategories) { }
