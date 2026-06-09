package com.example.demo.proxy;

import com.example.expression.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 条件构建器 — 通过链式 DSL 构建 Expression 树。
 *
 * <p>这是 JDK Proxy 路线的核心优势：提供一个类型安全、链式调用的 DSL，
 * 让业务开发者用自然的 Java 语法编写条件，而不需要学习新的查询语言。</p>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 构建: WHERE age > 18 AND name = "Tom"
 * Expression expr = ConditionBuilder.create()
 *     .field(UserEntity.class, UserEntity::getAge).gt(18)
 *     .and()
 *     .field(UserEntity.class, UserEntity::getName).eq("Tom")
 *     .build();
 *
 * // 或者使用静态工厂方法
 * Expression expr = DSL.where(UserEntity.class, u -> u
 *     .field(UserEntity::getAge).gt(18)
 *     .and().field(UserEntity::getName).eq("Tom")
 * );
 * }</pre>
 *
 * <h2>设计要点</h2>
 * <ul>
 *   <li>每个 {@code .field()} 调用启动一个新的属性录制</li>
 *   <li>每个比较方法（gt/eq/lt...）生成一个 Expression 并加入列表</li>
 *   <li>{@code .and()} / {@code .or()} 标记下一个条件的逻辑运算符</li>
 *   <li>{@code .build()} 将所有条件组装为 LogicalExpression</li>
 * </ul>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class ConditionBuilder {

    /** 已收集的条件列表（每个条件附带其前面的运算符） */
    private final List<ConditionEntry> entries = new ArrayList<>();

    /** 当前等待的逻辑运算符 */
    private LogicalOperator pendingOperator = LogicalOperator.AND;

    private ConditionBuilder() {}

    /**
     * 创建空的条件构建器。
     */
    public static ConditionBuilder create() {
        return new ConditionBuilder();
    }

    /**
     * 添加字段条件 — 通过 JDK Proxy 录制属性路径。
     *
     * @param entityClass 实体接口
     * @param recorder    录制 Lambda
     * @param <T>         接口类型
     * @return FieldStep（链式调用比较方法）
     */
    public <T> FieldStep field(Class<T> entityClass, EntityProxyFactory.PropertyRecorder<T> recorder) {
        // 录制属性路径
        EntityProxyFactory.startRecording();
        T proxy = EntityProxyFactory.create(entityClass);
        recorder.record(proxy);
        List<String> path = EntityProxyFactory.stopRecording();

        if (path == null || path.isEmpty()) {
            throw new IllegalStateException("录制失败：没有 getter 调用");
        }

        String propertyName = EntityProxyFactory.resolvePropertyName(path.get(0));
        return new FieldStep(this, propertyName);
    }

    /**
     * 标记下一个条件使用 AND 连接。
     */
    public ConditionBuilder and() {
        this.pendingOperator = LogicalOperator.AND;
        return this;
    }

    /**
     * 标记下一个条件使用 OR 连接。
     */
    public ConditionBuilder or() {
        this.pendingOperator = LogicalOperator.OR;
        return this;
    }

    /**
     * 向条件列表添加一个表达式。
     */
    void addCondition(Expression expr) {
        entries.add(new ConditionEntry(pendingOperator, expr));
        // 添加后重置为 AND（默认）
        pendingOperator = LogicalOperator.AND;
    }

    /**
     * 构建最终的 Expression。
     *
     * <p>如果只有一个条件，直接返回；多个条件用 AND/OR 组合。</p>
     *
     * @return Expression 树
     */
    public Expression build() {
        if (entries.isEmpty()) {
            throw new IllegalStateException("没有任何条件");
        }
        if (entries.size() == 1) {
            return entries.get(0).expr;
        }

        // 按运算符分组：连续的 AND 合并为一个 LogicalExpression，OR 单独处理
        // 简化实现：直接按顺序组装
        Expression result = entries.get(0).expr;
        for (int i = 1; i < entries.size(); i++) {
            ConditionEntry entry = entries.get(i);
            if (entry.operator == LogicalOperator.OR) {
                result = LogicalExpression.or(result, entry.expr);
            } else {
                result = LogicalExpression.and(result, entry.expr);
            }
        }
        return result;
    }

    /**
     * 条目：运算符 + 表达式。
     */
    private record ConditionEntry(LogicalOperator operator, Expression expr) {}

    /**
     * 字段步骤 — 提供比较方法。
     */
    public static class FieldStep {

        private final ConditionBuilder builder;
        private final String propertyName;

        FieldStep(ConditionBuilder builder, String propertyName) {
            this.builder = builder;
            this.propertyName = propertyName;
        }

        public <T> ConditionBuilder gt(T value) {
            builder.addCondition(new BinaryExpression(
                new PropertyExpression(propertyName, value.getClass()),
                Operator.GT,
                new ConstantExpression(value, value.getClass())
            ));
            return builder;
        }

        public <T> ConditionBuilder lt(T value) {
            builder.addCondition(new BinaryExpression(
                new PropertyExpression(propertyName, value.getClass()),
                Operator.LT,
                new ConstantExpression(value, value.getClass())
            ));
            return builder;
        }

        public <T> ConditionBuilder eq(T value) {
            builder.addCondition(new BinaryExpression(
                new PropertyExpression(propertyName, value.getClass()),
                Operator.EQ,
                new ConstantExpression(value, value.getClass())
            ));
            return builder;
        }

        public <T> ConditionBuilder ne(T value) {
            builder.addCondition(new BinaryExpression(
                new PropertyExpression(propertyName, value.getClass()),
                Operator.NE,
                new ConstantExpression(value, value.getClass())
            ));
            return builder;
        }

        public <T> ConditionBuilder ge(T value) {
            builder.addCondition(new BinaryExpression(
                new PropertyExpression(propertyName, value.getClass()),
                Operator.GE,
                new ConstantExpression(value, value.getClass())
            ));
            return builder;
        }

        public <T> ConditionBuilder le(T value) {
            builder.addCondition(new BinaryExpression(
                new PropertyExpression(propertyName, value.getClass()),
                Operator.LE,
                new ConstantExpression(value, value.getClass())
            ));
            return builder;
        }

        public ConditionBuilder like(String pattern) {
            builder.addCondition(new LikeExpression(
                new PropertyExpression(propertyName, String.class),
                pattern
            ));
            return builder;
        }

        @SafeVarargs
        public final <T> ConditionBuilder in(T... values) {
            List<Expression> exprs = new ArrayList<>(values.length);
            for (T v : values) {
                exprs.add(new ConstantExpression(v, v.getClass()));
            }
            builder.addCondition(new InExpression(
                new PropertyExpression(propertyName, values.getClass().getComponentType()),
                exprs
            ));
            return builder;
        }
    }
}
