package com.jobquench.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;

/**
 * Verifies a Google Sign-In ID token by asking Google's tokeninfo endpoint (which checks the signature and expiry),
 * then checks the audience (our client id), issuer and verified e-mail ourselves. No extra library is needed.
 */
@Component
@Slf4j
public class GoogleTokenVerifier {
    public record GoogleIdentity(String email, String name) { }

    private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.auth.google-client-id:}")
    private String clientId;

    public boolean isEnabled() { return clientId != null && !clientId.isBlank(); }
    public String clientId() { return clientId == null ? "" : clientId.trim(); }

    public GoogleIdentity verify(String idToken) {
        if (!isEnabled()) throw new BadRequestException("Google sign-in is not configured on this server");
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token="
                    + URLEncoder.encode(idToken, StandardCharsets.UTF_8))).timeout(Duration.ofSeconds(8)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new UnauthorizedException("Google rejected the sign-in token");
            JsonNode n = mapper.readTree(res.body());
            if (!clientId().equals(n.path("aud").asText())) throw new UnauthorizedException("Token was issued for a different application");
            if (!ISSUERS.contains(n.path("iss").asText())) throw new UnauthorizedException("Unexpected token issuer");
            if (!"true".equalsIgnoreCase(n.path("email_verified").asText())) throw new UnauthorizedException("Your Google e-mail is not verified");
            String email = n.path("email").asText("").trim().toLowerCase();
            if (email.isEmpty()) throw new UnauthorizedException("Google did not return an e-mail address");
            return new GoogleIdentity(email, n.path("name").asText(""));
        } catch (UnauthorizedException | BadRequestException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Google token verification failed: {}", e.toString());
            throw new UnauthorizedException("Could not verify the Google sign-in. Check the server's internet access.");
        }
    }
}
