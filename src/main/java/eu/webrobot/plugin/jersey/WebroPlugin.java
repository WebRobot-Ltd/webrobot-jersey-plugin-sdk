package eu.webrobot.plugin.jersey;

/**
 * Base class for WebRobot vertical plugins.
 *
 * <p>A plugin is a JAX-RS resource class that extends this base and is packaged
 * as a JAR with a {@code manifest.json} descriptor. The platform loads the JAR
 * dynamically and calls {@link #bootstrap(WebroPluginContext)} once after registration.
 *
 * <h3>Minimal example:</h3>
 * <pre>{@code
 * @Path("/webrobot/api/my-plugin")
 * public class MyPlugin extends WebroPlugin {
 *
 *     private WebroPluginContext ctx;
 *
 *     @Override public String pluginId() { return "my-plugin"; }
 *
 *     @Override
 *     public void bootstrap(WebroPluginContext context) {
 *         this.ctx = context;
 *     }
 *
 *     @GET @Path("/status") @Produces(MediaType.APPLICATION_JSON)
 *     public Response status() {
 *         return Response.ok(Map.of("status", "ok")).build();
 *     }
 * }
 * }</pre>
 */
public abstract class WebroPlugin {

    /** Must match the {@code pluginId} field in {@code manifest.json}. */
    public abstract String pluginId();

    /**
     * Called by the platform once after the JAR is loaded and Jersey has registered the class.
     * Use this to initialise state, run DB migrations, seed data, etc.
     *
     * @param context access to platform services (storage, LLM, credentials)
     */
    public void bootstrap(WebroPluginContext context) {}

    /**
     * Called when the platform shuts down or when the plugin is disabled.
     * Override to release resources.
     */
    public void shutdown() {}
}
