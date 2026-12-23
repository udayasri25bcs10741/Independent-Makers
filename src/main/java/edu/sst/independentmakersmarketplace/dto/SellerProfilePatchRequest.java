package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** PATCH preserves omitted fields; explicit null for required profile values is invalid. */
public class SellerProfilePatchRequest {
    @Size(min=2, max=100) private String shopName;
    @Email @Size(max=254) private String contactEmail;
    @Size(min=5, max=1000) private String shopDescription;
    @Size(max=10) private List<@NotBlank @Size(min=1, max=40) String> makerCategories;
    private boolean shopNameSupplied;
    private boolean contactEmailSupplied;
    private boolean shopDescriptionSupplied;
    private boolean makerCategoriesSupplied;

    public SellerProfilePatchRequest() { }
    public SellerProfilePatchRequest(String shopName, String contactEmail, String shopDescription, List<String> makerCategories) {
        this.shopName = shopName; this.contactEmail = contactEmail; this.shopDescription = shopDescription; this.makerCategories = makerCategories;
        this.shopNameSupplied = shopName != null; this.contactEmailSupplied = contactEmail != null;
        this.shopDescriptionSupplied = shopDescription != null; this.makerCategoriesSupplied = makerCategories != null;
    }
    @JsonProperty("shopName") public String shopName() { return shopName; }
    @JsonSetter(value="shopName", nulls=Nulls.FAIL) public void setShopName(String value) { shopNameSupplied = true; shopName = value; }
    @JsonProperty("contactEmail") public String contactEmail() { return contactEmail; }
    @JsonSetter(value="contactEmail", nulls=Nulls.FAIL) public void setContactEmail(String value) { contactEmailSupplied = true; contactEmail = value; }
    @JsonProperty("shopDescription") public String shopDescription() { return shopDescription; }
    @JsonSetter(value="shopDescription", nulls=Nulls.FAIL) public void setShopDescription(String value) { shopDescriptionSupplied = true; shopDescription = value; }
    @JsonProperty("makerCategories") public List<String> makerCategories() { return makerCategories; }
    @JsonSetter(value="makerCategories", nulls=Nulls.FAIL) public void setMakerCategories(List<String> value) { makerCategoriesSupplied = true; makerCategories = value; }
    public boolean shopNameSupplied() { return shopNameSupplied; }
    public boolean contactEmailSupplied() { return contactEmailSupplied; }
    public boolean shopDescriptionSupplied() { return shopDescriptionSupplied; }
    public boolean makerCategoriesSupplied() { return makerCategoriesSupplied; }
}

