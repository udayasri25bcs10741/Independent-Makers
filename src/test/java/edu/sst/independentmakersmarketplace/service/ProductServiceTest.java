package edu.sst.independentmakersmarketplace.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.ProductStatus;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock private ProductRepository products;
    @Mock private SellerProfileService profiles;
    @Mock private CurrentUserService currentUser;
    @InjectMocks private ProductService service;

    private UserAccount account;
    private SellerProfile owner;
    private Product product;

    @BeforeEach
    void setUp() {
        account = new UserAccount("clay@example.test", "hash", AccountRole.SELLER);
        ReflectionTestUtils.setField(account, "id", 1L);
        owner = new SellerProfile("Clay Studio", "clay@example.test", "Ceramics", List.of("ceramics"));
        owner.setUserAccount(account);
        ReflectionTestUtils.setField(owner, "id", 10L);
        product = new Product("Glazed tea mug", "Blue mug", List.of("drinkware"), owner,
                new BigDecimal("24.00"), 5, "mug.jpg", ProductStatus.PUBLISHED);
        ReflectionTestUtils.setField(product, "id", 20L);
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndValidatesThem() {
        stubOwnedProduct();

        var response = service.patch(20L, new ProductPatchRequest("Glazed mug v2", null, null, null,
                new BigDecimal("25.50"), null, null, null));

        assertEquals(20L, response.id());
        assertEquals("Glazed mug v2", response.name());
        assertEquals("Blue mug", response.description());
        assertEquals(List.of("drinkware"), response.categoryTags());
        assertEquals(new BigDecimal("25.50"), response.price());
        assertEquals(5, response.stockQuantity());
        assertEquals("mug.jpg", response.photoUrl());
        assertEquals("PUBLISHED", response.status());
    }

    @Test
    void patchWithExplicitNullValuesPreservesExistingFields() {
        stubOwnedProduct();

        // A JSON body with every field set to null deserializes to this record,
        // which is treated exactly like a body that omits the fields.
        var response = service.patch(20L, new ProductPatchRequest(null, null, null, null, null, null, null, null));

        assertEquals("Glazed tea mug", response.name());
        assertEquals("Blue mug", response.description());
        assertEquals(List.of("drinkware"), response.categoryTags());
        assertEquals(new BigDecimal("24.00"), response.price());
        assertEquals(5, response.stockQuantity());
        assertEquals("mug.jpg", response.photoUrl());
        assertEquals("PUBLISHED", response.status());
    }

    @Test
    void patchRejectsInvalidSuppliedValuesWithoutTouchingProduct() {
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);
        when(products.findById(20L)).thenReturn(Optional.of(product));

        assertThrows(InvalidRequestException.class,
                () -> service.patch(20L, new ProductPatchRequest(" ", null, null, null, null, null, null, null)));
        assertThrows(InvalidRequestException.class,
                () -> service.patch(20L, new ProductPatchRequest(null, null, null, null, BigDecimal.ZERO, null, null, null)));
        assertThrows(InvalidRequestException.class,
                () -> service.patch(20L, new ProductPatchRequest(null, null, null, null, null, -1, null, null)));
        assertThrows(InvalidRequestException.class,
                () -> service.patch(20L, new ProductPatchRequest(null, null, List.of("drinkware", " "), null, null, null, null, null)));
    }

    @Test
    void replaceUpdatesEveryEditableFieldAndPreservesId() {
        stubOwnedProduct();

        var response = service.replace(20L, new ProductReplaceRequest("New mug", "New description",
                List.of("ceramics"), 10L, new BigDecimal("30.00"), 9, "new.jpg", "ARCHIVED"));

        assertEquals(20L, response.id());
        assertEquals("New mug", response.name());
        assertEquals("New description", response.description());
        assertEquals(List.of("ceramics"), response.categoryTags());
        assertEquals(new BigDecimal("30.00"), response.price());
        assertEquals(9, response.stockQuantity());
        assertEquals("new.jpg", response.photoUrl());
        assertEquals("ARCHIVED", response.status());
    }

    @Test
    void createProductValidatesFieldsAndOwner() {
        when(profiles.requireProfile(10L)).thenReturn(owner);
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);

        assertThrows(InvalidRequestException.class, () -> service.create(new ProductCreateRequest("", "d",
                List.of("tag"), 10L, new BigDecimal("1.00"), 1, null, "DRAFT")));
        assertThrows(InvalidRequestException.class, () -> service.create(new ProductCreateRequest("n", "d",
                List.of("tag"), 10L, BigDecimal.ZERO, 1, null, "DRAFT")));
    }

    private void stubOwnedProduct() {
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);
        when(products.findById(20L)).thenReturn(Optional.of(product));
        when(products.save(product)).thenReturn(product);
    }
}
