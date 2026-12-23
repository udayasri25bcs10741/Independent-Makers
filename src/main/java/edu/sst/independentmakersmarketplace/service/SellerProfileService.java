package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
        validateDescription(request.shopDescription());
        validateTags(request.makerCategories(), "makerCategories");
        if (profiles.findByEmailIgnoreCase(request.contactEmail()).isPresent()) {
            throw new DuplicateSellerProfileEmailException("A seller profile already uses that contact email");
        }
        // The shared Lab 02 demo account may own several profiles. Real authenticated
        // sellers keep the original one-profile-per-account restriction.
        if (!currentUser.isLab02DemoAccount(account) && !profiles.findByUserAccount_Id(account.getId()).isEmpty()) {
            throw new ConflictException("This seller account already has a profile");
        }
        SellerProfile profile = new SellerProfile(request.shopName().trim(), request.contactEmail().trim(),
                request.shopDescription().trim(), request.makerCategories().stream().map(String::trim).toList());
        profile.setUserAccount(account);
        return toResponse(profiles.save(profile));
    }

    @Transactional(readOnly = true)
    public SellerProfilePageResponse findAll(int page, int size) {
        return page(profiles.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))));
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) { return toResponse(requireProfile(id)); }

    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        validateShopName(request.shopName());
        validateContactEmail(request.contactEmail());
        validateDescription(request.shopDescription());
        validateTags(request.makerCategories(), "makerCategories");
        SellerProfile profile = requireProfile(id);
        requireOwner(profile);
        ensureEmailAvailable(request.contactEmail(), id);
        profile.setShopName(request.shopName().trim());
        profile.setContactEmail(request.contactEmail().trim());
        profile.setShopDescription(request.shopDescription().trim());
        profile.setMakerCategories(request.makerCategories().stream().map(String::trim).toList());
        return saveProfile(profile);
    }

    /**
     * Only non-null fields are applied. Both an omitted JSON field and an explicit
     * JSON null leave the persisted field unchanged; use PUT to clear a field.
     */
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = requireProfile(id);
        requireOwner(profile);
        if (request.shopNameSupplied() && request.shopName() == null) throw new InvalidRequestException("shopName must not be null");
        if (request.contactEmailSupplied() && request.contactEmail() == null) throw new InvalidRequestException("contactEmail must not be null");
        if (request.shopDescriptionSupplied() && request.shopDescription() == null) throw new InvalidRequestException("shopDescription must not be null");
        if (request.makerCategoriesSupplied() && request.makerCategories() == null) throw new InvalidRequestException("makerCategories must not be null");
        if (request.shopName() != null) {
            validateShopName(request.shopName());
            profile.setShopName(request.shopName().trim());
        }
        if (request.contactEmail() != null) {
            validateContactEmail(request.contactEmail());
            ensureEmailAvailable(request.contactEmail(), id);
            profile.setContactEmail(request.contactEmail().trim());
        }
        if (request.shopDescription() != null) {
            validateDescription(request.shopDescription());
            profile.setShopDescription(request.shopDescription().trim());
        }
        if (request.makerCategories() != null) {
            validateTags(request.makerCategories(), "makerCategories");
            profile.setMakerCategories(request.makerCategories().stream().map(String::trim).toList());
        }
        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
        if (!StringUtils.hasText(tag)) throw new InvalidRequestException("tag must not be blank");
        return page(profiles.findDistinctByTag(tag.trim(), PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))));
    }

    public SellerProfile requireProfile(Long id) {
        return profiles.findById(id).orElseThrow(() -> new SellerProfileNotFoundException("Seller profile " + id + " was not found"));
    }

    private void validateShopName(String shopName) {
        if (!StringUtils.hasText(shopName) || shopName.trim().length() < 2 || shopName.trim().length() > 100)
            throw new InvalidRequestException("shopName must be 2 to 100 characters after trimming");
    }

    private void validateContactEmail(String email) {
        if (!StringUtils.hasText(email) || email.trim().length() > 254 || !email.trim().matches(EMAIL_PATTERN)) {
            throw new InvalidRequestException("contactEmail must be a valid email address");
        }
    }

    private void validateDescription(String description) {
        if (!StringUtils.hasText(description) || description.trim().length() < 5 || description.trim().length() > 1000)
            throw new InvalidRequestException("shopDescription must be 5 to 1000 characters after trimming");
    }

    private void validateTags(List<String> tags, String fieldName) {
        if (tags == null) throw new InvalidRequestException(fieldName + " is required");
        if (tags.size() > 10) throw new InvalidRequestException(fieldName + " must have at most 10 tags");
        for (String tag : tags) {
            if (!StringUtils.hasText(tag) || tag.trim().length() > 40) throw new InvalidRequestException(fieldName + " tags must have 1 to 40 characters after trimming");
        }
    }

    private void ensureEmailAvailable(String email, Long profileId) {
        profiles.findByEmailIgnoreCase(email).filter(existing -> !existing.getId().equals(profileId))
                .ifPresent(existing -> { throw new DuplicateSellerProfileEmailException("A seller profile already uses that contact email"); });
    }

    private SellerProfileResponse saveProfile(SellerProfile profile) {
        try { return toResponse(profiles.save(profile)); }
        catch (DataIntegrityViolationException ex) { throw new DuplicateSellerProfileEmailException("A seller profile already uses that contact email"); }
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

    private SellerProfilePageResponse page(Page<SellerProfile> result) {
        return new SellerProfilePageResponse(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.getTotalElements() == 0 || result.isFirst(), result.getTotalElements() == 0 || result.isLast());
    }
}

