package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SellerProfileService {
    private final SellerProfileRepository profiles;
    private final CurrentUserService currentUser;

    public SellerProfileService(SellerProfileRepository profiles, CurrentUserService currentUser) {
        this.profiles = profiles;
        this.currentUser = currentUser;
    }

    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        UserAccount account = currentUser.requireRole(AccountRole.SELLER);
        if (profiles.findByEmailIgnoreCase(request.contactEmail()).isPresent()) {
            throw new ConflictException("A seller profile already uses that contact email");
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
        SellerProfile profile = requireProfile(id);
        requireOwner(profile);
        ensureEmailAvailable(request.contactEmail(), id);
        profile.setShopName(request.shopName());
        profile.setContactEmail(request.contactEmail());
        profile.setShopDescription(request.shopDescription());
        profile.setMakerCategories(request.makerCategories());
        return saveProfile(profile);
    }

    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = requireProfile(id);
        requireOwner(profile);
        if (request.shopName() != null) profile.setShopName(request.shopName());
        if (request.contactEmail() != null) {
            ensureEmailAvailable(request.contactEmail(), id);
            profile.setContactEmail(request.contactEmail());
        }
        if (request.shopDescription() != null) profile.setShopDescription(request.shopDescription());
        if (request.makerCategories() != null) profile.setMakerCategories(request.makerCategories());
        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(tag).stream().map(this::toResponse).toList();
    }

    public SellerProfile requireProfile(Long id) {
        return profiles.findById(id).orElseThrow(() -> new ResourceNotFoundException("Seller profile " + id + " was not found"));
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
