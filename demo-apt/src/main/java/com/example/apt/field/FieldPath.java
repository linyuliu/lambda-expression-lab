package com.example.apt.field;

import com.example.expression.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 字段路径基类 — Q 类中每个字段的类型。
 *
 * <p>对应 QueryDSL 的 {@code SimplePath} / {@code ComparablePath}，
 * 或 MyBatis Flex 的 {@code Column}。</p>
 *
 * <p>每个 FieldPath 持有一个属性名，提供链式比较方法，
 * 直接返回 {@link Expression} 实例：</p>
 * <pre>{@code
 * QUser.user.age.gt(18)           // → BinaryExpression(GT, age, 18)
 * QUser.user.name.eq("Tom")       // → BinaryExpression(EQ, name, "Tom")
 * QUser.user.age.in(18, 19, 20)   // → InExpression(age, [18, 19, 20])
 * }</pre>
 *
 * <p>所有比较方法返回 {@link Expression}，可以直接参与
 * {@code .and()} / {@code .or()} 组合。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public abstract class FieldPath<T> {

    /** 属性名（对应实体类的字段名） */
    private final String propertyName;

    /**
     * 构造字段路径。
     *
     * @param propertyName 属性名
     */
    protected FieldPath(String propertyName) {
        this.propertyName = Objects.requireNonNull(propertyName, "propertyName 不能为 null");
    }

    public String getPropertyName() {
        return propertyName;
    }

    // ============================================================
    // 比较方法 — 返回 Expression
    // ============================================================

    /**
     * 等于 (=)。
     *
     * @param value 比较值
     * @return EQ 表达式
     */
    public Expression eq(T value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.EQ,
            new ConstantExpression(value, getType())
        );
    }

    /**
     * 不等于 (!=)。
     */
    public Expression ne(T value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.NE,
            new ConstantExpression(value, getType())
        );
    }

    /**
     * 大于 (&gt;)。
     * 仅适用于 Comparable 类型。
     */
    public Expression gt(T value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.GT,
            new ConstantExpression(value, getType())
        );
    }

    /**
     * 大于等于 (&gt;=)。
     */
    public Expression ge(T value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.GE,
            new ConstantExpression(value, getType())
        );
    }

    /**
     * 小于 (&lt;)。
     */
    public Expression lt(T value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.LT,
            new ConstantExpression(value, getType())
        );
    }

    /**
     * 小于等于 (&lt;=)。
     */
    public Expression le(T value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.LE,
            new ConstantExpression(value, getType())
        );
    }

    /**
     * IN 查询。
     *
     * @param values 值列表
     * @return IN 表达式
     */
    @SafeVarargs
    public final Expression in(T... values) {
        List<Expression> exprs = new ArrayList<>(values.length);
        for (T v : values) {
            exprs.add(new ConstantExpression(v, getType()));
        }
        return new InExpression(
            new PropertyExpression(propertyName, getType()),
            exprs
        );
    }

    /**
     * LIKE 查询（仅适用于 String 类型字段）。
     *
     * @param pattern 匹配模式（含 % 和 _ 通配符）
     * @return LIKE 表达式
     * @throws ClassCastException 如果 T 不是 String
     */
    public Expression like(String pattern) {
        return new LikeExpression(
            new PropertyExpression(propertyName, getType()),
            pattern
        );
    }

    /**
     * IS NULL。
     */
    public Expression isNull() {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.EQ,
            new ConstantExpression(null, getType())
        );
    }

    /**
     * IS NOT NULL。
     */
    public Expression isNotNull() {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.NE,
            new ConstantExpression(null, getType())
        );
    }

    /**
     * 获取字段的 Java 类型（由子类实现）。
     *
     * @return 字段类型
     */
    protected abstract Class<T> getType();

    @Override
    public String toString() {
        return propertyName;
    }
}
