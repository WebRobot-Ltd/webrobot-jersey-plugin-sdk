package eu.webrobot.plugin.jersey;

import javax.servlet.http.HttpServletRequest;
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
     *
     * <p>For typical query/execute/transaction usage, prefer {@link #db()} which wraps this
     * DataSource with parameter-bound helpers.
     */
    DataSource dataSource();

    /** Read a platform configuration value (environment variable or DB-stored config). */
    String config(String key, String defaultValue);

    /** Returns the active build type: {@code dev}, {@code staging}, or {@code prod}. */
    String buildType();

    // ── v0.2.0 additions ─────────────────────────────────────────────────────

    /**
     * High-level database access (query / execute / transaction) backed by the platform DataSource.
     * Default implementation throws {@link UnsupportedOperationException} so that platform
     * binaries built against v0.1.0 still satisfy the interface; the platform overrides this
     * with the real implementation when shipping the v0.2-aware loader.
     *
     * @since 0.2.0
     */
    default DbService db() {
        throw new UnsupportedOperationException(
            "DbService not provided by this platform build. Upgrade the WebRobot platform to v0.2-compatible.");
    }

    /**
     * Resolve the organization / identity context attached to the current request.
     * Reads JWT-derived attributes set by the platform's auth filter.
     * Use {@link OrgContext#organizationId()} for all multi-tenancy scoping; never trust
     * org IDs from request body or query parameters.
     *
     * @param request the servlet request (typically obtained via {@code @Context HttpServletRequest})
     * @return resolved context — check {@link OrgContext#isResolved()} for unauthenticated paths
     * @since 0.2.0
     */
    default OrgContext orgContext(HttpServletRequest request) {
        throw new UnsupportedOperationException(
            "OrgContext not provided by this platform build. Upgrade the WebRobot platform to v0.2-compatible.");
    }
}
