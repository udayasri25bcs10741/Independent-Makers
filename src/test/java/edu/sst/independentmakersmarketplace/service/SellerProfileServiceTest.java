package edu.sst.independentmakersmarketplace.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import java.util.Optional;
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

    @Test
    void createRejectsDuplicateContactEmail() {
        when(repository.findByEmailIgnoreCase("clay@example.test"))
                .thenReturn(Optional.of(new SellerProfile("Clay Studio", "clay@example.test", "Ceramics", List.of("ceramics"))));

        assertThrows(ConflictException.class, () -> service.create(
                new SellerProfileCreateRequest("Other Shop", "clay@example.test", "", List.of("craft"))));
        verify(repository, never()).save(any());
    }

    @Test
    void patchChangesOnlyFieldsThatWereSupplied() {
        UserAccount account = new UserAccount("clay@example.test", "hash", AccountRole.SELLER);
        ReflectionTestUtils.setField(account, "id", 1L);
        SellerProfile profile = new SellerProfile("Clay Studio", "clay@example.test", "Ceramics", List.of("ceramics"));
        profile.setUserAccount(account);
        when(currentUser.requireRole(AccountRole.SELLER)).thenReturn(account);
        when(repository.findById(1L)).thenReturn(Optional.of(profile));
        when(repository.save(profile)).thenReturn(profile);

        var response = service.patch(1L, new SellerProfilePatchRequest("Clay Works", null, null, null));

        assertEquals("Clay Works", response.shopName());
        assertEquals("clay@example.test", response.contactEmail());
        assertEquals("Ceramics", response.shopDescription());
        assertEquals(List.of("ceramics"), response.makerCategories());
    }
}
