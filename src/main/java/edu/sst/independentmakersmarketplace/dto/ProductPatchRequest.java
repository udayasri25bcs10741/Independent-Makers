package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

/** PATCH preserves omitted fields; explicit null for required listing fields is invalid. */
public class ProductPatchRequest {
    @Size(min=2,max=100) private String name;
    @Size(min=5,max=1000) private String description;
    private String status, photoUrl;
    @Size(max=10) private List<@NotBlank @Size(min=1,max=40) String> categoryTags;
    @Positive private Long sellerId;
    private BigDecimal price;
    private Integer stockQuantity;
    private boolean nameSupplied, descriptionSupplied, categoryTagsSupplied, sellerIdSupplied;

    public ProductPatchRequest() { }
    public ProductPatchRequest(String name, String description, List<String> categoryTags, Long sellerId,
                               BigDecimal price, Integer stockQuantity, String photoUrl, String status) {
        this.name=name; this.description=description; this.categoryTags=categoryTags; this.sellerId=sellerId;
        this.price=price; this.stockQuantity=stockQuantity; this.photoUrl=photoUrl; this.status=status;
        nameSupplied=name!=null; descriptionSupplied=description!=null; categoryTagsSupplied=categoryTags!=null; sellerIdSupplied=sellerId!=null;
    }
    @JsonProperty("name") public String name() { return name; }
    @JsonSetter(value="name", nulls=Nulls.FAIL) public void setName(String v) { nameSupplied=true; name=v; }
    @JsonProperty("description") public String description() { return description; }
    @JsonSetter(value="description", nulls=Nulls.FAIL) public void setDescription(String v) { descriptionSupplied=true; description=v; }
    @JsonProperty("categoryTags") @Size(max=10) public List<@NotBlank @Size(min=1,max=40) String> categoryTags() { return categoryTags; }
    @JsonSetter(value="categoryTags", nulls=Nulls.FAIL) public void setCategoryTags(List<String> v) { categoryTagsSupplied=true; categoryTags=v; }
    @JsonProperty("sellerId") public Long sellerId() { return sellerId; }
    @JsonSetter(value="sellerId", nulls=Nulls.FAIL) public void setSellerId(Long v) { sellerIdSupplied=true; sellerId=v; }
    @JsonProperty("price") public BigDecimal price() { return price; }
    @JsonProperty("price") public void setPrice(BigDecimal v) { price=v; }
    @JsonProperty("stockQuantity") public Integer stockQuantity() { return stockQuantity; }
    @JsonProperty("stockQuantity") public void setStockQuantity(Integer v) { stockQuantity=v; }
    @JsonProperty("photoUrl") public String photoUrl() { return photoUrl; }
    @JsonProperty("photoUrl") public void setPhotoUrl(String v) { photoUrl=v; }
    @JsonProperty("status") public String status() { return status; }
    @JsonProperty("status") public void setStatus(String v) { status=v; }
    public boolean nameSupplied() { return nameSupplied; }
    public boolean descriptionSupplied() { return descriptionSupplied; }
    public boolean categoryTagsSupplied() { return categoryTagsSupplied; }
    public boolean sellerIdSupplied() { return sellerIdSupplied; }
}

