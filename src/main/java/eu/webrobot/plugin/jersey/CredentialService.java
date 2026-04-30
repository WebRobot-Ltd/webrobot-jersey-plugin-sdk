package eu.webrobot.plugin.jersey;

import java.util.Optional;

/** Read-only access to cloud credentials stored in the WebRobot platform. */
public interface CredentialService {

    /**
     * Returns the API key for the given provider name (case-insensitive).
     * Provider names match the {@code CloudProvider} enum: {@code groq}, {@code openai},
     * {@code anthropic}, {@code aws}, {@code gcp}, {@code azure}, {@code hetzner}, etc.
     */
    Optional<String> apiKey(String provider);

    /** Returns an additional secret (e.g. API secret, private key) for the given provider. */
    Optional<String> secret(String provider);

    /** Returns true if credentials exist for the given provider. */
    boolean hasCredentials(String provider);
}
