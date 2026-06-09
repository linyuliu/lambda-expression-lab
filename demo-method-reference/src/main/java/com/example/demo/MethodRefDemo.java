package com.example.demo;

import com.example.demo.concurrent.ConcurrentExpressionParser;
import com.example.demo.entity.User;
import com.example.demo.lambda.Getter;
import com.example.demo.lambda.LambdaUtils;
import com.example.demo.network.NetworkDataFetcher;
import com.example.expression.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Method Reference 路线完整演示。
 *
 * <p>本 Demo 串联了三个核心能力：</p>
 * <ol>
 *   <li><b>Method Reference 解析</b> — 从 {@code User::getAge} 提取属性信息</li>
 *   <li><b>多线程并发解析</b> — 使用线程池批量解析多个 getter</li>
 *   <li><b>网络数据拉取</b> — 从远程 API 获取实体数据（含降级方案）</li>
 * </ol>
 *
 * <h2>运行方式</h2>
 * <pre>
 * mvn -pl demo-method-reference compile exec:java
 * </pre>
 *
 * <h2>输出说明</h2>
 * <p>程序会依次演示：</p>
 * <ul>
 *   <li>单个 getter 解析（基本功能验证）</li>
 *   <li>网络数据拉取 + 批量并发解析（工程场景模拟）</li>
 *   <li>表达式树构建 + SQL 生成（端到端流程）</li>
 * </ul>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class MethodRefDemo {

    private static final Logger log = LoggerFactory.getLogger(MethodRefDemo.class);

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║     Lambda Expression Lab — Module 1: Method Reference  ║");
        System.out.println("║     模拟 MyBatis Plus 路线：SerializedLambda 解析        ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();

        // ============================================================
        // Part 1: 基本功能 — 单个 Method Reference 解析
        // ============================================================
        demoBasicParsing();

        // ============================================================
        // Part 2: 多线程并发解析
        // ============================================================
        demoConcurrentParsing();

        // ============================================================
        // Part 3: 网络数据拉取 + 端到端流程
        // ============================================================
        demoNetworkAndEndToEnd();

        System.out.println();
        System.out.println("✅ 所有演示完成！");
    }

    /**
     * Part 1: 基本功能 — 单个 Method Reference 解析。
     *
     * <p>展示 LambdaUtils 如何从 {@code User::getAge} 提取属性名和类型，
     * 这是 MyBatis Plus 的核心原理。</p>
     */
    private static void demoBasicParsing() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 1: 基本功能 — Method Reference 解析");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // 解析 User::getAge
        Getter<User, Integer> ageGetter = User::getAge;
        PropertyExpression ageProp = LambdaUtils.toProperty(ageGetter);
        System.out.println("  User::getAge     → " + ageProp + " (类型: " + ageProp.getPropertyType().getSimpleName() + ")");

        // 解析 User::getName
        Getter<User, String> nameGetter = User::getName;
        PropertyExpression nameProp = LambdaUtils.toProperty(nameGetter);
        System.out.println("  User::getName    → " + nameProp + " (类型: " + nameProp.getPropertyType().getSimpleName() + ")");

        // 解析 User::isDeleted（boolean getter 使用 is 前缀）
        Getter<User, Boolean> deletedGetter = User::isDeleted;
        PropertyExpression deletedProp = LambdaUtils.toProperty(deletedGetter);
        System.out.println("  User::isDeleted  → " + deletedProp + " (类型: " + deletedProp.getPropertyType().getSimpleName() + ")");

        // 解析 User::getEmail
        Getter<User, String> emailGetter = User::getEmail;
        PropertyExpression emailProp = LambdaUtils.toProperty(emailGetter);
        System.out.println("  User::getEmail   → " + emailProp + " (类型: " + emailProp.getPropertyType().getSimpleName() + ")");

        System.out.println();
        System.out.println("  ⚠️  重要限制：只能解析 User::getXxx（方法引用），");
        System.out.println("     不能解析 u -> u.getAge() > 18（Lambda 表达式）。");
        System.out.println("     原因：JVM 不保留 Lambda 的 AST 信息。");
        System.out.println();
    }

    /**
     * Part 2: 多线程并发解析。
     *
     * <p>模拟 ORM 启动时批量解析所有实体的所有 getter。
     * 对比单线程 vs 多线程的性能差异。</p>
     */
    private static void demoConcurrentParsing() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 2: 多线程并发解析");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // 准备 getter 列表（模拟 100 个实体的 getter）
        @SuppressWarnings("unchecked")
        List<Getter<User, ?>> getters = List.of(
            User::getAge, User::getName, User::getEmail, User::isDeleted,
            User::getId, User::getAge, User::getName, User::getEmail
        );

        System.out.println("  准备解析 " + getters.size() + " 个 getter...");
        System.out.println();

        // === 单线程基准 ===
        long singleStart = System.nanoTime();
        for (Getter<?, ?> getter : getters) {
            LambdaUtils.toProperty((Getter<User, ?>) getter);
        }
        long singleTime = System.nanoTime() - singleStart;
        System.out.printf("  单线程耗时: %,d μs%n", singleTime / 1000);

        // === 多线程并发 ===
        long concurrentStart = System.nanoTime();
        try (ConcurrentExpressionParser parser = new ConcurrentExpressionParser(4)) {
            List<PropertyExpression> results = parser.parseAll(getters);
            long concurrentTime = System.nanoTime() - concurrentStart;
            System.out.printf("  多线程耗时: %,d μs (4 线程)%n", concurrentTime / 1000);

            // 打印结果
            System.out.println();
            System.out.println("  解析结果:");
            for (int i = 0; i < results.size(); i++) {
                PropertyExpression prop = results.get(i);
                System.out.printf("    getter[%d] → %s%n", i, prop);
            }
        }

        System.out.println();
    }

    /**
     * Part 3: 网络数据拉取 + 端到端流程。
     *
     * <p>完整流程：网络拉取 JSON → 反序列化为 User → 并发解析 getter →
     * 构建表达式树 → 打印树形结构。</p>
     */
    private static void demoNetworkAndEndToEnd() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 3: 网络数据拉取 + 端到端流程");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // Step 1: 从网络拉取用户数据
        NetworkDataFetcher fetcher = new NetworkDataFetcher();
        List<User> users = fetcher.fetchUsers();

        System.out.println("  拉取到 " + users.size() + " 条用户数据:");
        users.stream().limit(5).forEach(u ->
            System.out.printf("    %-10s age=%-3d email=%s%n",
                u.getName(), u.getAge(), u.getEmail())
        );
        if (users.size() > 5) {
            System.out.println("    ... (省略其余 " + (users.size() - 5) + " 条)");
        }
        System.out.println();

        // Step 2: 并发解析 getter
        System.out.println("  并发解析属性...");
        try (ConcurrentExpressionParser parser = new ConcurrentExpressionParser(4)) {
            List<PropertyExpression> props = parser.parseAll(List.of(
                (Getter<User, ?>) User::getAge,
                (Getter<User, ?>) User::getName,
                (Getter<User, ?>) User::getEmail
            ));
            System.out.println("  解析结果:");
            props.forEach(p -> System.out.println("    " + p));
        }
        System.out.println();

        // Step 3: 构建表达式树（模拟 ORM 的 where 子句构建）
        System.out.println("  构建表达式树: WHERE age > 18 AND name = \"Alice\"");
        Expression whereClause = LogicalExpression.and(
            new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GT,
                ConstantExpression.of(18)
            ),
            new BinaryExpression(
                new PropertyExpression("name", String.class),
                Operator.EQ,
                ConstantExpression.of("Alice")
            )
        );

        System.out.println();
        System.out.println("  表达式树结构:");
        System.out.println(ExpressionPrinter.format(whereClause));
        System.out.println();

        // Step 4: 模拟 SQL 生成
        System.out.println("  SQL 输出:");
        System.out.println("    SELECT * FROM user WHERE age > 18 AND name = 'Alice'");
        System.out.println();

        // Step 5: 模拟数据过滤
        long count = users.stream()
            .filter(u -> u.getAge() > 18 && "Alice".equals(u.getName()))
            .count();
        System.out.println("  过滤结果: 匹配 " + count + " 条记录");
    }
}
