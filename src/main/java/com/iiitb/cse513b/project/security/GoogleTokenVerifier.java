package com.iiitb.cse513b.project.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.iiitb.cse513b.project.common.exception.InvalidGoogleTokenException;

@Component
public class GoogleTokenVerifier {

    private final String clientId;
    private final NimbusJwtDecoder decoder;

    public GoogleTokenVerifier(@Value("${app.google.client-id:}") String clientId) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.decoder = NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();

        OAuth2TokenValidator<Jwt> googleClaims = jwt -> {
            if (!StringUtils.hasText(this.clientId)) {
                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Google sign-in is not configured on the server.", null)
                );
            }

            String issuer = jwt.getIssuer() == null ? "" : jwt.getIssuer().toString();
            if (!issuer.equals("https://accounts.google.com") && !issuer.equals("accounts.google.com")) {
                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Unexpected Google token issuer.", null)
                );
            }

            if (!jwt.getAudience().contains(this.clientId)) {
                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Google token audience does not match this application.", null)
                );
            }

            if (!Boolean.TRUE.equals(jwt.getClaim("email_verified"))) {
                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Google account email is not verified.", null)
                );
            }

            return OAuth2TokenValidatorResult.success();
        };

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefault(),
            googleClaims
        ));
    }

    public GoogleUser verify(String idToken) {
        if (!StringUtils.hasText(clientId)) {
            throw new InvalidGoogleTokenException("Google sign-in is not configured on the server.");
        }
        if (!StringUtils.hasText(idToken)) {
            throw new InvalidGoogleTokenException("Google credential is missing.");
        }

        try {
            Jwt jwt = decoder.decode(idToken);
            String email = jwt.getClaimAsString("email");
            if (!StringUtils.hasText(email)) {
                throw new InvalidGoogleTokenException("Google token does not contain an email.");
            }
            String name = jwt.getClaimAsString("name");
            return new GoogleUser(email.trim().toLowerCase(), StringUtils.hasText(name) ? name : email);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new InvalidGoogleTokenException("Invalid Google token.");
        }
    }

    public record GoogleUser(String email, String name) {
    }
}
