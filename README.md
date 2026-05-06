# WebRobot Jersey Plugin SDK

Public API for building **vertical plugins** for the [WebRobot](https://webrobot.eu) platform.

Plugins extend the platform with custom REST endpoints, database schemas, ETL stage declarations, and UI components — without depending on any internal WebRobot class.

---

## Quick start

Use the **WebRobot CLI** to scaffold a plugin project:

```bash
webrobot plugin new my-plugin --group com.mycompany --type jersey
```

CLI source and installation: **[github.com/WebRobot-Ltd/WebRobot-CLI](https://github.com/WebRobot-Ltd/WebRobot-CLI)**

---

## Maven dependency

Add the GitHub Packages repository and the SDK dependency to your `pom.xml`:

```xml
<repositories>
    <repository>
        <id>github-webrobot</id>
        <url>https://maven.pkg.github.com/WebRobot-Ltd/webrobot-jersey-plugin-sdk</url>
    </repository>
</repositories>

<dependencies>
    <!-- Only WebRobot dependency needed -->
    <dependency>
        <groupId>eu.webrobot</groupId>
        <artifactId>webrobot-jersey-plugin-sdk</artifactId>
        <version>0.2.0</version>
        <scope>provided</scope>
    </dependency>

    <!-- JAX-RS standard — provided by the platform at runtime -->
    <dependency>
        <groupId>jakarta.ws.rs</groupId>
        <artifactId>jakarta.ws.rs-api</artifactId>
        <version>2.1.6</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

> All dependencies are `provided` — the platform supplies them at runtime. Your JAR stays lean.

---

## Plugin structure

```
my-plugin/
├── pom.xml
├── manifest.json               ← plugin descriptor (loaded by the platform)
└── src/
    └── main/
        ├── java/com/mycompany/
        │   └── MyPlugin.java   ← extends WebroPlugin + @Path
        └── resources/
            └── db/migration/myplugin/
                └── V1__init.sql   ← optional Flyway migration
```

---

## Implementing a plugin

```java
import eu.webrobot.plugin.jersey.WebroPlugin;
import eu.webrobot.plugin.jersey.WebroPluginContext;
import javax.ws.rs.*;
import javax.ws.rs.core.*;

@Path("/webrobot/api/my-plugin")
@Produces(MediaType.APPLICATION_JSON)
public class MyPlugin extends WebroPlugin {

    private WebroPluginContext ctx;

    @Override
    public String pluginId() { return "my-plugin"; }  // must match manifest.json

    @Override
    public void bootstrap(WebroPluginContext context) {
        this.ctx = context;
        // initialise state, seed data, etc.
    }

    @GET
    @Path("/status")
    public Response status() {
        return Response.ok(Map.of("status", "ok", "build", ctx.buildType())).build();
    }

    @POST
    @Path("/process")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response process(Map<String, Object> body) {
        String result = ctx.llm().infer(String.valueOf(body.get("prompt")));
        return Response.ok(Map.of("result", result)).build();
    }
}
```

---

## manifest.json

Required file — must be included in the JAR root (configure in `pom.xml` resources).

```json
{
  "pluginId": "my-plugin",
  "version": "0.1.0",
  "pluginType": "api",
  "displayName": "My Plugin",
  "description": "What this plugin does.",
  "mainClass": "com.mycompany.MyPlugin",
  "bootstrapMethod": "bootstrap",
  "enabled": true,
  "organizationIds": [],

  "stages": [
    {
      "stage_name": "my_stage",
      "description": "ETL stage contributed by this plugin.",
      "extensionType": "stage",
      "arg_schema": [
        { "name": "field", "type": "string", "required": true }
      ]
    }
  ],

  "dbMigrations": {
    "enabled": true,
    "location": "db/migration/myplugin"
  }
}
```

### `pluginType` values

| Value | Description |
|-------|-------------|
| `api` | Contributes REST endpoints |
| `spark_stage` | Contributes ETL pipeline stages |
| `spark_resolver` | Contributes attribute resolvers |
| `spark_action` | Contributes browser actions |
| `spark_mixed` | Combination of the above |

---

## WebroPluginContext API

Injected at `bootstrap()` — access platform services without internal classes.

### `ctx.storage()` — object storage

```java
ctx.storage().upload("plugins/my-plugin/data.json", bytes, "application/json");
byte[] data  = ctx.storage().download("plugins/my-plugin/data.json");
boolean ok   = ctx.storage().exists("plugins/my-plugin/data.json");
String url   = ctx.storage().presignedUrl("plugins/my-plugin/file.csv", 3600);
List<String> files = ctx.storage().list("plugins/my-plugin/");
```

### `ctx.llm()` — LLM inference

```java
String result = ctx.llm().infer("Summarise this text: " + text);
String result = ctx.llm().infer(userPrompt, systemPrompt);
String result = ctx.llm().infer(prompt, systemPrompt, "groq", null);
boolean ok    = ctx.llm().isAvailable();
```

Supported providers: `groq`, `openai`, `anthropic`, `togetherai`.

### `ctx.credentials()` — cloud credentials

```java
Optional<String> key = ctx.credentials().apiKey("openai");
boolean hasAws       = ctx.credentials().hasCredentials("aws");
```

### `ctx.dataSource()` — raw JDBC DataSource

```java
// Power-user path. For typical query/execute/transaction usage, prefer ctx.db() (v0.2+).
try (Connection conn = ctx.dataSource().getConnection()) {
    // execute plugin-specific queries
}
```

> Prefix your tables with the plugin ID to avoid conflicts: `my_plugin_orders`, `my_plugin_logs`.

### `ctx.db()` — high-level DB access *(v0.2.0+)*

The 95%-case helper that wraps `dataSource()` with parameter-bound query/execute/transaction methods. Eliminates per-endpoint JDBC boilerplate.

```java
// SELECT — returns ordered maps
List<Map<String, Object>> rows = ctx.db().query(
    "SELECT id, name FROM my_plugin_items WHERE org_id = ? AND status = ?",
    List.of(orgId, "active"));

// INSERT/UPDATE/DELETE
int affected = ctx.db().execute(
    "UPDATE my_plugin_items SET status = ? WHERE id = ?",
    List.of("archived", itemId));

// INSERT with generated key (use RETURNING id in SQL)
long newId = ctx.db().insertReturning(
    "INSERT INTO my_plugin_items (org_id, name) VALUES (?, ?) RETURNING id",
    List.of(orgId, "new item"));

// Multi-statement transaction — auto-commit on return, rollback on throw
ctx.db().transaction(conn -> {
    // use conn.prepareStatement(...) here
    return null;
});
```

Parameter binding supports `null`, primitives, `String`, `java.util.Date`, `Timestamp`, `BigDecimal`, `byte[]`. For Postgres `jsonb` use `?::jsonb` in the SQL and pass a JSON `String`.

### `ctx.orgContext(req)` — multi-tenancy context *(v0.2.0+)*

Resolves the organization and user identity from the JWT-validated request attributes. Use `organizationId()` for ALL DB query scoping — never trust an org ID from request body or query params.

```java
@GET
@Path("/items")
public Response listItems(@Context HttpServletRequest req) {
    OrgContext octx = ctx.orgContext(req);
    if (!octx.isResolved()) return Response.status(401).build();

    String orgId = octx.organizationId();
    boolean isAdmin = octx.roles().contains("admin");

    return Response.ok(ctx.db().query(
        "SELECT * FROM my_plugin_items WHERE org_id = ? ORDER BY created_at DESC LIMIT 100",
        List.of(orgId))).build();
}
```

### `@OrgScoped` — declarative multi-tenancy guard *(v0.2.0+)*

Annotate resource classes or methods to fail-fast (HTTP 401) when no org context is resolved. Eliminates the manual `if (!isResolved())` check on every endpoint.

```java
@Path("/webrobot/api/my-plugin")
@OrgScoped                                      // applies to all methods
public class MyPlugin extends WebroPlugin {

    @GET @Path("/items")
    public Response items(@Context HttpServletRequest req) {
        // OrgContext is guaranteed resolved here — filter would have rejected otherwise
        String orgId = ctx.orgContext(req).organizationId();
        return Response.ok(ctx.db().query("...", List.of(orgId))).build();
    }

    @GET @Path("/admin-only")
    @OrgScoped(requireUser = true)              // also requires authenticated user
    public Response adminOnly(@Context HttpServletRequest req) { ... }

    @GET @Path("/health")                       // no annotation = public
    public Response health() { ... }
}
```

### `ctx.config()` — platform configuration

```java
String endpoint = ctx.config("MINIO_ENDPOINT", "https://s3.example.com");
String env      = ctx.buildType(); // "dev" | "staging" | "prod"
```

---

## Database migrations

Declare in `manifest.json`:
```json
"dbMigrations": { "enabled": true, "location": "db/migration/myplugin" }
```

Place Flyway SQL files in `src/main/resources/db/migration/myplugin/`:
```
V1__create_tables.sql
V2__add_index.sql
```

Migrations run automatically when the plugin is loaded. Each plugin gets its own Flyway history table (`flyway_schema_history_my_plugin`) to avoid conflicts.

---

## Deployment

1. **Build** the JAR:
   ```bash
   mvn clean package
   ```

2. **Upload** JAR and `manifest.json` to MinIO:
   ```
   jars/{dev|staging|prod}/plugins/my-plugin.jar
   jars/{dev|staging|prod}/plugins/my-plugin-manifest.json
   ```

3. **Register** via admin API (super_admin only):
   ```bash
   curl -X POST https://api.webrobot.eu/webrobot/api/admin/plugin-installations \
     -H "X-API-Key: $API_KEY" \
     -d '{"pluginId":"my-plugin","jarPath":"jars/dev/plugins/my-plugin.jar","manifestPath":"..."}'
   ```

4. **Enable** via admin API or trigger reload:
   ```bash
   curl -X POST https://api.webrobot.eu/webrobot/api/admin/plugin-installations/reload \
     -H "X-API-Key: $API_KEY"
   ```

---

## Example plugin

A complete working example is available at:
**[github.com/WebRobot-Ltd/webrobot-example-jersey-plugin](https://github.com/WebRobot-Ltd/webrobot-example-jersey-plugin)**

---

## Software factory (CLI)

**[github.com/WebRobot-Ltd/WebRobot-CLI](https://github.com/WebRobot-Ltd/WebRobot-CLI)**

```bash
webrobot plugin new my-plugin --group com.mycompany --type jersey
webrobot plugin add stage   MyStage   --type transform
webrobot plugin add resolver MyResolver
```
