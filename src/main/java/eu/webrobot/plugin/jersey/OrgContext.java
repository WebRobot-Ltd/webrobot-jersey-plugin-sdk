package eu.webrobot.plugin.jersey;

import java.util.Set;

/**
 * Identity and organization context resolved from the request's authenticated JWT.
 *
 * <p>Obtain via {@link WebroPluginContext#orgContext(javax.servlet.http.HttpServletRequest)}.
 * Use {@link #organizationId()} for ALL multi-tenancy scoping in plugin DB queries — never
 * trust an org ID supplied via request body or query parameter.
 *
 * <p>For unauthenticated paths {@link #isResolved()} returns {@code false} and the other
 * accessors return {@code null} / empty collections. Use {@link OrgScoped} on a resource or
 * method to fail-fast (401) when org context is required.
 *
 * @since 0.2.0
 */
public interface OrgContext {

    /**
     * Organization ID as a String. Always present when {@link #isResolved()} is true.
     * Plugins should treat this as opaque and use it directly in DB query parameters.
     */
    String organizationId();

    /** Authenticated user ID, or {@code null} when the request is anonymous / system-issued. */
    String userId();

    /**
     * Roles attached to the JWT. Empty set when the JWT carries no roles claim or
     * the request is anonymous. Used for in-plugin authorization decisions.
     */
    Set<String> roles();

    /** JWT subject claim, or {@code null} when not present. */
    String subject();

    /**
     * {@code true} when an authenticated org context was resolved from the request.
     * {@code false} for unauthenticated paths or when the platform JWT filter did not run.
     */
    boolean isResolved();
}
