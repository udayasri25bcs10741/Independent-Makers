package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.repository.UserAccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {
    private static final String LAB02_DEMO_EMAIL = "lab02-demo@seller.test";
    private final UserAccountRepository users;
    private final SellerProfileRepository profiles;

    public CurrentUserService(UserAccountRepository users, SellerProfileRepository profiles) {
        this.users = users; this.profiles = profiles;
    }

    public UserAccount requireUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new ResourceNotFoundException("Authenticated account was not found");
        }
        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated account was not found"));
    }

    public UserAccount requireRole(AccountRole role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean anonymous = authentication == null || !authentication.isAuthenticated()
                || authentication.getPrincipal() == null
                || "anonymousUser".equals(authentication.getPrincipal());
        // Lab 02 predates authentication. Unauthenticated profile/listing writes use a
        // shared demo seller; JWT-authenticated sellers keep their normal identity and owner checks.
        if (anonymous && role == AccountRole.SELLER) return lab02DemoSeller();
        UserAccount user = requireUser();
        if (user.getRole() != role) throw new org.springframework.security.access.AccessDeniedException("This action is not allowed for the account role");
        return user;
    }

    private UserAccount lab02DemoSeller() {
        return users.findByEmailIgnoreCase(LAB02_DEMO_EMAIL)
                .orElseGet(() -> users.save(new UserAccount(LAB02_DEMO_EMAIL, "lab02-demo", AccountRole.SELLER)));
    }

    public SellerProfile requireSellerProfile(UserAccount user) {
        return profiles.findByUserAccount_Id(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile was not found"));
    }
}
