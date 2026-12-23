package com.bankcore.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test")
public class TestSecurityController {

    @GetMapping("/auth")
    public ResponseEntity<String> test(Authentication authentication) {

        System.out.println("Authentication class: "
                + authentication.getClass().getSimpleName());

        System.out.println("Principal class: "
                + authentication.getPrincipal().getClass().getSimpleName());

        System.out.println("Authorities: "
                + authentication.getAuthorities());

        return ResponseEntity.ok(
                "Authenticated customer: " + authentication.getName()
        );
    }
}