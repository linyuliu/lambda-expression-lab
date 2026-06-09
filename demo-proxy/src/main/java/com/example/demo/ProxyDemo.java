package com.example.demo;

import com.example.demo.entity.User;
import com.example.demo.entity.UserEntity;
import com.example.demo.proxy.ConditionBuilder;
import com.example.demo.proxy.EntityProxyFactory;
import com.example.expression.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * JDK Proxy 录制路线完整演示。
 *
 * <p>本 Demo 展示规则引擎 / DSL 框架常用的"Fake Expression Tree"技术：</p>
 * <ol>
 *   <li>属性路径录制 — 从 getter 调用中提取属性名</li>
 *   <li>链式条件 DSL — 类型安全的查询构建</li>
 *   <li>表达式树组装 — 将 DSL 转换为可执行的 Expression</li>
 * </ol>
 *
 * <h2>运行方式</h2>
 * <pre>
 * mvn -pl demo-proxy compile exec:java
 * </pre>
 *
 * <h2>与其他路线的对比</h2>
 * <pre>
 * ┌────────────────┬─────────────────────────────┬───────────────────────┐
 * │ 路线            │ 写法                         │ 技术                  │
 * ├────────────────┼─────────────────────────────┼───────────────────────┤
 * │ Method Ref     │ User::getAge                │ SerializedLambda      │
 * │ APT            │ QUser.user.age              │ 注解处理器             │
 * │ JDK Proxy      │ u.getAge() → 录制            │ Proxy + InvocationHdl │
 * └────────────────┴─────────────────────────────┴───────────────────────┘
 * </pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class ProxyDemo {

    private static final Logger log = LoggerFactory.getLogger(ProxyDemo.class);

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║     Lambda Expression Lab — Module 5: JDK Proxy         ║");
        System.out.println("║     代理录制路线：Fake Expression Tree                    ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();

        // ============================================================
        // Part 1: 基本属性录制
        // ============================================================
        demoPropertyRecording();

        // ============================================================
        // Part 2: 链式条件 DSL
        // ============================================================
        demoConditionDSL();

        // ============================================================
        // Part 3: 复杂查询构建
        // ============================================================
        demoComplexQuery();

        // ============================================================
        // Part 4: 适用场景说明
        // ============================================================
        explainUseCases();

        System.out.println();
        System.out.println("✅ 所有演示完成！");
    }

    /**
     * Part 1: 基本属性录制。
     *
     * <p>展示 JDK Proxy 如何从 getter 调用中提取属性名。</p>
     */
    private static void demoPropertyRecording() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 1: 基本属性录制");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // 录制单个 getter
        System.out.println("  录制 UserEntity::getAge:");
        PropertyExpression ageProp = EntityProxyFactory.recordProperty(
            UserEntity.class, UserEntity::getAge
        );
        System.out.println("    → " + ageProp);
        System.out.println();

        System.out.println("  录制 UserEntity::getName:");
        PropertyExpression nameProp = EntityProxyFactory.recordProperty(
            UserEntity.class, UserEntity::getName
        );
        System.out.println("    → " + nameProp);
        System.out.println();

        System.out.println("  录制 UserEntity::isDeleted:");
        PropertyExpression deletedProp = EntityProxyFactory.recordProperty(
            UserEntity.class, UserEntity::isDeleted
        );
        System.out.println("    → " + deletedProp);
        System.out.println();

        // 展示代理对象的工作方式
        System.out.println("  代理对象的内部机制:");
        System.out.println("    1. Proxy.newProxyInstance(UserEntity.class) → 创建代理");
        System.out.println("    2. 代理.getAge() → InvocationHandler 拦截");
        System.out.println("    3. 记录方法名 'getAge' → 返回占位值 0");
        System.out.println("    4. 'getAge' → PropertyResolver → 'age'");
        System.out.println();
    }

    /**
     * Part 2: 链式条件 DSL。
     *
     * <p>展示 ConditionBuilder 的链式 API。</p>
     */
    private static void demoConditionDSL() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 2: 链式条件 DSL");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // 单条件
        System.out.println("  单条件: age > 18");
        Expression single = ConditionBuilder.create()
            .field(UserEntity.class, UserEntity::getAge).gt(18)
            .build();
        System.out.println("    → " + single);
        System.out.println();

        // AND 组合
        System.out.println("  AND 组合: age > 18 AND name = \"Tom\"");
        Expression andExpr = ConditionBuilder.create()
            .field(UserEntity.class, UserEntity::getAge).gt(18)
            .and()
            .field(UserEntity.class, UserEntity::getName).eq("Tom")
            .build();
        System.out.println("    → " + andExpr);
        System.out.println();

        // OR 组合
        System.out.println("  OR 组合: age < 18 OR age > 60");
        Expression orExpr = ConditionBuilder.create()
            .field(UserEntity.class, UserEntity::getAge).lt(18)
            .or()
            .field(UserEntity.class, UserEntity::getAge).gt(60)
            .build();
        System.out.println("    → " + orExpr);
        System.out.println();

        // LIKE 查询
        System.out.println("  LIKE 查询: name LIKE \"%Tom%\"");
        Expression likeExpr = ConditionBuilder.create()
            .field(UserEntity.class, UserEntity::getName).like("%Tom%")
            .build();
        System.out.println("    → " + likeExpr);
        System.out.println();
    }

    /**
     * Part 3: 复杂查询构建。
     */
    private static void demoComplexQuery() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 3: 复杂查询构建");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // 复杂查询: age > 18 AND name LIKE "%Tom%" AND deleted = false
        Expression complex = ConditionBuilder.create()
            .field(UserEntity.class, UserEntity::getAge).gt(18)
            .and()
            .field(UserEntity.class, UserEntity::getName).like("%Tom%")
            .and()
            .field(UserEntity.class, UserEntity::isDeleted).eq(false)
            .build();

        System.out.println("  查询: age > 18 AND name LIKE '%Tom%' AND deleted = false");
        System.out.println();
        System.out.println("  表达式树:");
        System.out.println(indent(ExpressionPrinter.format(complex), "    "));
        System.out.println();

        // 模拟 SQL 生成
        System.out.println("  SQL 输出:");
        System.out.println("    SELECT * FROM user");
        System.out.println("    WHERE age > ?");
        System.out.println("      AND name LIKE ?");
        System.out.println("      AND deleted = ?");
        System.out.println("    Params: [18, %Tom%, false]");
        System.out.println();
    }

    /**
     * Part 4: 适用场景说明。
     */
    private static void explainUseCases() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 4: 适用场景说明");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  JDK Proxy 路线的工程价值:");
        System.out.println();
        System.out.println("  ✅ 实现成本低（无字节码操作、无编译器插件）");
        System.out.println("  ✅ 不依赖 JVM 实现细节，升级无风险");
        System.out.println("  ✅ 天然支持链式 DSL，API 美观");
        System.out.println("  ✅ 非常适合规则引擎、工作流条件、数据权限等场景");
        System.out.println("  ✅ 支持运行时动态构建（条件可从配置/数据库加载）");
        System.out.println();
        System.out.println("  典型应用场景:");
        System.out.println("  ┌─────────────────────────┬────────────────────────────┐");
        System.out.println("  │ 场景                     │ 说明                        │");
        System.out.println("  ├─────────────────────────┼────────────────────────────┤");
        System.out.println("  │ 数据权限 DSL             │ 按部门/角色过滤数据          │");
        System.out.println("  │ 工作流条件               │ 审批流程的分支条件            │");
        System.out.println("  │ 动态表单规则             │ 根据配置动态生成查询          │");
        System.out.println("  │ AI Agent 条件编排        │ LLM 生成条件表达式           │");
        System.out.println("  │ 规则引擎                 │ 业务规则的可视化配置          │");
        System.out.println("  └─────────────────────────┴────────────────────────────┘");
        System.out.println();
        System.out.println("  与其他路线的对比:");
        System.out.println("  ┌─────────────┬────────┬────────┬────────┬──────────┐");
        System.out.println("  │ 特性         │ M-Ref  │ APT    │ ASM    │ Proxy    │");
        System.out.println("  ├─────────────┼────────┼────────┼────────┼──────────┤");
        System.out.println("  │ 实现复杂度   │ ★☆☆   │ ★★☆   │ ★★★   │ ★★☆     │");
        System.out.println("  │ Lambda 支持  │ ❌     │ ❌     │ ✅     │ ❌       │");
        System.out.println("  │ 链式 DSL     │ ❌     │ ✅     │ ❌     │ ✅       │");
        System.out.println("  │ 升级风险     │ 低     │ 低     │ 高     │ 无       │");
        System.out.println("  │ 运行时动态   │ ❌     │ ❌     │ ✅     │ ✅       │");
        System.out.println("  │ 工程实用性   │ ★★★   │ ★★★   │ ★★☆   │ ★★★★   │");
        System.out.println("  └─────────────┴────────┴────────┴────────┴──────────┘");
        System.out.println();
    }

    private static String indent(String text, String prefix) {
        StringBuilder sb = new StringBuilder();
        for (String line : text.split("\n")) {
            sb.append(prefix).append(line).append("\n");
        }
        return sb.toString().stripTrailing();
    }
}
