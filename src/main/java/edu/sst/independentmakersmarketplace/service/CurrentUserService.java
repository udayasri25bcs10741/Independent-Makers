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
        UserAccount user = requireUser();
        if (user.getRole() != role) throw new org.springframework.security.access.AccessDeniedException("This action is not allowed for the account role");
        return user;
    }

    public SellerProfile requireSellerProfile(UserAccount user) {
        return profiles.findByUserAccount_Id(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile was not found"));
    }
}
