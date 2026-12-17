package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "seller_profiles", uniqueConstraints = @UniqueConstraint(name = "uk_seller_contact_email", columnNames = "contact_email"))
public class SellerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "shop_name", nullable = false)
    private String shopName;

    @NotBlank
    @Email
    @Column(name = "contact_email", nullable = false, unique = true)
    private String contactEmail;

    @Column(name = "shop_description", columnDefinition = "text")
    private String shopDescription;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "seller_maker_categories", joinColumns = @JoinColumn(name = "seller_profile_id"))
    @Column(name = "category", nullable = false)
    private List<String> makerCategories = new ArrayList<>();

    // ManyToOne because the shared Lab 02 demo seller may own several profiles.
    // Real authenticated sellers are still limited to one profile by SellerProfileService.
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount userAccount;

    protected SellerProfile() { }

    public SellerProfile(String shopName, String contactEmail, String shopDescription, List<String> makerCategories) {
        this.shopName = shopName;
        this.contactEmail = contactEmail == null ? null : contactEmail.trim().toLowerCase(java.util.Locale.ROOT);
        this.shopDescription = shopDescription;
        this.makerCategories = new ArrayList<>(makerCategories == null ? List.of() : makerCategories);
    }

    public Long getId() { return id; }
    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail == null ? null : contactEmail.trim().toLowerCase(java.util.Locale.ROOT); }
    public String getShopDescription() { return shopDescription; }
    public void setShopDescription(String shopDescription) { this.shopDescription = shopDescription; }
    public List<String> getMakerCategories() { return makerCategories; }
    public void setMakerCategories(List<String> makerCategories) { this.makerCategories = new ArrayList<>(makerCategories == null ? List.of() : makerCategories); }
    public UserAccount getUserAccount() { return userAccount; }
    public void setUserAccount(UserAccount userAccount) { this.userAccount = userAccount; }
}
