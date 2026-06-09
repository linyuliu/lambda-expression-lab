package com.example.expression;

import java.util.Objects;

/**
 * 常量表达式 — 表示一个字面量值。
 *
 * <p>例如：</p>
 * <ul>
 *   <li>{@code 18} → ConstantExpression(18, Integer.class)</li>
 *   <li>{@code "Tom"} → ConstantExpression("Tom", String.class)</li>
 *   <li>{@code true} → ConstantExpression(true, Boolean.class)</li>
 * </ul>
 *
 * <p>常量是不可变的，构建后值和类型都不会改变。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class ConstantExpression implements Expression {

    /** 常量值 */
    private final Object value;

    /** 常量的 Java 类型（用于 SQL 生成时的类型推断） */
    private final Class<?> type;

    /**
     * 构造常量表达式。
     *
     * @param value 常量值
     * @param type  常量类型
     */
    public ConstantExpression(Object value, Class<?> type) {
        this.value = value;  // 允许 null（SQL 中的 NULL）
        this.type = Objects.requireNonNull(type, "type 不能为 null");
    }

    /**
     * 便捷工厂方法 — 自动推断类型。
     *
     * @param value 常量值（不能为 null）
     * @return ConstantExpression 实例
     */
    public static ConstantExpression of(Object value) {
        Objects.requireNonNull(value, "value 不能为 null（使用 new ConstantExpression(null, Xxx.class)）");
        return new ConstantExpression(value, value.getClass());
    }

    public Object getValue() {
        return value;
    }

    public Class<?> getType() {
        return type;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitConstant(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ConstantExpression that)) return false;
        return Objects.equals(value, that.value) && type.equals(that.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, type);
    }

    @Override
    public String toString() {
        if (value == null) return "NULL";
        if (type == String.class) return "\"" + value + "\"";
        return String.valueOf(value);
    }
}
