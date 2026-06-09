package com.example.apt;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记一个类为"可表达式化实体"。
 *
 * <p>被此注解标注的类，编译期会自动生成对应的 Q 类（元模型）。
 * 例如：</p>
 * <pre>{@code
 * @ExpressionEntity
 * public class User {
 *     private String name;
 *     private Integer age;
 * }
 * }</pre>
 *
 * <p>编译期自动生成：</p>
 * <pre>{@code
 * public final class QUser {
 *     public static final QUser user = new QUser();
 *     public final StringField name = new StringField("name");
 *     public final IntegerField age = new IntegerField("age");
 * }
 * }</pre>
 *
 * <p>使用方式（类似 QueryDSL / MyBatis Flex）：</p>
 * <pre>{@code
 * Expression expr = QUser.user.age.gt(18).and(QUser.user.name.eq("Tom"));
 * }</pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 * @see com.example.apt.processor.ExpressionEntityProcessor
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.SOURCE)  // SOURCE 级别，运行时不需要
public @interface ExpressionEntity {
}
