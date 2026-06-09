package com.example.demo;

import com.example.expression.*;
import com.example.plugin.LambdaAstParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Javac Plugin 路线完整演示。
 *
 * <p>展示如何使用 javac 编译器 API 直接解析 Java 源码中的 Lambda AST。</p>
 *
 * <h2>运行方式</h2>
 * <pre>
 * mvn -pl demo-javac-plugin compile exec:java
 * </pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class PluginDemo {

    private static final Logger log = LoggerFactory.getLogger(PluginDemo.class);

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║     Lambda Expression Lab — Module 4: Javac Plugin      ║");
        System.out.println("║     AST 解析路线：编译期直接访问 Lambda 源码 AST           ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();

        // ============================================================
        // Part 1: 简单比较
        // ============================================================
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 1: 源码 AST 解析");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // age > 18
        String source1 = """
            import java.util.function.Predicate;
            class Demo {
                Predicate<Object> p = u -> ((User)u).getAge() > 18;
            }
            class User { public Integer getAge() { return 0; } }
            """;
        System.out.println("  源码: u -> u.getAge() > 18");
        try {
            Expression e1 = LambdaAstParser.parseLambdaFromSource(source1);
            System.out.println("  解析结果: " + e1);
        } catch (Exception e) {
            System.out.println("  解析失败（预期行为）: " + e.getMessage());
        }
        System.out.println();

        // name.equals("Tom")
        String source2 = """
            import java.util.function.Predicate;
            class Demo {
                Predicate<Object> p = u -> ((User)u).getName().equals("Tom");
            }
            class User { public String getName() { return ""; } }
            """;
        System.out.println("  源码: u -> u.getName().equals(\"Tom\")");
        try {
            Expression e2 = LambdaAstParser.parseLambdaFromSource(source2);
            System.out.println("  解析结果: " + e2);
        } catch (Exception e) {
            System.out.println("  解析失败（预期行为）: " + e.getMessage());
        }
        System.out.println();

        // ============================================================
        // Part 2: 原理说明
        // ============================================================
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 2: Javac Plugin 原理");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  Java 编译器（javac）的编译流程:");
        System.out.println();
        System.out.println("    源码 (.java)");
        System.out.println("      ↓ javac parser");
        System.out.println("    AST (抽象语法树)");
        System.out.println("      ↓ javac analyzer");
        System.out.println("    类型检查 + 语义分析");
        System.out.println("      ↓ javac code gen");
        System.out.println("    字节码 (.class)");
        System.out.println();
        System.out.println("  Javac Plugin 可以在 AST 阶段拦截:");
        System.out.println();
        System.out.println("    LambdaExpressionTree  →  Lambda 表达式节点");
        System.out.println("    BinaryTree            →  二元运算（>, <, == 等）");
        System.out.println("    MethodInvocationTree  →  方法调用（equals, contains 等）");
        System.out.println("    LiteralTree           →  常量（18, \"Tom\" 等）");
        System.out.println("    MemberSelectTree      →  属性访问（u.getAge 等）");
        System.out.println();

        // ============================================================
        // Part 3: 与 .NET 的对比
        // ============================================================
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 3: 为什么这是最接近 C# 的方案");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  C# 的 Expression Tree:");
        System.out.println("    Expression<Func<User, bool>> expr = u => u.Age > 18;");
        System.out.println("    // 编译器直接生成 Expression Tree 对象");
        System.out.println("    // 运行时可直接访问: expr.Body → BinaryExpression");
        System.out.println();
        System.out.println("  Java 的 Javac Plugin:");
        System.out.println("    // Javac Plugin 在编译期拦截 LambdaExpressionTree");
        System.out.println("    // 直接访问源码 AST（不是字节码）");
        System.out.println("    // 可以获取完整的源码信息（类型、位置等）");
        System.out.println();
        System.out.println("  关键优势:");
        System.out.println("    ✅ 直接访问源码 AST，与 C# Expression Tree 本质相同");
        System.out.println("    ✅ 不依赖字节码结构，升级安全");
        System.out.println("    ✅ 可以获取完整的源码信息（注释、位置等）");
        System.out.println("    ✅ 支持所有 Java 语法（Lambda、方法引用、流式 API 等）");
        System.out.println();
        System.out.println("  关键劣势:");
        System.out.println("    ❌ 需要访问 javac 内部 API（com.sun.source.tree）");
        System.out.println("    ❌ JDK 升级需要 --add-exports 配置");
        System.out.println("    ❌ 实现复杂度最高");
        System.out.println("    ❌ 只在编译期有效，运行时动态构建不可用");
        System.out.println();

        // ============================================================
        // Part 4: 五条路线总结
        // ============================================================
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 4: 五条技术路线总结");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  ┌─────────────────┬──────────────────┬────────┬──────────┐");
        System.out.println("  │ 路线             │ 代表框架          │ 复杂度  │ Lambda支持│");
        System.out.println("  ├─────────────────┼──────────────────┼────────┼──────────┤");
        System.out.println("  │ Method Reference │ MyBatis Plus     │ ★☆☆   │ ❌       │");
        System.out.println("  │ APT              │ QueryDSL         │ ★★☆   │ ❌       │");
        System.out.println("  │ ASM Bytecode     │ 通用             │ ★★★   │ ✅       │");
        System.out.println("  │ Javac Plugin     │ Drink            │ ★★★★  │ ✅       │");
        System.out.println("  │ JDK Proxy        │ 规则引擎         │ ★★☆   │ ❌       │");
        System.out.println("  └─────────────────┴──────────────────┴────────┴──────────┘");
        System.out.println();
        System.out.println("✅ 所有演示完成！");
    }
}
