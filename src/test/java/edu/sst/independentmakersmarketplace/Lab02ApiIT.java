package edu.sst.independentmakersmarketplace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.ProductStatus;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.repository.CartRepository;
import edu.sst.independentmakersmarketplace.repository.InboxNotificationRepository;
import edu.sst.independentmakersmarketplace.repository.MarketplaceOrderRepository;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class Lab02ApiIT {
    static final String SELLER_EMAIL = "seller@example.test";

    @Autowired private WebApplicationContext context;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();
    @Autowired private UserAccountRepository users;
    @Autowired private SellerProfileRepository profiles;
    @Autowired private ProductRepository products;
    @Autowired private CartRepository carts;
    @Autowired private MarketplaceOrderRepository orders;
    @Autowired private InboxNotificationRepository notifications;

    private UserAccount seller;

    @BeforeEach
    void clearDatabase() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        notifications.deleteAll();
        orders.deleteAll();
        carts.deleteAll();
        products.deleteAll();
        profiles.deleteAll();
        users.deleteAll();
        seller = users.save(new UserAccount(SELLER_EMAIL, "hash", AccountRole.SELLER));
    }

    @Test
    void pagedCollectionsReportMetadataAndRejectInvalidPageParameters() throws Exception {
        long profileId = createProfile("Paged Studio", "paged@example.test", "A profile for page tests", "ceramics");
        long productId = createProduct(profileId);

        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(profileId))
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true)).andExpect(jsonPath("$.last").value(true));
        mockMvc.perform(get("/api/listings").param("page", "3").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.totalPages").value(1));
        mockMvc.perform(get("/api/profiles").param("page", "-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"));
        mockMvc.perform(get("/api/listings/search").param("tag", " "))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = Lab02ApiIT.SELLER_EMAIL, roles = "SELLER")
    void sellerProfileCrudPutPatchTagSearchAndErrors() throws Exception {
        long id = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "ceramics");

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].shopName").value("Clay Studio"));
        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contactEmail").value("clay@example.test"));
        mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id));
        mockMvc.perform(get("/api/profiles/search").param("tag", "wood"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalPages").value(0));

        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":"New Studio","contactEmail":"new@example.test",
                                 "shopDescription":"Updated description","makerCategories":["wood"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.shopName").value("New Studio"))
                .andExpect(jsonPath("$.contactEmail").value("new@example.test"))
                .andExpect(jsonPath("$.makerCategories[0]").value("wood"));

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopDescription":"Only the description changed"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("New Studio"))
                .andExpect(jsonPath("$.contactEmail").value("new@example.test"))
                .andExpect(jsonPath("$.shopDescription").value("Only the description changed"))
                .andExpect(jsonPath("$.makerCategories[0]").value("wood"));

        // Explicit null for a required profile detail is rejected before the record changes.
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":null,"contactEmail":null,"shopDescription":null,"makerCategories":null}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("New Studio"));

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":" "}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":"Duplicate","contactEmail":"new@example.test",
                                 "shopDescription":"Duplicate email","makerCategories":["wood"]}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/profiles/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = Lab02ApiIT.SELLER_EMAIL, roles = "SELLER")
    void productCrudPutPatchTagSearchAndOwnerLookup() throws Exception {
        SellerProfile owner = new SellerProfile("Clay Studio", "clay@example.test", "Ceramics", List.of("ceramics"));
        owner.setUserAccount(seller);
        owner = profiles.save(owner);

        long id = createProduct(owner.getId());

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Glazed tea mug"));
        mockMvc.perform(get("/api/listings/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id));
        mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id));
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/listings/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"New mug","description":"New description","categoryTags":["ceramics"],
                                 "sellerId":%d,"price":30.00,"stockQuantity":9,"photoUrl":"new.jpg","status":"ARCHIVED"}
                                """.formatted(owner.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("New mug"))
                .andExpect(jsonPath("$.description").value("New description"))
                .andExpect(jsonPath("$.categoryTags[0]").value("ceramics"))
                .andExpect(jsonPath("$.price").value(30.00))
                .andExpect(jsonPath("$.stockQuantity").value(9))
                .andExpect(jsonPath("$.photoUrl").value("new.jpg"))
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        mockMvc.perform(patch("/api/listings/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Patched mug"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Patched mug"))
                .andExpect(jsonPath("$.description").value("New description"))
                .andExpect(jsonPath("$.categoryTags[0]").value("ceramics"))
                .andExpect(jsonPath("$.price").value(30.00))
                .andExpect(jsonPath("$.stockQuantity").value(9))
                .andExpect(jsonPath("$.photoUrl").value("new.jpg"))
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        // Explicit null for required listing details is rejected before the record changes.
        mockMvc.perform(patch("/api/listings/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":null,"description":null,"categoryTags":null,"sellerId":null,
                                 "price":null,"stockQuantity":null,"photoUrl":null,"status":null}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Patched mug"));

        mockMvc.perform(patch("/api/listings/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price":0}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Missing owner","description":"A valid product description","categoryTags":["test"],"sellerId":999999,
                                 "price":1.00,"stockQuantity":1,"status":"DRAFT"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    void lab02MinimalPayloadsWorkWithoutJwt() throws Exception {
        long profileId = createProfile("Minimal Studio", "minimal@example.test", "Minimal profile", "ceramics");

        String productBody = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Minimal mug","description":"Lab 02 fields only",
                                 "categoryTags":["drinkware"],"sellerId":%d}
                                """.formatted(profileId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(productBody);
        long productId = created.get("id").asLong();
        assertEquals(0, BigDecimal.ZERO.compareTo(created.get("price").decimalValue()));
        assertEquals(0, created.get("stockQuantity").asInt());

        mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(productId));
        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(productId));
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(productId));

        mockMvc.perform(put("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Replaced mug","description":"Lab 02 PUT","categoryTags":["ceramics"],"sellerId":%d}
                                """.formatted(profileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Replaced mug"))
                .andExpect(jsonPath("$.categoryTags[0]").value("ceramics"))
                .andExpect(jsonPath("$.status").value("DRAFT"));

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Patched without JWT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Patched without JWT"))
                .andExpect(jsonPath("$.description").value("Lab 02 PUT"))
                .andExpect(jsonPath("$.categoryTags[0]").value("ceramics"));

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopDescription":"Patched without JWT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Minimal Studio"))
                .andExpect(jsonPath("$.shopDescription").value("Patched without JWT"));
    }

    @Test
    void unauthenticatedDemoSellerCanCreateMultipleProfilesAndListings() throws Exception {
        long firstProfileId = createProfile("Demo Studio One", "demo-one@example.test", "First demo profile", "ceramics");
        long secondProfileId = createProfile("Demo Studio Two", "demo-two@example.test", "Second demo profile", "wood");

        assertNotEquals(firstProfileId, secondProfileId);
        assertEquals(2, profiles.count());
        UserAccount demo = users.findByEmailIgnoreCase("lab02-demo@seller.test").orElseThrow();
        assertEquals(2, profiles.findByUserAccount_Id(demo.getId()).size());

        long firstProductId = createProduct(firstProfileId);
        long secondProductId = createProduct(secondProfileId);
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", firstProfileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(firstProductId));
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", secondProfileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(secondProductId));

        mockMvc.perform(patch("/api/profiles/{id}", secondProfileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopDescription\":\"Second profile patched without JWT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Demo Studio Two"))
                .andExpect(jsonPath("$.shopDescription").value("Second profile patched without JWT"));
    }

    @Test
    @WithMockUser(username = Lab02ApiIT.SELLER_EMAIL, roles = "SELLER")
    void authenticatedSellerCannotCreateSecondProfile() throws Exception {
        createProfile("Real Studio", "real-one@example.test", "First real profile", "ceramics");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":"Second Studio","contactEmail":"real-two@example.test",
                                 "shopDescription":"Second real profile","makerCategories":["wood"]}
                                """))
                .andExpect(status().isConflict());
        assertEquals(1, profiles.count());
    }

    @Test
    void duplicateContactEmailStillReturnsConflictWithoutJwt() throws Exception {
        createProfile("Original Studio", "duplicate@example.test", "Original profile", "ceramics");

        // Duplicate detection is case-insensitive and applies to demo-owned profiles too.
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":"Another Studio","contactEmail":"DUPLICATE@example.test",
                                 "shopDescription":"Duplicate email","makerCategories":["wood"]}
                                """))
                .andExpect(status().isConflict());
        assertEquals(1, profiles.count());
    }

    @Test
    @WithMockUser(username = Lab02ApiIT.SELLER_EMAIL, roles = "SELLER")
    void ownershipChecksStillApplyToProfilesAndListings() throws Exception {
        long ownedProfileId = createProfile("Owned Studio", "owned@example.test", "Owned profile", "ceramics");
        UserAccount otherAccount = users.save(new UserAccount("other@example.test", "hash", AccountRole.SELLER));
        SellerProfile otherProfile = new SellerProfile("Other Studio", "other@example.test", "Other profile", List.of("wood"));
        otherProfile.setUserAccount(otherAccount);
        otherProfile = profiles.save(otherProfile);
        Product otherProduct = new Product("Other mug", "Other listing", List.of("wood"), otherProfile,
                BigDecimal.ONE, 1, "other.jpg", ProductStatus.PUBLISHED);
        otherProduct = products.save(otherProduct);

        mockMvc.perform(patch("/api/profiles/{id}", otherProfile.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\":\"Hacked Studio\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/listings/{id}", otherProduct.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hacked mug\"}"))
                .andExpect(status().isForbidden());

        long ownedProductId = createProduct(ownedProfileId);
        mockMvc.perform(patch("/api/profiles/{id}", ownedProfileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopDescription\":\"Still editable by owner\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/listings/{id}", ownedProductId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Still editable by owner\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Still editable by owner"));
    }

    private long createProfile(String shopName, String email, String description, String tag) throws Exception {
        String body = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":"%s","contactEmail":"%s","shopDescription":"%s","makerCategories":["%s"]}
                                """.formatted(shopName, email, description, tag)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return json.get("id").asLong();
    }

    private long createProduct(long sellerId) throws Exception {
        String body = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Glazed tea mug","description":"Handmade blue stoneware mug",
                                 "categoryTags":["drinkware"],"sellerId":%d,"price":24.00,
                                 "stockQuantity":5,"photoUrl":"mug.jpg","status":"PUBLISHED"}
                                """.formatted(sellerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        assertEquals("Glazed tea mug", json.get("name").asText());
        return json.get("id").asLong();
    }
}

