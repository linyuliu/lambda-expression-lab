package com.example.benchmark.route;

import com.example.benchmark.expr.Expr;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 路线 4: Javac Plugin（源码 AST 解析）。
 *
 * <p>输入: Java 源码字符串 "u -> u.getAge() > 18"
 * 输出: Expr</p>
 *
 * <p>原理: javac 编译期 → AST → LambdaExpressionTree →
 * 遍历 BinaryTree / MethodInvocationTree / LiteralTree → 构建 Expr。</p>
 *
 * <p>本类用正则模拟 AST 解析的开销。
 * 真实 Javac Plugin 通过 com.sun.source.tree API 直接访问 AST 节点。</p>
 */
public final class JavacPluginRoute {

    private static final Pattern GETTER_GT = Pattern.compile(
        "\\w+\\.(get(\\w+)|is(\\w+))\\(\\)\\s*>\\s*(\\d+)");
    private static final Pattern GETTER_EQ = Pattern.compile(
        "\\w+\\.(get(\\w+)|is(\\w+))\\(\\)\\.equals\\(\"([^\"]*)\"\\)");

    /**
     * 从源码字符串解析 Lambda，产出 Expr。
     */
    public static Expr parseFromSource(String source) {
        // 尝试匹配 getter > 常量
        Matcher gtMatcher = GETTER_GT.matcher(source);
        if (gtMatcher.find()) {
            String propName = toPropertyName(gtMatcher.group(1));
            int value = Integer.parseInt(gtMatcher.group(4));
            return Expr.compare("GT", Expr.property(propName, int.class), Expr.constant(value));
        }

        // 尝试匹配 getter.equals("常量")
        Matcher eqMatcher = GETTER_EQ.matcher(source);
        if (eqMatcher.find()) {
            String propName = toPropertyName(eqMatcher.group(1));
            String value = eqMatcher.group(4);
            return Expr.compare("EQ", Expr.property(propName, String.class), Expr.constant(value));
        }

        throw new RuntimeException("无法解析: " + source);
    }

    /**
     * 完整场景: age > 18
     */
    public static Expr parseAgeGt18() {
        return parseFromSource("u -> u.getAge() > 18");
    }

    /**
     * 完整场景: age > 18 AND name = "Tom"（两次解析 + 组合）
     */
    public static Expr parseAgeGt18AndNameEq() {
        Expr age = parseFromSource("u -> u.getAge() > 18");
        Expr name = parseFromSource("u -> u.getName().equals(\"Tom\")");
        return Expr.and(age, name);
    }

    private static String toPropertyName(String methodName) {
        if (methodName.startsWith("get") && methodName.length() > 3) {
            String rest = methodName.substring(3);
            return Character.toLowerCase(rest.charAt(0)) + rest.substring(1);
        }
        if (methodName.startsWith("is") && methodName.length() > 2) {
            String rest = methodName.substring(2);
            return Character.toLowerCase(rest.charAt(0)) + rest.substring(1);
        }
        return methodName;
    }
}
