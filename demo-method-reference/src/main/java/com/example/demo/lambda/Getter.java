package com.example.demo.lambda;

import java.io.Serializable;

/**
 * 类型安全的 getter 函数式接口。
 *
 * <p>这是 MyBatis Plus 路线的核心抽象——通过方法引用 {@code User::getAge}
 * 获取属性信息，而不是通过字符串 "age"。</p>
 *
 * <p>关键设计：</p>
 * <ul>
 *   <li>继承 {@link Serializable} — 这是 {@code SerializedLambda} 机制的前提。
 *       不实现 Serializable，JVM 就不会生成 writeReplace 方法，
 *       也就无法在运行时提取 Lambda 的元信息。</li>
 *   <li>泛型 {@code T} — 实体类型（如 User）</li>
 *   <li>泛型 {@code R} — 属性类型（如 Integer、String）</li>
 * </ul>
 *
 * <p>使用示例：</p>
 * <pre>{@code
 * Getter<User, Integer> ageGetter = User::getAge;
 * String propertyName = LambdaUtils.propertyOf(ageGetter); // → "age"
 * }</pre>
 *
 * @param <T> 实体类型
 * @param <R> 属性类型
 * @author lambda-expression-lab
 * @since 1.0
 * @see java.lang.invoke.SerializedLambda
 */
@FunctionalInterface
public interface Getter<T, R> extends Serializable {

    /**
     * 从实体对象中获取属性值。
     *
     * @param obj 实体对象
     * @return 属性值
     */
    R get(T obj);
}
