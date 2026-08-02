package com.example.enterpriseauth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test")
@Tag(name = "Testing Endpoint Controller", description = "Public and protected RBAC endpoints")
public class TestController {

    @GetMapping("/public")
    @Operation(summary = "Public endpoint accessible without authentication")
    public String publicAccess() {
        return "Public Content: Accessible by anyone without a token.";
    }

    @GetMapping("/user")
    @PreAuthorize("hasAuthority('ROLE_USER') or hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Protected endpoint for USER role")
    public String userAccess() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return "User Content: Welcome " + auth.getName() + "! You have verified USER access.";
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(summary = "Restricted endpoint for ADMIN role")
    public String adminAccess() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return "Admin Content: Welcome " + auth.getName() + "! You have restricted ADMIN access.";
    }
}
