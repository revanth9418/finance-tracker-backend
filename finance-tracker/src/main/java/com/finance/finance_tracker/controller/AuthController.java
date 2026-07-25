package com.finance.finance_tracker.controller;

import com.finance.finance_tracker.dto.GoogleLoginRequest;
import com.finance.finance_tracker.dto.LoginRequest;
import com.finance.finance_tracker.model.AppUser;
import com.finance.finance_tracker.repository.AppUserRepository;
import com.finance.finance_tracker.security.AuthTokenCookieService;
import com.finance.finance_tracker.security.GoogleIdTokenService;
import com.finance.finance_tracker.security.JwtService;
import com.finance.finance_tracker.service.AppUserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	private final AppUserRepository appUserRepository;
	private final AppUserService appUserService;
	private final AuthTokenCookieService authTokenCookieService;
	private final GoogleIdTokenService googleIdTokenService;

	public AuthController(
			AuthenticationManager authenticationManager,
			JwtService jwtService,
			AppUserRepository appUserRepository,
			AppUserService appUserService,
			AuthTokenCookieService authTokenCookieService,
			GoogleIdTokenService googleIdTokenService) {
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
		this.appUserRepository = appUserRepository;
		this.appUserService = appUserService;
		this.authTokenCookieService = authTokenCookieService;
		this.googleIdTokenService = googleIdTokenService;
	}

	@GetMapping("/login")
	public Map<String, String> login() {
		return Map.of("authorizationUrl", "http://localhost:8080/oauth2/authorization/google");
	}

	@PostMapping("/login")
	public Map<String, Object> loginWithPassword(
			@Valid @RequestBody LoginRequest request,
			HttpServletResponse servletResponse) {
		try {
			Authentication authentication = authenticationManager.authenticate(
					new UsernamePasswordAuthenticationToken(request.email(), request.password())
			);
			String email = authentication.getName();
			AppUser user = appUserRepository.findByEmailIgnoreCase(email)
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
			String token = jwtService.generateToken(user.getEmail());
			authTokenCookieService.write(servletResponse, token);
			Map<String, Object> response = new LinkedHashMap<>();
			response.put("token", token);
			response.put("email", user.getEmail());
			response.put("name", user.getName());
			response.put("authMode", "password-jwt");
			return response;
		} catch (ResponseStatusException exception) {
			throw exception;
		} catch (Exception exception) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
		}
	}

	@PostMapping("/google")
	public Map<String, Object> loginWithGoogle(
			@Valid @RequestBody GoogleLoginRequest request,
			HttpServletResponse servletResponse) {
		GoogleIdTokenService.GoogleIdentity identity = googleIdTokenService.verify(request.credential());
		AppUser user = appUserService.findOrCreateGoogleUser(identity.email(), identity.name());
		String token = jwtService.generateToken(user.getEmail());
		authTokenCookieService.write(servletResponse, token);
		Map<String, Object> response = new LinkedHashMap<>();
		response.put("token", token);
		response.put("email", user.getEmail());
		response.put("name", user.getName());
		response.put("authMode", "google-sso");
		return response;
	}

	@GetMapping("/signup")
	public Map<String, String> signup() {
		return Map.of("authorizationUrl", "http://localhost:8080/oauth2/authorization/google");
	}

	@GetMapping("/token")
	public Map<String, Object> issueToken(Authentication authentication, HttpServletResponse servletResponse) {
		AppUser user = resolveAuthenticatedUser(authentication);
		String token = jwtService.generateToken(user.getEmail());
		authTokenCookieService.write(servletResponse, token);
		Map<String, Object> response = new LinkedHashMap<>();
		response.put("token", token);
		response.put("email", user.getEmail());
		response.put("name", user.getName());
		response.put("authMode", authentication instanceof OAuth2AuthenticationToken ? "google-sso" : "password-jwt");
		return response;
	}

	@GetMapping("/me")
	public ResponseEntity<Map<String, Object>> me(Authentication authentication) {
		if (authentication == null || !authentication.isAuthenticated()) {
			return ResponseEntity.ok(Map.of("authenticated", false));
		}

		if (authentication instanceof OAuth2AuthenticationToken token) {
			Map<String, Object> attributes = token.getPrincipal().getAttributes();
			String email = String.valueOf(attributes.getOrDefault("email", ""));
			String name = String.valueOf(attributes.getOrDefault("name", token.getPrincipal().getName()));
			AppUser user = appUserService.findOrCreateGoogleUser(email, name);
			return ResponseEntity.ok(Map.of(
					"authenticated", true,
					"name", user.getName(),
					"email", user.getEmail(),
					"picture", attributes.getOrDefault("picture", ""),
					"authMode", "google-sso"
			));
		}

		String email = authentication.getName();
		return appUserRepository.findByEmailIgnoreCase(email)
				.<ResponseEntity<Map<String, Object>>>map(user -> ResponseEntity.ok(Map.of(
						"authenticated", true,
						"name", user.getName(),
						"email", user.getEmail(),
						"picture", "",
						"authMode", "password-jwt"
				)))
				.orElseGet(() -> ResponseEntity.ok(Map.of(
						"authenticated", true,
						"name", email,
						"email", "",
						"picture", "",
						"authMode", "mock-google-sso"
				)));
	}

	private AppUser resolveAuthenticatedUser(Authentication authentication) {
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
		}
		if (authentication instanceof OAuth2AuthenticationToken token) {
			Map<String, Object> attributes = token.getPrincipal().getAttributes();
			String email = String.valueOf(attributes.getOrDefault("email", ""));
			String name = String.valueOf(attributes.getOrDefault("name", token.getPrincipal().getName()));
			return appUserService.findOrCreateGoogleUser(email, name);
		}
		return appUserRepository.findByEmailIgnoreCase(authentication.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
	}
}
