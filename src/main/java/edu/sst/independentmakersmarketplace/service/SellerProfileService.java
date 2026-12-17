package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class SellerProfileService {
    private static final String EMAIL_PATTERN = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
    private final SellerProfileRepository profiles;
    private final CurrentUserService currentUser;

    public SellerProfileService(SellerProfileRepository profiles, CurrentUserService currentUser) {
        this.profiles = profiles;
        this.currentUser = currentUser;
    }

    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        UserAccount account = currentUser.requireRole(AccountRole.SELLER);
        validateShopName(request.shopName());
        validateContactEmail(request.contactEmail());
        if (profiles.findByEmailIgnoreCase(request.contactEmail()).isPresent()) {
            throw new ConflictException("A seller profile already uses that contact email");
        }
        // The shared Lab 02 demo account may own several profiles. Real authenticated
        // sellers keep the original one-profile-per-account restriction.
        if (!currentUser.isLab02DemoAccount(account) && !profiles.findByUserAccount_Id(account.getId()).isEmpty()) {
            throw new ConflictException("This seller account already has a profile");
        }
        SellerProfile profile = new SellerProfile(request.shopName(), request.contactEmail(),
                request.shopDescription(), request.makerCategories());
        profile.setUserAccount(account);
        return toResponse(profiles.save(profile));
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> findAll() {
        return profiles.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) { return toResponse(requireProfile(id)); }

    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        validateShopName(request.shopName());
        validateContactEmail(request.contactEmail());
        SellerProfile profile = requireProfile(id);
        requireOwner(profile);
        ensureEmailAvailable(request.contactEmail(), id);
        profile.setShopName(request.shopName());
        profile.setContactEmail(request.contactEmail());
        profile.setShopDescription(request.shopDescription());
        profile.setMakerCategories(request.makerCategories());
        return saveProfile(profile);
    }

    /**
     * Only non-null fields are applied. Both an omitted JSON field and an explicit
     * JSON null leave the persisted field unchanged; use PUT to clear a field.
     */
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = requireProfile(id);
        requireOwner(profile);
        if (request.shopName() != null) {
            validateShopName(request.shopName());
            profile.setShopName(request.shopName());
        }
        if (request.contactEmail() != null) {
            validateContactEmail(request.contactEmail());
            ensureEmailAvailable(request.contactEmail(), id);
            profile.setContactEmail(request.contactEmail());
        }
        if (request.shopDescription() != null) profile.setShopDescription(request.shopDescription());
        if (request.makerCategories() != null) {
            validateTags(request.makerCategories(), "makerCategories");
            profile.setMakerCategories(request.makerCategories());
        }
        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        if (!StringUtils.hasText(tag)) throw new InvalidRequestException("tag must not be blank");
        return profiles.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    public SellerProfile requireProfile(Long id) {
        return profiles.findById(id).orElseThrow(() -> new ResourceNotFoundException("Seller profile " + id + " was not found"));
    }

    private void validateShopName(String shopName) {
        if (!StringUtils.hasText(shopName)) throw new InvalidRequestException("shopName must not be blank");
    }

    private void validateContactEmail(String email) {
        if (!StringUtils.hasText(email) || !email.matches(EMAIL_PATTERN)) {
            throw new InvalidRequestException("contactEmail must be a valid email address");
        }
    }

    private void validateTags(List<String> tags, String fieldName) {
        if (tags == null || tags.isEmpty()) throw new InvalidRequestException(fieldName + " must not be empty");
        for (String tag : tags) {
            if (!StringUtils.hasText(tag)) throw new InvalidRequestException(fieldName + " must not contain blank values");
        }
    }

    private void ensureEmailAvailable(String email, Long profileId) {
        profiles.findByEmailIgnoreCase(email).filter(existing -> !existing.getId().equals(profileId))
                .ifPresent(existing -> { throw new ConflictException("A seller profile already uses that contact email"); });
    }

    private SellerProfileResponse saveProfile(SellerProfile profile) {
        try { return toResponse(profiles.save(profile)); }
        catch (DataIntegrityViolationException ex) { throw new ConflictException("A seller profile already uses that contact email"); }
    }

    private void requireOwner(SellerProfile profile) {
        UserAccount account = currentUser.requireRole(AccountRole.SELLER);
        if (profile.getUserAccount() == null || !profile.getUserAccount().getId().equals(account.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("You do not own this seller profile");
        }
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getContactEmail(),
                profile.getShopDescription(), List.copyOf(profile.getMakerCategories()));
    }
}
