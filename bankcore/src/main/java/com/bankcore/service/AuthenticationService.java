package com.bankcore.service;

import com.bankcore.dto.request.LoginRequest;
import com.bankcore.dto.response.LoginResponse;
import com.bankcore.security.AccessTokenService;
import com.bankcore.security.CustomerPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final AccessTokenService accessTokenService;

    public AuthenticationService(AuthenticationManager authenticationManager, AccessTokenService accessTokenService) {
        this.authenticationManager = authenticationManager;
        this.accessTokenService = accessTokenService;
    }

    public LoginResponse authenticate(LoginRequest loginRequest) {
        Authentication request= UsernamePasswordAuthenticationToken
                .unauthenticated(
                        loginRequest.email(),
                        loginRequest.password()
                );
        Authentication result=authenticationManager.authenticate(request);
        CustomerPrincipal principal =
                (CustomerPrincipal) result.getPrincipal();
        String token = accessTokenService.generateAccessToken(
                String.valueOf(principal.getCustomerId())
        );
        return new LoginResponse(
                token,
                "Bearer",
                900L
        );
    }
}
