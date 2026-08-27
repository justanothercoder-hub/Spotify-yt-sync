package com.example.Spotify_yt_sync;

import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

@RestController
public class AuthController {

    private final OAuth2AuthorizedClientService authorizedClientService;

    public AuthController(OAuth2AuthorizedClientService authorizedClientService) {
        this.authorizedClientService = authorizedClientService;
    }



    /**
     * Returns JSON showing which providers are connected.
     * Uses DualProviderClientService which keys by registrationId only,
     * so we pass a dummy principalName — it's ignored internally.
     */
    @GetMapping("/auth/status")
    public Map<String, Object> status(Principal principal) {
        Map<String, Object> result = new HashMap<>();

        if (principal == null) {
            result.put("authenticated", false);
            result.put("message", "Not logged in. Please connect Spotify and Google first.");
            return result;
        }

        result.put("authenticated", true);

        if (principal instanceof OAuth2AuthenticationToken authToken) {
            result.put("currentProvider", authToken.getAuthorizedClientRegistrationId());
            result.put("username", authToken.getName());
        }

        // DualProviderClientService ignores principalName, so we can pass any value
        boolean spotifyConnected = isProviderConnected("spotify");
        boolean googleConnected = isProviderConnected("google");

        result.put("spotify", Map.of(
                "connected", spotifyConnected,
                "action", spotifyConnected ? "Ready" : "/oauth2/authorization/spotify"
        ));
        result.put("google", Map.of(
                "connected", googleConnected,
                "action", googleConnected ? "Ready" : "/oauth2/authorization/google"
        ));
        result.put("readyToSync", spotifyConnected && googleConnected);

        return result;
    }

    /**
     * Check if a provider's token is available.
     * The principalName parameter is ignored by DualProviderClientService.
     */
    private boolean isProviderConnected(String registrationId) {
        try {
            OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
                    registrationId, "_ignored_");
            return client != null && client.getAccessToken() != null;
        } catch (Exception e) {
            return false;
        }
    }
}