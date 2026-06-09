package com.example.benchmark.expr;

/**
 * 通用表达式节点 — 所有路线最终输出的统一结构。
 *
 * <p>无论哪条路线，最终都产出 Expr。
 * 基准测试衡量的是「从输入到产出 Expr」的全链路耗时。</p>
 *
 * <p>JDK 8 兼容：不使用 record / sealed / pattern matching。</p>
 */
public final class Expr {

    public enum Kind { PROPERTY, CONSTANT, COMPARE, AND, OR, NOT }

    private final Kind kind;
    private final String name;      // PROPERTY: 属性名; COMPARE: 运算符
    private final Class<?> type;    // PROPERTY: 属性类型
    private final Object value;     // CONSTANT: 常量值
    private final Expr left;        // COMPARE/NOT: 左操作数; AND/OR: null
    private final Expr right;       // COMPARE: 右操作数
    private final Expr[] operands;  // AND/OR: 子表达式数组

    private Expr(Kind kind, String name, Class<?> type, Object value,
                 Expr left, Expr right, Expr[] operands) {
        this.kind = kind;
        this.name = name;
        this.type = type;
        this.value = value;
        this.left = left;
        this.right = right;
        this.operands = operands;
    }

    // === 工厂方法 ===

    /** 属性引用: age */
    public static Expr property(String name, Class<?> type) {
        return new Expr(Kind.PROPERTY, name, type, null, null, null, null);
    }

    /** 常量: 18, "Tom" */
    public static Expr constant(Object value) {
        return new Expr(Kind.CONSTANT, null, null, value, null, null, null);
    }

    /** 比较: age > 18 */
    public static Expr compare(String op, Expr left, Expr right) {
        return new Expr(Kind.COMPARE, op, null, null, left, right, null);
    }

    /** 逻辑 AND */
    public static Expr and(Expr a, Expr b) {
        return new Expr(Kind.AND, null, null, null, null, null, new Expr[]{a, b});
    }

    /** 逻辑 OR */
    public static Expr or(Expr a, Expr b) {
        return new Expr(Kind.OR, null, null, null, null, null, new Expr[]{a, b});
    }

    /** 逻辑 NOT */
    public static Expr not(Expr operand) {
        return new Expr(Kind.NOT, null, null, operand, null, null, null);
    }

    // === 访问器 ===

    public Kind getKind() { return kind; }
    public String getName() { return name; }
    public Class<?> getType() { return type; }
    public Object getValue() { return value; }
    public Expr getLeft() { return left; }
    public Expr getRight() { return right; }
    public Expr[] getOperands() { return operands; }

    @Override
    public String toString() {
        switch (kind) {
            case PROPERTY: return name;
            case CONSTANT: return String.valueOf(value);
            case COMPARE: return left + " " + name + " " + right;
            case AND: return joinOperands(" AND ");
            case OR:  return joinOperands(" OR ");
            case NOT: return "NOT " + left;
            default: return "?";
        }
    }

    private String joinOperands(String sep) {
        if (operands != null && operands.length > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < operands.length; i++) {
                if (i > 0) sb.append(sep);
                sb.append(operands[i]);
            }
            return sb.toString();
        }
        if (left != null && right != null) return left + sep + right;
        if (left != null) return String.valueOf(left);
        return "?";
    }
}
