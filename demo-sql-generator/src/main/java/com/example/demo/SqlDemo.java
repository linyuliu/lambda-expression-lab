package com.example.demo;

import com.example.expression.*;
import com.example.sql.SqlDialect;
import com.example.sql.SqlGenerator;
import com.example.sql.SqlResult;

/**
 * SQL 生成器完整演示。
 *
 * <p>展示如何将 Expression 树转换为参数化 SQL WHERE 子句。</p>
 *
 * <h2>运行方式</h2>
 * <pre>
 * mvn -pl demo-sql-generator compile exec:java
 * </pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class SqlDemo {

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║     Lambda Expression Lab — SQL Generator                ║");
        System.out.println("║     Expression → 参数化 SQL WHERE 子句                   ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();

        // ============================================================
        // Part 1: 简单比较
        // ============================================================
        demoSimpleComparison();

        // ============================================================
        // Part 2: 组合条件
        // ============================================================
        demoCompositeConditions();

        // ============================================================
        // Part 3: 特殊查询
        // ============================================================
        demoSpecialQueries();

        // ============================================================
        // Part 4: MySQL vs PostgreSQL 对比
        // ============================================================
        demoDialectComparison();

        System.out.println();
        System.out.println("✅ 所有演示完成！");
    }

    private static void demoSimpleComparison() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 1: 简单比较");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // age > 18
        Expression ageExpr = new BinaryExpression(
            new PropertyExpression("age", Integer.class),
            Operator.GT,
            ConstantExpression.of(18)
        );
        SqlResult r1 = SqlGenerator.generate(ageExpr, SqlDialect.MYSQL);
        System.out.println("  age > 18:");
        System.out.println("    SQL:   " + r1.getSql());
        System.out.println("    Params: " + r1.getParams());
        System.out.println();

        // name = "Tom"
        Expression nameExpr = new BinaryExpression(
            new PropertyExpression("name", String.class),
            Operator.EQ,
            ConstantExpression.of("Tom")
        );
        SqlResult r2 = SqlGenerator.generate(nameExpr, SqlDialect.MYSQL);
        System.out.println("  name = \"Tom\":");
        System.out.println("    SQL:   " + r2.getSql());
        System.out.println("    Params: " + r2.getParams());
        System.out.println();
    }

    private static void demoCompositeConditions() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 2: 组合条件");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // age > 18 AND name = "Tom"
        Expression andExpr = LogicalExpression.and(
            new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GT,
                ConstantExpression.of(18)
            ),
            new BinaryExpression(
                new PropertyExpression("name", String.class),
                Operator.EQ,
                ConstantExpression.of("Tom")
            )
        );
        SqlResult r = SqlGenerator.generate(andExpr, SqlDialect.MYSQL);
        System.out.println("  age > 18 AND name = \"Tom\":");
        System.out.println("    SQL:   " + r.getSql());
        System.out.println("    Params: " + r.getParams());
        System.out.println();
        System.out.println("    完整查询:");
        System.out.println("    SELECT * FROM user " + r.toWhereClause());
        System.out.println();
    }

    private static void demoSpecialQueries() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 3: 特殊查询");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // IN 查询
        Expression inExpr = new InExpression(
            new PropertyExpression("status", Integer.class),
            java.util.List.of(
                ConstantExpression.of(1),
                ConstantExpression.of(2),
                ConstantExpression.of(3)
            )
        );
        SqlResult r1 = SqlGenerator.generate(inExpr, SqlDialect.MYSQL);
        System.out.println("  status IN (1, 2, 3):");
        System.out.println("    SQL:   " + r1.getSql());
        System.out.println("    Params: " + r1.getParams());
        System.out.println();

        // LIKE 查询
        Expression likeExpr = new LikeExpression(
            new PropertyExpression("name", String.class),
            "%Tom%"
        );
        SqlResult r2 = SqlGenerator.generate(likeExpr, SqlDialect.MYSQL);
        System.out.println("  name LIKE \"%Tom%\":");
        System.out.println("    SQL:   " + r2.getSql());
        System.out.println("    Params: " + r2.getParams());
        System.out.println();

        // NOT 查询
        Expression notExpr = new NotExpression(
            new PropertyExpression("deleted", Boolean.class)
        );
        SqlResult r3 = SqlGenerator.generate(notExpr, SqlDialect.MYSQL);
        System.out.println("  NOT deleted:");
        System.out.println("    SQL:   " + r3.getSql());
        System.out.println("    Params: " + r3.getParams());
        System.out.println();
    }

    private static void demoDialectComparison() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 4: MySQL vs PostgreSQL 对比");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        Expression expr = LogicalExpression.and(
            new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GT,
                ConstantExpression.of(18)
            ),
            new LikeExpression(
                new PropertyExpression("name", String.class),
                "%Tom%"
            )
        );

        SqlResult mysql = SqlGenerator.generate(expr, SqlDialect.MYSQL);
        SqlResult pg = SqlGenerator.generate(expr, SqlDialect.POSTGRESQL);

        System.out.println("  表达式: age > 18 AND name LIKE \"%Tom%\"");
        System.out.println();
        System.out.println("  MySQL:");
        System.out.println("    SQL: " + mysql.getSql());
        System.out.println("    Params: " + mysql.getParams());
        System.out.println();
        System.out.println("  PostgreSQL:");
        System.out.println("    SQL: " + pg.getSql());
        System.out.println("    Params: " + pg.getParams());
        System.out.println();

        System.out.println("  列名映射（驼峰 → 下划线）:");
        System.out.println("    Java: userName → DB: " + SqlGenerator.ColumnMapper.CAMEL_TO_SNAKE.mapColumn("userName"));
        System.out.println("    Java: createdAt → DB: " + SqlGenerator.ColumnMapper.CAMEL_TO_SNAKE.mapColumn("createdAt"));
        System.out.println("    Java: age → DB: " + SqlGenerator.ColumnMapper.CAMEL_TO_SNAKE.mapColumn("age"));
        System.out.println();
    }
}
