package com.example.sql;

import com.example.expression.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * SQL 生成器 — 将 Expression 树转换为参数化 SQL WHERE 子句。
 *
 * <p>采用 Visitor 模式遍历表达式树，为每种节点类型生成对应的 SQL 片段。
 * 参数使用 {@code ?} 占位符，防止 SQL 注入。</p>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * Expression expr = LogicalExpression.and(
 *     new BinaryExpression(
 *         new PropertyExpression("age", Integer.class),
 *         Operator.GT,
 *         ConstantExpression.of(18)
 *     ),
 *     new BinaryExpression(
 *         new PropertyExpression("name", String.class),
 *         Operator.EQ,
 *         ConstantExpression.of("Tom")
 *     )
 * );
 *
 * SqlResult result = SqlGenerator.generate(expr, SqlDialect.MYSQL);
 * // result.getSql()    → "age > ? AND name = ?"
 * // result.getParams() → [18, "Tom"]
 * }</pre>
 *
 * <h2>生成规则</h2>
 * <table>
 *   <tr><th>Expression</th><th>SQL</th></tr>
 *   <tr><td>EQ(name, "Tom")</td><td>name = ?</td></tr>
 *   <tr><td>GT(age, 18)</td><td>age > ?</td></tr>
 *   <tr><td>LIKE(name, "%Tom%")</td><td>name LIKE ?</td></tr>
 *   <tr><td>IN(status, [1,2,3])</td><td>status IN (?, ?, ?)</td></tr>
 *   <tr><td>AND(a, b)</td><td>(a) AND (b)</td></tr>
 *   <tr><td>OR(a, b)</td><td>(a) OR (b)</td></tr>
 *   <tr><td>NOT(a)</td><td>NOT (a)</td></tr>
 * </table>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class SqlGenerator implements ExpressionVisitor<Void> {

    /** 生成的 SQL 片段 */
    private final StringBuilder sql = new StringBuilder();

    /** 参数列表 */
    private final List<Object> params = new ArrayList<>();

    /** SQL 方言 */
    private final SqlDialect dialect;

    /** 列名映射器（可自定义 Java 属性名 → 数据库列名的映射） */
    private final ColumnMapper columnMapper;

    private SqlGenerator(SqlDialect dialect, ColumnMapper columnMapper) {
        this.dialect = Objects.requireNonNull(dialect, "dialect 不能为 null");
        this.columnMapper = Objects.requireNonNull(columnMapper, "columnMapper 不能为 null");
    }

    /**
     * 生成 SQL（使用默认驼峰转下划线映射）。
     *
     * @param expression 表达式树
     * @param dialect    SQL 方言
     * @return SqlResult
     */
    public static SqlResult generate(Expression expression, SqlDialect dialect) {
        return generate(expression, dialect, ColumnMapper.CAMEL_TO_SNAKE);
    }

    /**
     * 生成 SQL（自定义列名映射）。
     *
     * @param expression   表达式树
     * @param dialect      SQL 方言
     * @param columnMapper 列名映射器
     * @return SqlResult
     */
    public static SqlResult generate(Expression expression, SqlDialect dialect, ColumnMapper columnMapper) {
        SqlGenerator generator = new SqlGenerator(dialect, columnMapper);
        expression.accept(generator);
        return new SqlResult(generator.sql.toString(), generator.params);
    }

    // ============================================================
    // Visitor 实现
    // ============================================================

    @Override
    public Void visitProperty(PropertyExpression expr) {
        sql.append(columnMapper.mapColumn(expr.getPropertyName()));
        return null;
    }

    @Override
    public Void visitConstant(ConstantExpression expr) {
        sql.append("?");
        params.add(expr.getValue());
        return null;
    }

    @Override
    public Void visitBinary(BinaryExpression expr) {
        expr.getLeft().accept(this);
        sql.append(" ").append(expr.getOperator().getSymbol()).append(" ");
        expr.getRight().accept(this);
        return null;
    }

    @Override
    public Void visitLogical(LogicalExpression expr) {
        String op = " " + expr.getOperator() + " ";
        List<Expression> operands = expr.getOperands();

        // 多个操作数用括号包裹，保证优先级
        if (operands.size() > 2) {
            sql.append("(");
        }

        for (int i = 0; i < operands.size(); i++) {
            if (i > 0) sql.append(op);
            // 每个操作数用括号包裹
            sql.append("(");
            operands.get(i).accept(this);
            sql.append(")");
        }

        if (operands.size() > 2) {
            sql.append(")");
        }

        return null;
    }

    @Override
    public Void visitMethodCall(MethodCallExpression expr) {
        String method = expr.getMethodName();

        // 方法调用映射到 SQL
        switch (method) {
            case "equals" -> {
                expr.getTarget().accept(this);
                sql.append(" = ");
                if (!expr.getArguments().isEmpty()) {
                    expr.getArguments().get(0).accept(this);
                }
            }
            case "contains" -> {
                expr.getTarget().accept(this);
                sql.append(" LIKE ");
                if (!expr.getArguments().isEmpty()) {
                    sql.append("?");
                    Object arg = ((ConstantExpression) expr.getArguments().get(0)).getValue();
                    params.add("%" + arg + "%");
                }
            }
            case "startsWith" -> {
                expr.getTarget().accept(this);
                sql.append(" LIKE ");
                if (!expr.getArguments().isEmpty()) {
                    sql.append("?");
                    Object arg = ((ConstantExpression) expr.getArguments().get(0)).getValue();
                    params.add(arg + "%");
                }
            }
            case "endsWith" -> {
                expr.getTarget().accept(this);
                sql.append(" LIKE ");
                if (!expr.getArguments().isEmpty()) {
                    sql.append("?");
                    Object arg = ((ConstantExpression) expr.getArguments().get(0)).getValue();
                    params.add("%" + arg);
                }
            }
            default -> {
                // 其他方法调用，生成 函数名(参数) 格式
                expr.getTarget().accept(this);
                sql.append(".").append(method).append("(");
                for (int i = 0; i < expr.getArguments().size(); i++) {
                    if (i > 0) sql.append(", ");
                    expr.getArguments().get(i).accept(this);
                }
                sql.append(")");
            }
        }

        return null;
    }

    @Override
    public Void visitIn(InExpression expr) {
        expr.getProperty().accept(this);
        sql.append(" IN (");
        for (int i = 0; i < expr.getValues().size(); i++) {
            if (i > 0) sql.append(", ");
            expr.getValues().get(i).accept(this);
        }
        sql.append(")");
        return null;
    }

    @Override
    public Void visitLike(LikeExpression expr) {
        expr.getProperty().accept(this);
        sql.append(" LIKE ?");
        params.add(expr.getPattern());
        return null;
    }

    @Override
    public Void visitNot(NotExpression expr) {
        sql.append("NOT (");
        expr.getOperand().accept(this);
        sql.append(")");
        return null;
    }

    // ============================================================
    // 列名映射器
    // ============================================================

    /**
     * 列名映射器接口 — Java 属性名 → 数据库列名。
     */
    @FunctionalInterface
    public interface ColumnMapper {

        /** 默认实现：驼峰转下划线 */
        ColumnMapper CAMEL_TO_SNAKE = name -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < name.length(); i++) {
                char c = name.charAt(i);
                if (Character.isUpperCase(c)) {
                    if (i > 0) sb.append('_');
                    sb.append(Character.toLowerCase(c));
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        };

        /** 原样返回（不转换） */
        ColumnMapper IDENTITY = name -> name;

        /**
         * 将 Java 属性名映射为数据库列名。
         *
         * @param propertyName Java 属性名
         * @return 数据库列名
         */
        String mapColumn(String propertyName);
    }
}
