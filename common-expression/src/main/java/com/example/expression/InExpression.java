package com.example.expression;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * IN 表达式 — 表示属性值在某个集合中。
 *
 * <p>例如：</p>
 * <ul>
 *   <li>{@code status IN (1, 2, 3)}</li>
 *   <li>{@code name IN ("Tom", "Jerry")}</li>
 * </ul>
 *
 * <p>SQL 生成时输出为：{@code status IN (?, ?, ?)}</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class InExpression implements Expression {

    /** 属性表达式 */
    private final Expression property;

    /** 值列表（不可变） */
    private final List<Expression> values;

    /**
     * 构造 IN 表达式。
     *
     * @param property 属性表达式
     * @param values   值列表（至少 1 个）
     * @throws IllegalArgumentException 如果 values 为空
     */
    public InExpression(Expression property, List<Expression> values) {
        this.property = Objects.requireNonNull(property, "property 不能为 null");
        Objects.requireNonNull(values, "values 不能为 null");
        if (values.isEmpty()) {
            throw new IllegalArgumentException("IN 表达式的值列表不能为空");
        }
        this.values = Collections.unmodifiableList(new ArrayList<>(values));
    }

    public Expression getProperty() {
        return property;
    }

    public List<Expression> getValues() {
        return values;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitIn(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof InExpression that)) return false;
        return property.equals(that.property) && values.equals(that.values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(property, values);
    }

    @Override
    public String toString() {
        String vals = values.stream()
            .map(Object::toString)
            .reduce((a, b) -> a + ", " + b)
            .orElse("");
        return property + " IN (" + vals + ")";
    }
}
