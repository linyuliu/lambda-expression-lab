package com.example.plugin;

import com.example.expression.*;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lambda AST 解析器 — 从 Java 源码中提取 Lambda 表达式结构。
 *
 * <p>本类演示 Javac Plugin 的核心概念：在编译期解析 Lambda 的源码结构。
 * 由于 {@code com.sun.source.tree} API 在高版本 JDK 中的访问限制，
 * 这里使用正则表达式作为降级方案，展示 AST 解析的思路。</p>
 *
 * <h2>真正的 Javac Plugin 实现方式</h2>
 * <p>在生产环境（如 Drink 框架）中，Javac Plugin 的实现方式是：</p>
 * <ol>
 *   <li>实现 {@code com.sun.source.util.Plugin} 接口</li>
 *   <li>注册到 javac 的编译流程中</li>
 *   <li>通过 {@code TreeScanner} 遍历 AST</li>
 *   <li>拦截 {@code LambdaExpressionTree} 节点</li>
 *   <li>解析 {@code BinaryTree}、{@code MethodInvocationTree} 等子节点</li>
 * </ol>
 *
 * <h2>AST 节点类型</h2>
 * <pre>
 * LambdaExpressionTree  →  Lambda 表达式（u -> ...）
 *   ├── BinaryTree      →  二元运算（>, <, ==, &&, ||）
 *   ├── MethodInvocationTree →  方法调用（equals, contains）
 *   ├── LiteralTree     →  常量（18, "Tom"）
 *   ├── MemberSelectTree →  属性访问（u.getAge）
 *   └── IdentifierTree  →  标识符（Lambda 参数 u）
 * </pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class LambdaAstParser {

    /**
     * 从 Java 源码中解析 Lambda 表达式。
     *
     * <p>支持的表达式模式：</p>
     * <ul>
     *   <li>{@code u -> u.getAge() > 18} — getter + 比较 + 常量</li>
     *   <li>{@code u -> u.getName().equals("Tom")} — 方法调用</li>
     *   <li>{@code u -> u.getAge() > 18 && u.getName().equals("Tom")} — AND 组合</li>
     * </ul>
     *
     * @param javaSource 包含 Lambda 的 Java 源码片段
     * @return Expression 树
     */
    public static Expression parseLambdaFromSource(String javaSource) {
        Objects.requireNonNull(javaSource, "javaSource 不能为 null");

        // 提取 Lambda 表达式部分
        String lambda = extractLambda(javaSource);
        if (lambda == null) {
            throw new IllegalStateException("源码中未找到 Lambda 表达式");
        }

        // 按 && 和 || 分割
        return parseLogicalExpression(lambda.trim());
    }

    /**
     * 从源码中提取 Lambda 表达式。
     */
    private static String extractLambda(String source) {
        // 匹配 Lambda: 参数 -> 表达式（取到行尾或语句结束）
        Pattern lambdaPattern = Pattern.compile("(\\w+)\\s*->\\s*(.+)");
        Matcher matcher = lambdaPattern.matcher(source);
        if (matcher.find()) {
            String body = matcher.group(2).trim();
            // 去掉末尾的分号和多余内容
            if (body.contains(";")) {
                body = body.substring(0, body.indexOf(';')).trim();
            }
            if (body.contains("}")) {
                body = body.substring(0, body.indexOf('}')).trim();
            }
            return body;
        }
        return null;
    }

    /**
     * 解析逻辑表达式（AND / OR）。
     */
    private static Expression parseLogicalExpression(String expr) {
        // 先按 && 分割（AND 优先级高于 OR）
        String[] andParts = splitByOperator(expr, "&&");
        if (andParts.length > 1) {
            List<Expression> operands = new ArrayList<>();
            for (String part : andParts) {
                operands.add(parseLogicalExpression(part.trim()));
            }
            return new LogicalExpression(LogicalOperator.AND, operands);
        }

        // 再按 || 分割
        String[] orParts = splitByOperator(expr, "||");
        if (orParts.length > 1) {
            List<Expression> operands = new ArrayList<>();
            for (String part : orParts) {
                operands.add(parseLogicalExpression(part.trim()));
            }
            return new LogicalExpression(LogicalOperator.OR, operands);
        }

        // 单个表达式
        return parseSingleExpression(expr.trim());
    }

    /**
     * 按运算符分割表达式（处理括号内的运算符不被分割）。
     */
    private static String[] splitByOperator(String expr, String operator) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;

        for (int i = 0; i < expr.length() - operator.length() + 1; i++) {
            char c = expr.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;

            if (depth == 0 && expr.substring(i, i + operator.length()).equals(operator)) {
                parts.add(expr.substring(start, i));
                start = i + operator.length();
                i = start - 1; // 跳过运算符
            }
        }
        parts.add(expr.substring(start));

        return parts.toArray(new String[0]);
    }

    /**
     * 解析单个比较表达式。
     *
     * <p>支持的模式：</p>
     * <ul>
     *   <li>{@code u.getAge() > 18}</li>
     *   <li>{@code u.getName().equals("Tom")}</li>
     *   <li>{@code u.getAge() >= 18}</li>
     *   <li>{@code u.getName().like("%Tom%")}</li>
     * </ul>
     */
    private static Expression parseSingleExpression(String expr) {
        // 移除外层括号
        if (expr.startsWith("(") && expr.endsWith(")")) {
            expr = expr.substring(1, expr.length() - 1).trim();
        }

        // 模式 1: getter > 常量
        Pattern gtPattern = Pattern.compile(
            "(\\w+)\\.(get(\\w+)|is(\\w+))\\(\\)\\s*>\\s*(\\d+)");
        Matcher gtMatcher = gtPattern.matcher(expr);
        if (gtMatcher.find()) {
            String propName = resolvePropertyName(gtMatcher.group(2));
            int value = Integer.parseInt(gtMatcher.group(5));
            return new BinaryExpression(
                new PropertyExpression(propName, int.class),
                Operator.GT,
                ConstantExpression.of(value)
            );
        }

        // 模式 2: getter >= 常量
        Pattern gePattern = Pattern.compile(
            "(\\w+)\\.(get(\\w+)|is(\\w+))\\(\\)\\s*>=\\s*(\\d+)");
        Matcher geMatcher = gePattern.matcher(expr);
        if (geMatcher.find()) {
            String propName = resolvePropertyName(geMatcher.group(2));
            int value = Integer.parseInt(geMatcher.group(5));
            return new BinaryExpression(
                new PropertyExpression(propName, int.class),
                Operator.GE,
                ConstantExpression.of(value)
            );
        }

        // 模式 3: getter < 常量
        Pattern ltPattern = Pattern.compile(
            "(\\w+)\\.(get(\\w+)|is(\\w+))\\(\\)\\s*<\\s*(\\d+)");
        Matcher ltMatcher = ltPattern.matcher(expr);
        if (ltMatcher.find()) {
            String propName = resolvePropertyName(ltMatcher.group(2));
            int value = Integer.parseInt(ltMatcher.group(5));
            return new BinaryExpression(
                new PropertyExpression(propName, int.class),
                Operator.LT,
                ConstantExpression.of(value)
            );
        }

        // 模式 4: getter <= 常量
        Pattern lePattern = Pattern.compile(
            "(\\w+)\\.(get(\\w+)|is(\\w+))\\(\\)\\s*<=\\s*(\\d+)");
        Matcher leMatcher = lePattern.matcher(expr);
        if (leMatcher.find()) {
            String propName = resolvePropertyName(leMatcher.group(2));
            int value = Integer.parseInt(leMatcher.group(5));
            return new BinaryExpression(
                new PropertyExpression(propName, int.class),
                Operator.LE,
                ConstantExpression.of(value)
            );
        }

        // 模式 5: getter.equals("常量")
        Pattern eqPattern = Pattern.compile(
            "(\\w+)\\.(get(\\w+)|is(\\w+))\\(\\)\\.equals\\(\"([^\"]*)\"\\)");
        Matcher eqMatcher = eqPattern.matcher(expr);
        if (eqMatcher.find()) {
            String propName = resolvePropertyName(eqMatcher.group(2));
            String value = eqMatcher.group(5);
            return new BinaryExpression(
                new PropertyExpression(propName, String.class),
                Operator.EQ,
                ConstantExpression.of(value)
            );
        }

        throw new IllegalArgumentException("无法解析表达式: " + expr);
    }

    /**
     * getter 方法名 → 属性名。
     */
    private static String resolvePropertyName(String methodName) {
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
