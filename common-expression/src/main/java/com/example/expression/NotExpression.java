package com.example.expression;

import java.util.Objects;

/**
 * NOT 表达式 — 对子表达式取反。
 *
 * <p>例如：</p>
 * <ul>
 *   <li>{@code NOT deleted} → NotExpression(Property("deleted"))</li>
 *   <li>{@code NOT (age > 18)} → NotExpression(GT(age, 18))</li>
 * </ul>
 *
 * <p>SQL 生成时输出为：{@code NOT (...)}，括号保证优先级正确。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class NotExpression implements Expression {

    /** 被取反的子表达式 */
    private final Expression operand;

    /**
     * 构造 NOT 表达式。
     *
     * @param operand 被取反的子表达式
     */
    public NotExpression(Expression operand) {
        this.operand = Objects.requireNonNull(operand, "operand 不能为 null");
    }

    public Expression getOperand() {
        return operand;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitNot(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NotExpression that)) return false;
        return operand.equals(that.operand);
    }

    @Override
    public int hashCode() {
        return Objects.hash(operand);
    }

    @Override
    public String toString() {
        return "NOT (" + operand + ")";
    }
}
