package edu.sst.independentmakersmarketplace.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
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
class SellerProfileServiceTest {

    @Mock private SellerProfileRepository repository;
    @Mock private CurrentUserService currentUser;
    @InjectMocks private SellerProfileService service;

    private UserAccount account;
    private SellerProfile profile;

    @BeforeEach
    void setUp() {
        account = new UserAccount("clay@example.test", "hash", AccountRole.SELLER);
        ReflectionTestUtils.setField(account, "id", 1L);
        profile = new SellerProfile("Clay Studio", "clay@example.test", "Ceramics", List.of("ceramics"));
        profile.setUserAccount(account);
        ReflectionTestUtils.setField(profile, "id", 10L);
    }

    @Test
    void createRejectsDuplicateContactEmail() {
        when(repository.findByEmailIgnoreCase("clay@example.test"))
                .thenReturn(Optional.of(new SellerProfile("Clay Studio", "clay@example.test", "Ceramics", List.of("ceramics"))));
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);

        assertThrows(ConflictException.class, () -> service.create(
                new SellerProfileCreateRequest("Other Shop", "clay@example.test", "A valid shop description", List.of("craft"))));
        verify(repository, never()).save(any());
    }

    @Test
    void patchChangesOnlyFieldsThatWereSupplied() {
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);
        when(repository.findById(10L)).thenReturn(Optional.of(profile));
        when(repository.save(profile)).thenReturn(profile);

        var response = service.patch(10L, new SellerProfilePatchRequest("Clay Works", null, null, null));

        assertEquals(10L, response.id());
        assertEquals("Clay Works", response.shopName());
        assertEquals("clay@example.test", response.contactEmail());
        assertEquals("Ceramics", response.shopDescription());
        assertEquals(List.of("ceramics"), response.makerCategories());
    }

    @Test
    void patchWithExplicitNullValuesPreservesExistingFields() {
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);
        when(repository.findById(10L)).thenReturn(Optional.of(profile));
        when(repository.save(profile)).thenReturn(profile);

        // A JSON body with every field set to null deserializes to this record,
        // which is treated exactly like a body that omits the fields.
        var response = service.patch(10L, new SellerProfilePatchRequest(null, null, null, null));

        assertEquals("Clay Studio", response.shopName());
        assertEquals("clay@example.test", response.contactEmail());
        assertEquals("Ceramics", response.shopDescription());
        assertEquals(List.of("ceramics"), response.makerCategories());
    }

    @Test
    void patchValidatesOnlySuppliedValues() {
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);
        when(repository.findById(10L)).thenReturn(Optional.of(profile));

        assertThrows(InvalidRequestException.class,
                () -> service.patch(10L, new SellerProfilePatchRequest(" ", null, null, null)));
        assertThrows(InvalidRequestException.class,
                () -> service.patch(10L, new SellerProfilePatchRequest(null, "not-an-email", null, null)));
        assertThrows(InvalidRequestException.class,
                () -> service.patch(10L, new SellerProfilePatchRequest(null, null, null, List.of("ok", " "))));
    }

    @Test
    void replaceUpdatesEveryEditableFieldAndPreservesId() {
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);
        when(repository.findById(10L)).thenReturn(Optional.of(profile));
        when(repository.findByEmailIgnoreCase("new@example.test")).thenReturn(Optional.empty());
        when(repository.save(profile)).thenReturn(profile);

        var response = service.replace(10L,
                new SellerProfileReplaceRequest("New Studio", "new@example.test", "New description", List.of("wood")));

        assertEquals(10L, response.id());
        assertEquals("New Studio", response.shopName());
        assertEquals("new@example.test", response.contactEmail());
        assertEquals("New description", response.shopDescription());
        assertEquals(List.of("wood"), response.makerCategories());
    }
}

