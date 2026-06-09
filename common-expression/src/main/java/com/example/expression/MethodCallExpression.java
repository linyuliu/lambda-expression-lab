package com.example.expression;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 方法调用表达式 — 表示对属性执行某个方法。
 *
 * <p>常见场景：</p>
 * <ul>
 *   <li>{@code name.equals("Tom")} → MethodCall("equals", Property("name"), [Constant("Tom")])</li>
 *   <li>{@code name.contains("om")} → MethodCall("contains", Property("name"), [Constant("om")])</li>
 *   <li>{@code name.startsWith("T")} → MethodCall("startsWith", Property("name"), [Constant("T")])</li>
 * </ul>
 *
 * <p>SQL 生成时，不同方法映射到不同的 SQL 片段：</p>
 * <ul>
 *   <li>equals → {@code name = ?}</li>
 *   <li>contains → {@code name LIKE ?}（自动加 % 通配符）</li>
 *   <li>startsWith → {@code name LIKE ?}</li>
 *   <li>endsWith → {@code name LIKE ?}</li>
 * </ul>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class MethodCallExpression implements Expression {

    /** 方法名，如 "equals"、"contains"、"startsWith" */
    private final String methodName;

    /** 调用目标（通常是 PropertyExpression） */
    private final Expression target;

    /** 方法参数列表（不可变） */
    private final List<Expression> arguments;

    /**
     * 构造方法调用表达式。
     *
     * @param methodName 方法名
     * @param target     调用目标
     * @param arguments  方法参数
     */
    public MethodCallExpression(String methodName, Expression target, List<Expression> arguments) {
        this.methodName = Objects.requireNonNull(methodName, "methodName 不能为 null");
        this.target = Objects.requireNonNull(target, "target 不能为 null");
        this.arguments = Collections.unmodifiableList(
            new ArrayList<>(Objects.requireNonNull(arguments, "arguments 不能为 null"))
        );
    }

    public String getMethodName() {
        return methodName;
    }

    public Expression getTarget() {
        return target;
    }

    public List<Expression> getArguments() {
        return arguments;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitMethodCall(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MethodCallExpression that)) return false;
        return methodName.equals(that.methodName)
            && target.equals(that.target)
            && arguments.equals(that.arguments);
    }

    @Override
    public int hashCode() {
        return Objects.hash(methodName, target, arguments);
    }

    @Override
    public String toString() {
        String args = arguments.stream()
            .map(Object::toString)
            .reduce((a, b) -> a + ", " + b)
            .orElse("");
        return target + "." + methodName + "(" + args + ")";
    }
}
