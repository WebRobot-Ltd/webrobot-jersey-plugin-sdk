package eu.webrobot.plugin.jersey;

import javax.sql.DataSource;

/**
 * Platform services injected into a plugin at bootstrap time.
 * All methods return facades — no internal WebRobot classes are exposed.
 */
public interface WebroPluginContext {

    /** Object/blob storage (MinIO/S3). Paths are relative to the plugin's namespace. */
    StorageService storage();

    /** LLM inference via the platform's configured providers (Groq, OpenAI, Anthropic, etc.). */
    LlmService llm();

    /** Read cloud credentials stored in the platform. */
    CredentialService credentials();

    /**
     * Shared JDBC DataSource. Use this to run Flyway migrations declared in your
     * {@code manifest.json} or to access your own plugin tables.
     * Prefer scoping your tables with a plugin-specific prefix.
     */
    DataSource dataSource();

    /** Read a platform configuration value (environment variable or DB-stored config). */
    String config(String key, String defaultValue);

    /** Returns the active build type: {@code dev}, {@code staging}, or {@code prod}. */
    String buildType();
}
