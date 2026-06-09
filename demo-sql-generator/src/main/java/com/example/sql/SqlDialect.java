package com.example.sql;

/**
 * SQL 方言枚举。
 *
 * <p>不同数据库的 SQL 语法有细微差异，例如：</p>
 * <ul>
 *   <li>MySQL 使用反引号 {@code ``} 转义标识符</li>
 *   <li>PostgreSQL 使用双引号 {@code ""} 转义标识符</li>
 *   <li>MySQL 的 LIMIT 语法与 PostgreSQL 相同</li>
 *   <li>LIKE 的转义字符处理可能不同</li>
 * </ul>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public enum SqlDialect {

    /** MySQL 方言 */
    MYSQL("`", "`"),

    /** PostgreSQL 方言 */
    POSTGRESQL("\"", "\"");

    /** 标识符开始引号 */
    private final String identifierQuoteStart;

    /** 标识符结束引号 */
    private final String identifierQuoteEnd;

    SqlDialect(String identifierQuoteStart, String identifierQuoteEnd) {
        this.identifierQuoteStart = identifierQuoteStart;
        this.identifierQuoteEnd = identifierQuoteEnd;
    }

    /**
     * 转义标识符（列名/表名）。
     *
     * @param identifier 原始标识符
     * @return 转义后的标识符
     */
    public String quoteIdentifier(String identifier) {
        return identifierQuoteStart + identifier + identifierQuoteEnd;
    }
}
