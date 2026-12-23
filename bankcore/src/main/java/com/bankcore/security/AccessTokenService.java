package com.bankcore.security;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AccessTokenService {

    private JwtEncoder jwtEncoder;
    public AccessTokenService(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }
    public String generateAccessToken(String customerId){

        Instant now=Instant.now();
        JwtClaimsSet claims=JwtClaimsSet.builder()
                .issuer("bankcore")
                .subject(customerId)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .build();

        JwsHeader header=JwsHeader.with(MacAlgorithm.HS256).build();

        JwtEncoderParameters params=JwtEncoderParameters.from(header,claims);

        return jwtEncoder.encode(params).getTokenValue();
    }
}
