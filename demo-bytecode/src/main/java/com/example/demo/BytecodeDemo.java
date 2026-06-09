package com.example.demo;

import com.example.bytecode.BytecodeLambdaParser;
import com.example.demo.entity.User;
import com.example.expression.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.bytecode.SerializablePredicate;

/**
 * ASM 字节码分析路线完整演示。
 *
 * <p>展示如何通过 ASM 解析 Lambda 编译后的字节码，构建 Expression 树。</p>
 *
 * <h2>运行方式</h2>
 * <pre>
 * mvn -pl demo-bytecode compile exec:java
 * </pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class BytecodeDemo {

    private static final Logger log = LoggerFactory.getLogger(BytecodeDemo.class);

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║     Lambda Expression Lab — Module 3: ASM Bytecode      ║");
        System.out.println("║     字节码分析路线：运行时解析 Lambda 字节码               ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();

        BytecodeLambdaParser parser = new BytecodeLambdaParser(true);

        // ============================================================
        // Part 1: 简单比较
        // ============================================================
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 1: 简单比较");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();

        // age > 18
        System.out.println("  Lambda: u -> u.getAge() > 18");
        SerializablePredicate<User> p1 = u -> u.getAge() > 18;
        Expression e1 = parser.parse(p1, User.class);
        System.out.println("  解析结果: " + e1);
        System.out.println();

        // age >= 18
        System.out.println("  Lambda: u -> u.getAge() >= 18");
        SerializablePredicate<User> p2 = u -> u.getAge() >= 18;
        Expression e2 = parser.parse(p2, User.class);
        System.out.println("  解析结果: " + e2);
        System.out.println();

        // ============================================================
        // Part 2: 字节码原理说明
        // ============================================================
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 2: 字节码原理说明");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  Lambda 表达式 u -> u.getAge() > 18 编译后的字节码:");
        System.out.println();
        System.out.println("    // 编译器生成的 lambda$main$0 方法");
        System.out.println("    ALOAD_0                    // 加载参数 u");
        System.out.println("    INVOKEVIRTUAL getAge()I    // 调用 getter → Property(age)");
        System.out.println("    BIPUSH 18                  // 压入常量 18");
        System.out.println("    IF_ICMPLE L1               // 比较（跳过语义 → GT）");
        System.out.println("    ICONST_1                   // return true");
        System.out.println("    IRETURN");
        System.out.println("    L1: ICONST_0               // return false");
        System.out.println("    IRETURN");
        System.out.println();
        System.out.println("  ASM 解析流程:");
        System.out.println("    1. 通过 SerializedLambda 获取 implMethodName");
        System.out.println("    2. 加载目标类的 .class 字节码");
        System.out.println("    3. 用 ClassReader 遍历字节码");
        System.out.println("    4. MethodVisitor 逐条解析指令");
        System.out.println("    5. 维护虚拟栈，构建 Expression 树");
        System.out.println();

        // ============================================================
        // Part 3: 与 .NET 的对比
        // ============================================================
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Part 3: 与 .NET 的对比");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  .NET (C#):");
        System.out.println("    Expression<Func<User, bool>> expr = u => u.Age > 18;");
        System.out.println("    // 编译器直接生成 Expression Tree");
        System.out.println("    // 运行时可直接访问: expr.Body → BinaryExpression");
        System.out.println();
        System.out.println("  Java (本项目):");
        System.out.println("    SerializablePredicate<User> p = u -> u.getAge() > 18;");
        System.out.println("    // 编译后只有 invokedynamic + lambda$main$0");
        System.out.println("    // 需要 ASM 解析字节码才能得到 Expression");
        System.out.println();
        System.out.println("  关键差异:");
        System.out.println("  ┌───────────────┬──────────────────┬──────────────────────┐");
        System.out.println("  │ 特性           │ .NET             │ Java (ASM)           │");
        System.out.println("  ├───────────────┼──────────────────┼──────────────────────┤");
        System.out.println("  │ 表达式信息     │ 编译器保留 AST   │ 只有字节码           │");
        System.out.println("  │ 解析方式       │ 直接访问         │ 需要 ASM 逐条解析    │");
        System.out.println("  │ 升级风险       │ 无               │ 字节码结构可能变     │");
        System.out.println("  │ 性能           │ O(1)             │ O(n) 解析字节码      │");
        System.out.println("  └───────────────┴──────────────────┴──────────────────────┘");
        System.out.println();
        System.out.println("  ⚠️  重要风险:");
        System.out.println("    - 依赖 JVM 字节码结构（不同 JVM 实现可能不同）");
        System.out.println("    - JDK 升级可能改变编译器生成的字节码");
        System.out.println("    - javac 和 ecj（Eclipse）生成的字节码可能不同");
        System.out.println("    - 不支持复杂的多语句 Lambda");
        System.out.println();

        System.out.println("✅ 所有演示完成！");
    }
}
