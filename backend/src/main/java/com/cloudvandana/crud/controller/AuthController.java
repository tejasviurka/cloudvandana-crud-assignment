package com.cloudvandana.crud.controller;

import com.cloudvandana.crud.config.SalesforceProperties;
import com.cloudvandana.crud.service.SalesforceSession;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String SESSION_ATTR = "SF_SESSION";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SalesforceProperties props;
    private final RestTemplate restTemplate;
    private final String frontendUrl;

    public AuthController(SalesforceProperties props, RestTemplate restTemplate,
                          @org.springframework.beans.factory.annotation.Value("${app.frontend-url}") String frontendUrl) {
        this.props = props;
        this.restTemplate = restTemplate;
        this.frontendUrl = frontendUrl;
    }

    // Step 1: kick off the OAuth 2.0 Authorization Code flow
    @GetMapping("/login")
    public void login(HttpSession httpSession, HttpServletResponse response) throws IOException {
        String state = generateState();
        httpSession.setAttribute("OAUTH_STATE", state);

        // Salesforce External Client Apps require PKCE on the Authorization Code flow —
        // without a code_challenge, /authorize rejects the request with
        // "missing required code challenge". We generate a fresh verifier/challenge pair
        // per login attempt and keep the verifier server-side until the callback.
        String codeVerifier = generateCodeVerifier();
        httpSession.setAttribute("PKCE_VERIFIER", codeVerifier);
        String codeChallenge = generateCodeChallenge(codeVerifier);

        String authUrl = UriComponentsBuilder.fromHttpUrl(props.getLoginUrl() + "/services/oauth2/authorize")
                .queryParam("response_type", "code")
                .queryParam("client_id", props.getClientId())
                .queryParam("redirect_uri", props.getRedirectUri())
                .queryParam("scope", "api refresh_token")
                .queryParam("state", state)
                .queryParam("code_challenge", codeChallenge)
                .queryParam("code_challenge_method", "S256")
                .build()
                .toUriString();

        response.sendRedirect(authUrl);
    }

    // Step 2: Salesforce redirects back here with ?code=...&state=...
    @GetMapping("/callback")
    public void callback(@RequestParam(required = false) String code,
                         @RequestParam(required = false) String state,
                         @RequestParam(required = false) String error,
                         @RequestParam(required = false, name = "error_description") String errorDescription,
                         HttpSession httpSession,
                         HttpServletResponse response) throws IOException {

        if (error != null) {
            response.sendRedirect(frontendUrl + "/?auth_error=" + encode(errorDescription != null ? errorDescription : error));
            return;
        }

        String expectedState = (String) httpSession.getAttribute("OAUTH_STATE");
        if (state == null || !state.equals(expectedState)) {
            response.sendRedirect(frontendUrl + "/?auth_error=invalid_state");
            return;
        }

        String codeVerifier = (String) httpSession.getAttribute("PKCE_VERIFIER");
        if (codeVerifier == null) {
            response.sendRedirect(frontendUrl + "/?auth_error=" + encode("missing_pkce_verifier"));
            return;
        }

        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "authorization_code");
            form.add("code", code);
            form.add("client_id", props.getClientId());
            form.add("client_secret", props.getClientSecret());
            form.add("redirect_uri", props.getRedirectUri());
            form.add("code_verifier", codeVerifier); // required to complete the PKCE handshake started in /login

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<>(form, headers);

            ResponseEntity<JsonNode> tokenResponse = restTemplate.exchange(
                    props.getLoginUrl() + "/services/oauth2/token",
                    HttpMethod.POST,
                    requestEntity,
                    JsonNode.class
            );

            JsonNode body = tokenResponse.getBody();
            SalesforceSession sfSession = new SalesforceSession();
            sfSession.setAccessToken(body.get("access_token").asText());
            sfSession.setInstanceUrl(body.get("instance_url").asText());
            if (body.has("refresh_token")) sfSession.setRefreshToken(body.get("refresh_token").asText());
            if (body.has("id")) sfSession.setIdentityUrl(body.get("id").asText());

            httpSession.setAttribute(SESSION_ATTR, sfSession);

            response.sendRedirect(frontendUrl + "/?auth=success");
        } catch (Exception ex) {
            response.sendRedirect(frontendUrl + "/?auth_error=" + encode("token_exchange_failed"));
        }
    }

    // Lets the frontend check whether the user already has a valid session
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status(HttpSession httpSession) {
        SalesforceSession sfSession = (SalesforceSession) httpSession.getAttribute(SESSION_ATTR);
        Map<String, Object> result = new HashMap<>();
        if (sfSession != null && sfSession.isAuthenticated()) {
            result.put("loggedIn", true);
            result.put("instanceUrl", sfSession.getInstanceUrl());
        } else {
            result.put("loggedIn", false);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpSession httpSession) {
        httpSession.invalidate();
        return ResponseEntity.ok(Map.of("success", true));
    }

    private String generateState() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    // PKCE code_verifier: a high-entropy random string, base64url-encoded, no padding.
    private String generateCodeVerifier() {
        byte[] bytes = new byte[64];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // PKCE code_challenge = base64url(SHA-256(code_verifier)), per RFC 7636 (S256 method).
    private String generateCodeChallenge(String codeVerifier) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed available on every standard JVM; this is unreachable.
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
