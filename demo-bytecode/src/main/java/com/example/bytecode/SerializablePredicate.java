package com.example.bytecode;

import java.io.Serializable;
import java.util.function.Predicate;

/**
 * 可序列化的 Predicate — 用于提取 SerializedLambda。
 *
 * <p>JDK 的 {@link Predicate} 不继承 {@link Serializable}，
 * 导致 Lambda 编译后没有 {@code writeReplace} 方法，
 * 无法提取 {@link java.lang.invoke.SerializedLambda}。</p>
 *
 * <p>此接口同时继承两者，使得 Lambda 编译器会生成
 * {@code writeReplace} 方法，从而可以提取字节码信息。</p>
 *
 * <p>这是 MyBatis Plus 路线的核心技巧——
 * 他们的 {@code Getter<T,R> extends Serializable} 也是同样的原理。</p>
 *
 * @param <T> 输入类型
 * @author lambda-expression-lab
 * @since 1.0
 */
@FunctionalInterface
public interface SerializablePredicate<T> extends Predicate<T>, Serializable {
    // 继承两个接口，无需额外方法
}
