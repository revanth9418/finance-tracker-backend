package com.finance.finance_tracker.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
	@GetMapping("/login")
	public Map<String, String> login() {
		return Map.of("authorizationUrl", "/oauth2/authorization/google");
	}

	@GetMapping("/signup")
	public Map<String, String> signup() {
		return Map.of("authorizationUrl", "/oauth2/authorization/google");
	}

	@GetMapping("/me")
	public ResponseEntity<Map<String, Object>> me(Authentication authentication) {
		if (!(authentication instanceof OAuth2AuthenticationToken token) || !authentication.isAuthenticated()) {
			return ResponseEntity.ok(Map.of("authenticated", false));
		}

		Map<String, Object> attributes = token.getPrincipal().getAttributes();
		return ResponseEntity.ok(Map.of(
				"authenticated", true,
				"name", attributes.getOrDefault("name", token.getPrincipal().getName()),
				"email", attributes.getOrDefault("email", ""),
				"picture", attributes.getOrDefault("picture", ""),
				"authMode", "google-sso"
		));
	}
}
