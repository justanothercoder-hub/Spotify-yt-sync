package com.example.Spotify_yt_sync.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Custom OAuth2AuthorizedClientService that stores tokens keyed by
 * registrationId ONLY (ignoring principalName).
 *
 * This solves the dual-OAuth problem: when a user logs in with Google
 * (principalName="googleId") and then Spotify (principalName="spotifyId"),
 * a standard InMemoryOAuth2AuthorizedClientService would store Google's
 * token under "googleId" but later try to look it up under "spotifyId"
 * (the new principal), causing a null lookup.
 *
 * By keying only on registrationId, both tokens remain accessible
 * regardless of which provider was logged in last.
 *
 * NOTE: This is suitable for single-user local development.
 * For production multi-user support, use a session-backed or
 * database-backed implementation.
 */
public class DualProviderClientService implements OAuth2AuthorizedClientService {

    private static final Logger log = LoggerFactory.getLogger(DualProviderClientService.class);

    private final Map<String, OAuth2AuthorizedClient> clients = new ConcurrentHashMap<>();

    public DualProviderClientService() {
        log.warn("DualProviderClientService is active — single-user in-memory token store. NOT suitable for production.");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(
            String clientRegistrationId, String principalName) {
        return (T) clients.get(clientRegistrationId);
    }

    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient authorizedClient,
                                     Authentication principal) {
        String registrationId = authorizedClient.getClientRegistration().getRegistrationId();
        clients.put(registrationId, authorizedClient);
    }

    @Override
    public void removeAuthorizedClient(String clientRegistrationId, String principalName) {
        clients.remove(clientRegistrationId);
    }
}
