package com.example.expression;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 逻辑组合表达式 — 将多个子表达式通过 AND / OR 组合。
 *
 * <p>例如：</p>
 * <ul>
 *   <li>{@code age > 18 AND name = "Tom"}
 *       → LogicalExpression(AND, [GT(age,18), EQ(name,"Tom")])</li>
 *   <li>{@code status = 1 OR status = 2}
 *       → LogicalExpression(OR, [EQ(status,1), EQ(status,2)])</li>
 * </ul>
 *
 * <p>注意：operands 列表至少包含 2 个元素。
 * 单个操作数不需要 LogicalExpression 包装。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class LogicalExpression implements Expression {

    /** 逻辑运算符（AND / OR） */
    private final LogicalOperator operator;

    /** 子表达式列表（不可变） */
    private final List<Expression> operands;

    /**
     * 构造逻辑组合表达式。
     *
     * @param operator 逻辑运算符
     * @param operands 子表达式列表（至少 2 个）
     * @throws IllegalArgumentException 如果 operands 少于 2 个
     */
    public LogicalExpression(LogicalOperator operator, List<Expression> operands) {
        this.operator = Objects.requireNonNull(operator, "operator 不能为 null");
        Objects.requireNonNull(operands, "operands 不能为 null");
        if (operands.size() < 2) {
            throw new IllegalArgumentException("LogicalExpression 至少需要 2 个操作数，当前: " + operands.size());
        }
        this.operands = Collections.unmodifiableList(new ArrayList<>(operands));
    }

    /**
     * 便捷工厂方法 — 构造 AND 表达式。
     *
     * @param left  左子表达式
     * @param right 右子表达式
     * @return LogicalExpression(AND, [left, right])
     */
    public static LogicalExpression and(Expression left, Expression right) {
        return new LogicalExpression(LogicalOperator.AND, List.of(left, right));
    }

    /**
     * 便捷工厂方法 — 构造 OR 表达式。
     *
     * @param left  左子表达式
     * @param right 右子表达式
     * @return LogicalExpression(OR, [left, right])
     */
    public static LogicalExpression or(Expression left, Expression right) {
        return new LogicalExpression(LogicalOperator.OR, List.of(left, right));
    }

    public LogicalOperator getOperator() {
        return operator;
    }

    public List<Expression> getOperands() {
        return operands;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitLogical(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LogicalExpression that)) return false;
        return operator == that.operator && operands.equals(that.operands);
    }

    @Override
    public int hashCode() {
        return Objects.hash(operator, operands);
    }

    @Override
    public String toString() {
        String op = " " + operator + " ";
        return "(" + operands.stream()
            .map(Object::toString)
            .reduce((a, b) -> a + op + b)
            .orElse("") + ")";
    }
}
