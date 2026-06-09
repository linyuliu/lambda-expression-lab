package com.example.expression;

import java.util.Objects;

/**
 * LIKE 表达式 — 表示属性值匹配某个模式。
 *
 * <p>例如：</p>
 * <ul>
 *   <li>{@code name LIKE "%Tom%"}</li>
 *   <li>{@code email LIKE "%@gmail.com"}</li>
 * </ul>
 *
 * <p>SQL 生成时输出为：{@code name LIKE ?}（参数由调用方提供，已含通配符）。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class LikeExpression implements Expression {

    /** 属性表达式 */
    private final Expression property;

    /** 匹配模式（包含 SQL 通配符 % 和 _） */
    private final String pattern;

    /**
     * 构造 LIKE 表达式。
     *
     * @param property 属性表达式
     * @param pattern  匹配模式
     */
    public LikeExpression(Expression property, String pattern) {
        this.property = Objects.requireNonNull(property, "property 不能为 null");
        this.pattern = Objects.requireNonNull(pattern, "pattern 不能为 null");
    }

    public Expression getProperty() {
        return property;
    }

    public String getPattern() {
        return pattern;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitLike(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LikeExpression that)) return false;
        return property.equals(that.property) && pattern.equals(that.pattern);
    }

    @Override
    public int hashCode() {
        return Objects.hash(property, pattern);
    }

    @Override
    public String toString() {
        return property + " LIKE \"" + pattern + "\"";
    }
}
