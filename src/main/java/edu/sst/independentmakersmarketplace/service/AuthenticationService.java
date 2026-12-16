package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.AuthenticationResponse;
import edu.sst.independentmakersmarketplace.dto.LoginRequest;
import edu.sst.independentmakersmarketplace.dto.RegistrationRequest;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.repository.UserAccountRepository;
import edu.sst.independentmakersmarketplace.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthenticationService(UserAccountRepository users,
                                 PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                                 JwtService jwtService) {
        this.users = users; this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager; this.jwtService = jwtService;
    }

    @Transactional
    public AuthenticationResponse register(RegistrationRequest request) {
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account already uses that email");
        UserAccount account = users.save(new UserAccount(email, passwordEncoder.encode(request.password()), request.role()));
        return response(account);
    }

    public AuthenticationResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        UserAccount account = users.findByEmailIgnoreCase(email).orElseThrow();
        return response(account);
    }

    private AuthenticationResponse response(UserAccount account) {
        return new AuthenticationResponse(jwtService.createToken(account), "Bearer", account.getEmail(), account.getRole());
    }
}
