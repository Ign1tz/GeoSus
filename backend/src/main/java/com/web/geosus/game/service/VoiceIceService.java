package com.web.geosus.game.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VoiceIceService {

    private static final Duration CREDENTIAL_LIFETIME = Duration.ofHours(1);

    private final List<String> urls;
    private final String username;
    private final String password;
    private final String sharedSecret;

    public VoiceIceService(@Value("${TURN_URLS:}") String configuredUrls,
                           @Value("${TURN_HOST:}") String host,
                           @Value("${TURN_USERNAME:}") String username,
                           @Value("${TURN_PASSWORD:}") String password,
                           @Value("${TURN_SHARED_SECRET:}") String sharedSecret) {
        this.urls = configuredUrls.isBlank() && !host.isBlank()
                ? List.of("turn:" + host.strip() + ":3478?transport=udp", "turn:" + host.strip() + ":3478?transport=tcp")
                : Arrays.stream(configuredUrls.split(",")).map(String::strip).filter(url -> !url.isEmpty()).toList();
        this.username = username;
        this.password = password;
        this.sharedSecret = sharedSecret;

        boolean hasCredentials = !sharedSecret.isBlank() || (!username.isBlank() && !password.isBlank());
        if (urls.isEmpty() && (!configuredUrls.isBlank() || !username.isBlank()
                || !password.isBlank() || !sharedSecret.isBlank())) {
            throw new IllegalArgumentException("Set TURN_HOST or TURN_URLS when configuring TURN.");
        }
        if (!urls.isEmpty() && (!hasCredentials || urls.stream().anyMatch(VoiceIceService::invalidTurnUrl))) {
            throw new IllegalArgumentException("TURN requires turn: or turns: URLs and either a shared secret or a username and password.");
        }
    }

    private static boolean invalidTurnUrl(String url) {
        return !url.startsWith("turn:") && !url.startsWith("turns:");
    }

    public Map<String, ?> configuration(UUID playerId) {
        if (urls.isEmpty()) {
            return Map.of("iceServers", List.of(Map.of("urls", "stun:stun.l.google.com:19302")));
        }

        String turnUser = username;
        String turnPassword = password;
        if (!sharedSecret.isBlank()) {
            long expiresAt = Instant.now().plus(CREDENTIAL_LIFETIME).getEpochSecond();
            turnUser = expiresAt + ":" + playerId;
            turnPassword = sign(turnUser);
        }
        return Map.of(
                "iceTransportPolicy", "relay",
                "iceServers", List.of(Map.of("urls", urls, "username", turnUser, "credential", turnPassword)));
    }

    private String sign(String turnUser) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(sharedSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            return Base64.getEncoder().encodeToString(mac.doFinal(turnUser.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Could not issue TURN credentials.", error);
        }
    }
}
