package com.example.demo.model;

import com.example.apt.field.*;

/**
 * Q 类 — {@link User} 的编译期元模型。
 *
 * <p><b>此文件由 lambda-expression-lab-apt 注解处理器自动生成。</b></p>
 * <p>源实体: {@link com.example.demo.model.User}</p>
 *
 * <h2>使用方式（类似 QueryDSL / MyBatis Flex）</h2>
 * <pre>{@code
 * // 简单条件
 * Expression ageExpr = QUser.user.age.gt(18);
 * // → BinaryExpression(Property(age), GT, Constant(18))
 *
 * // 组合条件
 * Expression expr = QUser.user.age.gt(18)
 *     .and(QUser.user.name.eq("Tom"));
 * // → LogicalExpression(AND, [GT(age, 18), EQ(name, "Tom")])
 *
 * // IN 查询
 * Expression inExpr = QUser.user.age.in(18, 19, 20);
 * // → InExpression(age, [18, 19, 20])
 *
 * // LIKE 查询
 * Expression likeExpr = QUser.user.name.like("%Tom%");
 * // → LikeExpression(name, "%Tom%")
 * }</pre>
 *
 * <h2>生成规则</h2>
 * <ul>
 *   <li>类名: Q + 实体类名（User → QUser）</li>
 *   <li>单例: public static final QUser user = new QUser()</li>
 *   <li>字段: 与实体类字段一一对应，类型映射如下：</li>
 *   <li>String → StringField, Integer → IntegerField, Long → LongField, Boolean → BooleanField</li>
 * </ul>
 *
 * @author lambda-expression-lab (auto-generated)
 * @since 1.0
 */
public final class QUser {

    /** 单例 — 全局唯一访问点 */
    public static final QUser user = new QUser();

    /** 主键 */
    public final LongField id = new LongField("id");

    /** 用户名 */
    public final StringField name = new StringField("name");

    /** 年龄 */
    public final IntegerField age = new IntegerField("age");

    /** 邮箱 */
    public final StringField email = new StringField("email");

    /** 是否删除（逻辑删除标志） */
    public final BooleanField deleted = new BooleanField("deleted");

    private QUser() {
        // 私有构造器，强制使用单例
    }
}
