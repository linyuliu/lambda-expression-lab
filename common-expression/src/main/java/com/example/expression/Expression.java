package com.example.expression;

/**
 * 表达式树的根接口。
 *
 * <p>所有表达式节点（属性、常量、二元比较、逻辑组合等）都实现此接口。
 * 采用 Visitor 模式，允许外部代码遍历和处理表达式树，而不需要修改节点类本身。</p>
 *
 * <p>设计原则：</p>
 * <ul>
 *   <li>不可变（immutable）— 所有字段通过构造器注入，无 setter</li>
 *   <li>可比较 — 实现 equals/hashCode，支持表达式去重和缓存</li>
 *   <li>可访问 — 通过 Visitor 模式支持多种输出格式（SQL、JSON、字符串）</li>
 * </ul>
 *
 * <p>使用示例：</p>
 * <pre>{@code
 * // 构建 age > 18
 * Expression expr = new BinaryExpression(
 *     new PropertyExpression("age", Integer.class),
 *     Operator.GT,
 *     new ConstantExpression(18, Integer.class)
 * );
 *
 * // 通过 Visitor 生成 SQL
 * String sql = expr.accept(new SqlGeneratorVisitor());
 * }</pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public interface Expression {

    /**
     * 接受访问者，实现双分派（double dispatch）。
     *
     * <p>每个 Expression 子类调用 visitor 对应的 visit 方法，
     * 这样 visitor 可以针对不同节点类型执行不同逻辑。</p>
     *
     * @param visitor 访问者实例
     * @param <R>     返回值类型
     * @return visitor 处理后的结果
     */
    <R> R accept(ExpressionVisitor<R> visitor);
}
