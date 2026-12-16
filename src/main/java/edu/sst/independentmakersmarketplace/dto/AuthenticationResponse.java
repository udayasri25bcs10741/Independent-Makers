package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.entity.AccountRole;

public record AuthenticationResponse(String accessToken, String tokenType, String email, AccountRole role) { }
