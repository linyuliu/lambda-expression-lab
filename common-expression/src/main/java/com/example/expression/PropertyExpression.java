package com.example.expression;

import java.util.Objects;

/**
 * 属性表达式 — 表示对实体某个属性的引用。
 *
 * <p>对应 Java 中的 getter 调用或字段访问。例如：</p>
 * <ul>
 *   <li>{@code user.getAge()} → PropertyExpression("age", Integer.class)</li>
 *   <li>{@code user.getAddress().getCity()} → PropertyExpression("city", String.class, "address.city")</li>
 * </ul>
 *
 * <p>属性名（propertyName）是最终属性名，fullPath 是完整的点分路径。
 * 对于简单属性，两者相同；对于嵌套属性，fullPath 包含中间路径。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class PropertyExpression implements Expression {

    /** 属性名，如 "age"、"name" */
    private final String propertyName;

    /** 完整路径，如 "age"、"address.city" */
    private final String fullPath;

    /** 属性的 Java 类型 */
    private final Class<?> propertyType;

    /**
     * 构造属性表达式（简单属性，路径与属性名相同）。
     *
     * @param propertyName 属性名
     * @param propertyType 属性类型
     */
    public PropertyExpression(String propertyName, Class<?> propertyType) {
        this(propertyName, propertyName, propertyType);
    }

    /**
     * 构造属性表达式（支持嵌套路径）。
     *
     * @param propertyName 最终属性名
     * @param fullPath     完整点分路径
     * @param propertyType 属性类型
     */
    public PropertyExpression(String propertyName, String fullPath, Class<?> propertyType) {
        this.propertyName = Objects.requireNonNull(propertyName, "propertyName 不能为 null");
        this.fullPath = Objects.requireNonNull(fullPath, "fullPath 不能为 null");
        this.propertyType = Objects.requireNonNull(propertyType, "propertyType 不能为 null");
    }

    public String getPropertyName() {
        return propertyName;
    }

    public String getFullPath() {
        return fullPath;
    }

    public Class<?> getPropertyType() {
        return propertyType;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitProperty(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PropertyExpression that)) return false;
        return propertyName.equals(that.propertyName)
            && fullPath.equals(that.fullPath)
            && propertyType.equals(that.propertyType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(propertyName, fullPath, propertyType);
    }

    @Override
    public String toString() {
        return "Property(" + fullPath + ")";
    }
}
