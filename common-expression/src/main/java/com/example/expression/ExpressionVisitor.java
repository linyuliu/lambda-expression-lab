package com.example.expression;

/**
 * 表达式访问者接口（Visitor 模式）。
 *
 * <p>为每种 Expression 子类定义对应的 visit 方法。
 * 新增 Expression 子类时，需要在此接口中添加对应的 visit 方法，
 * 否则编译报错——这是 Visitor 模式的优势：强制处理所有节点类型。</p>
 *
 * <p>典型实现：</p>
 * <ul>
 *   <li>{@code SqlGeneratorVisitor} — 生成 SQL WHERE 子句</li>
 *   <li>{@code JsonSerializerVisitor} — 序列化为 JSON</li>
 *   <li>{@code PrettyPrintVisitor} — 人类可读的树形格式</li>
 * </ul>
 *
 * @param <R> 访问者的返回值类型
 * @author lambda-expression-lab
 * @since 1.0
 */
public interface ExpressionVisitor<R> {

    /**
     * 访问属性表达式。
     * 例如：{@code user.getAge()} → PropertyExpression("age")
     */
    R visitProperty(PropertyExpression expr);

    /**
     * 访问常量表达式。
     * 例如：{@code 18}、{@code "Tom"}
     */
    R visitConstant(ConstantExpression expr);

    /**
     * 访问二元比较表达式。
     * 例如：{@code age > 18}、{@code name = "Tom"}
     */
    R visitBinary(BinaryExpression expr);

    /**
     * 访问逻辑组合表达式。
     * 例如：{@code age > 18 AND name = "Tom"}
     */
    R visitLogical(LogicalExpression expr);

    /**
     * 访问方法调用表达式。
     * 例如：{@code name.equals("Tom")}、{@code name.contains("om")}
     */
    R visitMethodCall(MethodCallExpression expr);

    /**
     * 访问 IN 表达式。
     * 例如：{@code status IN (1, 2, 3)}
     */
    R visitIn(InExpression expr);

    /**
     * 访问 LIKE 表达式。
     * 例如：{@code name LIKE "%Tom%"}
     */
    R visitLike(LikeExpression expr);

    /**
     * 访问 NOT 表达式。
     * 例如：{@code NOT deleted}
     */
    R visitNot(NotExpression expr);
}
