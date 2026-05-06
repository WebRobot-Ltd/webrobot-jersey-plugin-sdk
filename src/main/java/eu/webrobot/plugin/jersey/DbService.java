package eu.webrobot.plugin.jersey;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * High-level database access for plugins. Wraps the platform-managed DataSource so plugins
 * don't have to manage Connection / PreparedStatement lifecycles by hand.
 *
 * <p>The 95% case: read with {@link #query} or {@link #insertReturning}, write with
 * {@link #execute}, group multi-statement work in {@link #transaction}.
 *
 * <p>Power users can still get a raw {@link javax.sql.DataSource} via {@link WebroPluginContext#dataSource()}.
 *
 * <p>All methods translate {@link SQLException} into {@link RuntimeException} (chained) so
 * resource methods don't have to declare {@code throws SQLException}; failures bubble up to
 * the JAX-RS exception mapper as 500s.
 *
 * <h3>Parameter binding</h3>
 * Supported parameter types: {@code null}, primitives and their boxed wrappers, {@link String},
 * {@link java.util.Date}, {@link java.sql.Timestamp}, {@link java.math.BigDecimal}, {@code byte[]},
 * and any Postgres-specific value as {@code String} bound via {@code setObject(i, v, Types.OTHER)}
 * (suitable for {@code jsonb} casts using {@code ?::jsonb} in SQL).
 *
 * @since 0.2.0
 */
public interface DbService {

    /**
     * Execute a SELECT and return all rows. Empty list when no rows match.
     * Column keys in returned maps preserve the case JDBC reports (typically lowercase for Postgres).
     *
     * @param sql    SQL with {@code ?} placeholders
     * @param params positional parameter values, in order
     * @return list of rows; never {@code null}
     */
    List<Map<String, Object>> query(String sql, List<Object> params);

    /**
     * Execute an INSERT, UPDATE, or DELETE. Returns the affected row count.
     */
    int execute(String sql, List<Object> params);

    /**
     * Execute an INSERT and return the generated primary key.
     * Use only with single-key tables. The SQL must end with {@code RETURNING id} (Postgres) or
     * use generated keys retrieval; for portability prefer the {@code RETURNING} form.
     */
    long insertReturning(String sql, List<Object> params);

    /**
     * Run a block of statements in a single transaction. The provided callback receives a
     * dedicated Connection with {@code autoCommit=false}. The transaction commits on normal
     * return and rolls back on any exception.
     *
     * @param fn callback that runs inside the transaction
     * @param <T> return type of the callback
     * @return the value returned by {@code fn}
     */
    <T> T transaction(TransactionFn<T> fn);

    /** Callback for {@link #transaction}. */
    @FunctionalInterface
    interface TransactionFn<T> {
        T apply(Connection conn) throws SQLException;
    }
}
