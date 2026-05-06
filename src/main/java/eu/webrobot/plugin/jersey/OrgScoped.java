package eu.webrobot.plugin.jersey;

import javax.ws.rs.NameBinding;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a JAX-RS resource class or method as requiring an authenticated organization context.
 *
 * <p>The platform-registered {@code OrgScopedFilter} runs before every annotated endpoint and
 * fails the request with HTTP 401 when no org context can be resolved from the JWT. When
 * applied to a class, every method on that class inherits the requirement.
 *
 * <p>Example:
 * <pre>{@code
 * @Path("/webrobot/api/sentiment")
 * @OrgScoped
 * public class SentimentPlugin extends WebroPlugin {
 *
 *     @GET @Path("/timeseries")
 *     public Response timeseries(@Context HttpServletRequest req) {
 *         String orgId = ctx.orgContext(req).organizationId();
 *         return Response.ok(ctx.db().query("...", List.of(orgId))).build();
 *     }
 * }
 * }</pre>
 *
 * <p>Use {@code @OrgScoped(requireUser = true)} when the endpoint also requires an
 * authenticated user (not just a system/service token). The filter then fails 401 when
 * {@link OrgContext#userId()} is {@code null}.
 *
 * <p>Endpoints that are intentionally public (health checks, callbacks) should simply omit
 * this annotation.
 *
 * @since 0.2.0
 */
@NameBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface OrgScoped {

    /**
     * When {@code true}, also require an authenticated user (not just an org token).
     * Default {@code false}: an org-scoped service token is sufficient.
     */
    boolean requireUser() default false;
}
