package com.bankcore.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CustomerJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final CustomerDetailsService customerDetailsService;
    private final AccountStatusUserDetailsChecker checker;
    public CustomerJwtAuthenticationConverter(CustomerDetailsService customerDetailsService
    , AccountStatusUserDetailsChecker checker) {
        this.customerDetailsService = customerDetailsService;
        this.checker = checker;
    }
    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {

        UserDetails userDetails=customerDetailsService.loadUserById(jwt.getSubject());
        checker.check(userDetails);

        return UsernamePasswordAuthenticationToken.authenticated(userDetails, jwt, userDetails.getAuthorities());
    }
}
