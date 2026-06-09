package com.example.expression;

import java.util.Objects;

/**
 * 二元比较表达式 — 表示左操作数与右操作数之间的比较。
 *
 * <p>例如：</p>
 * <ul>
 *   <li>{@code age > 18} → BinaryExpression(Property("age"), GT, Constant(18))</li>
 *   <li>{@code name = "Tom"} → BinaryExpression(Property("name"), EQ, Constant("Tom"))</li>
 * </ul>
 *
 * <p>SQL 生成时输出为：{@code left operator right}，
 * 例如 {@code age > ?}（参数化查询，? 占位符）。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class BinaryExpression implements Expression {

    /** 左操作数（通常是 PropertyExpression） */
    private final Expression left;

    /** 比较运算符 */
    private final Operator operator;

    /** 右操作数（通常是 ConstantExpression） */
    private final Expression right;

    /**
     * 构造二元比较表达式。
     *
     * @param left     左操作数
     * @param operator 比较运算符
     * @param right    右操作数
     */
    public BinaryExpression(Expression left, Operator operator, Expression right) {
        this.left = Objects.requireNonNull(left, "left 不能为 null");
        this.operator = Objects.requireNonNull(operator, "operator 不能为 null");
        this.right = Objects.requireNonNull(right, "right 不能为 null");
    }

    public Expression getLeft() {
        return left;
    }

    public Operator getOperator() {
        return operator;
    }

    public Expression getRight() {
        return right;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitBinary(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BinaryExpression that)) return false;
        return left.equals(that.left)
            && operator == that.operator
            && right.equals(that.right);
    }

    @Override
    public int hashCode() {
        return Objects.hash(left, operator, right);
    }

    @Override
    public String toString() {
        return left + " " + operator.getSymbol() + " " + right;
    }
}
