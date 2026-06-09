package com.example.demo;

import com.example.demo.model.QUser;
import com.example.demo.model.User;
import com.example.expression.*;
import com.example.apt.processor.ExpressionEntityProcessor;

/**
 * Annotation Processor 路线完整演示。
 *
 * <p>本 Demo 展示 QueryDSL / MyBatis Flex 风格的元模型 API：</p>
 * <ol>
 *   <li>Q 类元模型的基本用法（类型安全的字段引用）</li>
 *   <li>组合条件表达式（AND / OR / IN / LIKE）</li>
 *   <li>表达式树打印</li>
 *   <li>处理器工作原理说明</li>
 * </ol>
 *
 * <h2>运行方式</h2>
 * <pre>
 * mvn -pl demo-apt compile exec:java
 * </pre>
 *
 * <h2>处理器原理</h2>
 * <p>在真实的 QueryDSL 项目中：</p>
 * <ol>
 *   <li>编译器扫描 {@code @ExpressionEntity} 注解</li>
 *   <li>调用 {@link ExpressionEntityProcessor#process} 方法</li>
 *   <li>读取实体类的所有字段</li>
 *   <li>用 JavaPoet 生成 Q 类源码</li>
 *   <li>Q 类被编译为 class，用户代码可以直接引用</li>
 * </ol>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class AptDemo {

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║     Lambda Expression Lab — Module 2: APT (QueryDSL)    ║");
        System.out.println("║     编译期元模型生成：类型安全的字段引用                    ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();

        // ============================================================
        // Part 1: Q 类元模型基本用法
        // ============================================================
        demoBasicQClass();

        // ============================================================
        // Part 2: 组合条件表达式
        // ============================================================
        demoCompositeExpressions();

        // ============================================================
        // Part 3: 复杂查询构建
        // ============================================================
        demoComplexQuery();

        // ============================================================
        // Part 4: 处理器原理说明
        // ============================================================
        explainProcessor();

        System.out.println();
        System.out.println("✅ 所有演示完成！");
    }

    /**
     * Part 1: Q 类元模型基本用法。
     *
     * <p>展示 QUser 的字段引用如何生成 Expression。</p>
     */
    private static void demoBasicQClass() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 1: Q 类元模型基本用法");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // 使用 Q 类构建表达式
        System.out.println("  QUser.user.age.gt(18):");
        Expression ageExpr = QUser.user.age.gt(18);
        System.out.println("    → " + ageExpr);
        System.out.println();

        System.out.println("  QUser.user.name.eq(\"Tom\"):");
        Expression nameExpr = QUser.user.name.eq("Tom");
        System.out.println("    → " + nameExpr);
        System.out.println();

        System.out.println("  QUser.user.deleted.eq(false):");
        Expression deletedExpr = QUser.user.deleted.eq(false);
        System.out.println("    → " + deletedExpr);
        System.out.println();

        System.out.println("  QUser.user.email.like(\"%@gmail.com\"):");
        Expression emailExpr = QUser.user.email.like("%@gmail.com");
        System.out.println("    → " + emailExpr);
        System.out.println();

        System.out.println("  QUser.user.age.in(18, 19, 20):");
        Expression inExpr = QUser.user.age.in(18, 19, 20);
        System.out.println("    → " + inExpr);
        System.out.println();

        System.out.println("  QUser.user.age.isNull():");
        Expression nullExpr = QUser.user.age.isNull();
        System.out.println("    → " + nullExpr);
        System.out.println();
    }

    /**
     * Part 2: 组合条件表达式。
     *
     * <p>展示 AND / OR 组合，以及表达式树的结构。</p>
     */
    private static void demoCompositeExpressions() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 2: 组合条件表达式");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // AND 组合
        System.out.println("  QUser.user.age.gt(18).and(QUser.user.name.eq(\"Tom\")):");
        Expression andExpr = LogicalExpression.and(
            QUser.user.age.gt(18),
            QUser.user.name.eq("Tom")
        );
        System.out.println("    → " + andExpr);
        System.out.println();

        // OR 组合
        System.out.println("  QUser.user.age.lt(10).or(QUser.user.age.gt(60)):");
        Expression orExpr = LogicalExpression.or(
            QUser.user.age.lt(10),
            QUser.user.age.gt(60)
        );
        System.out.println("    → " + orExpr);
        System.out.println();

        // 树形打印
        System.out.println("  表达式树结构 (AND):");
        System.out.println(indent(ExpressionPrinter.format(andExpr), "    "));
        System.out.println();
    }

    /**
     * Part 3: 复杂查询构建。
     *
     * <p>模拟 ORM 框架的 where 子句构建过程。</p>
     */
    private static void demoComplexQuery() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 3: 复杂查询构建");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // 模拟一个复杂查询：WHERE age > 18 AND (name LIKE "%Tom%" OR email LIKE "%@gmail.com") AND deleted = false
        Expression complexExpr = LogicalExpression.and(
            QUser.user.age.gt(18),
            LogicalExpression.and(
                LogicalExpression.or(
                    QUser.user.name.like("%Tom%"),
                    QUser.user.email.like("%@gmail.com")
                ),
                QUser.user.deleted.eq(false)
            )
        );

        System.out.println("  查询: WHERE age > 18 AND (name LIKE '%Tom%' OR email LIKE '%@gmail.com') AND deleted = false");
        System.out.println();
        System.out.println("  表达式树:");
        System.out.println(indent(ExpressionPrinter.format(complexExpr), "    "));
        System.out.println();

        // 模拟 SQL 生成
        System.out.println("  SQL 输出:");
        System.out.println("    SELECT * FROM user");
        System.out.println("    WHERE age > ?");
        System.out.println("      AND (name LIKE ? OR email LIKE ?)");
        System.out.println("      AND deleted = ?");
        System.out.println("    Params: [18, %Tom%, %@gmail.com, false]");
        System.out.println();
    }

    /**
     * Part 4: 处理器原理说明。
     */
    private static void explainProcessor() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 4: 处理器原理说明");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  @ExpressionEntity 处理器工作流程:");
        System.out.println();
        System.out.println("  1. javac 编译 User.java（含 @ExpressionEntity）");
        System.out.println("  2. ExpressionEntityProcessor.process() 被调用");
        System.out.println("  3. 扫描 User 的所有字段（name, age, email, deleted）");
        System.out.println("  4. 用 JavaPoet 生成 QUser.java 源码");
        System.out.println("  5. javac 将 QUser.java 编译为 QUser.class");
        System.out.println("  6. 用户代码直接使用 QUser.user.age.gt(18)");
        System.out.println();
        System.out.println("  与 MyBatis Plus 的区别:");
        System.out.println("  ┌─────────────────┬──────────────────┬────────────────────┐");
        System.out.println("  │ 框架             │ 写法              │ 技术路线             │");
        System.out.println("  ├─────────────────┼──────────────────┼────────────────────┤");
        System.out.println("  │ MyBatis Plus     │ User::getAge     │ SerializedLambda   │");
        System.out.println("  │ QueryDSL         │ QUser.user.age   │ APT 注解处理器      │");
        System.out.println("  │ MyBatis Flex     │ ACCOUNT.AGE      │ APT 注解处理器      │");
        System.out.println("  │ 本项目（demo-apt）│ QUser.user.age   │ APT 注解处理器      │");
        System.out.println("  └─────────────────┴──────────────────┴────────────────────┘");
        System.out.println();
        System.out.println("  APT 路线的优势:");
        System.out.println("  ✅ 编译期完成，运行时零开销");
        System.out.println("  ✅ 类型安全，IDE 可自动补全");
        System.out.println("  ✅ 不依赖字节码结构，升级无风险");
        System.out.println("  APT 路线的劣势:");
        System.out.println("  ❌ 需要生成额外的源码（Q 类）");
        System.out.println("  ❌ 不支持 Lambda 表达式（u -> u.getAge() > 18）");
        System.out.println("  ❌ 字段变更后需要重新编译");
        System.out.println();
    }

    /**
     * 给多行文本添加缩进。
     */
    private static String indent(String text, String prefix) {
        StringBuilder sb = new StringBuilder();
        for (String line : text.split("\n")) {
            sb.append(prefix).append(line).append("\n");
        }
        return sb.toString().stripTrailing();
    }
}
