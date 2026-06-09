package com.example.sql;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * SQL 生成结果 — 包含参数化 SQL 和参数列表。
 *
 * <p>设计原则：SQL 使用 {@code ?} 占位符，参数单独传递，
 * 防止 SQL 注入。</p>
 *
 * <p>示例：</p>
 * <pre>{@code
 * SqlResult result = SqlGenerator.generate(expr, SqlDialect.MYSQL);
 * // result.getSql()    → "age > ? AND name = ?"
 * // result.getParams() → [18, "Tom"]
 * }</pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class SqlResult {

    /** 参数化 SQL 片段 */
    private final String sql;

    /** 参数列表（与 SQL 中的 ? 占位符一一对应） */
    private final List<Object> params;

    public SqlResult(String sql, List<Object> params) {
        this.sql = Objects.requireNonNull(sql, "sql 不能为 null");
        this.params = Collections.unmodifiableList(
            List.copyOf(Objects.requireNonNull(params, "params 不能为 null"))
        );
    }

    public String getSql() {
        return sql;
    }

    public List<Object> getParams() {
        return params;
    }

    /**
     * 获取完整的 WHERE 子句（含 WHERE 关键字）。
     *
     * @return "WHERE age > ? AND name = ?"
     */
    public String toWhereClause() {
        return "WHERE " + sql;
    }

    @Override
    public String toString() {
        return sql + " | params=" + params;
    }
}
