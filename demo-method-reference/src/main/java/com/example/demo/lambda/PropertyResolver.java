package com.example.demo.lambda;

import java.lang.reflect.Method;

/**
 * 属性名解析器 — 将 getter 方法名转换为属性名。
 *
 * <p>解析规则（与 MyBatis Plus / Spring BeanUtils 一致）：</p>
 * <ul>
 *   <li>{@code getAge} → {@code age}（去掉 "get" 前缀，首字母小写）</li>
 *   <li>{@code isDeleted} → {@code deleted}（去掉 "is" 前缀，首字母小写）</li>
 *   <li>{@code getUserName} → {@code userName}（保留驼峰，不强制全小写）</li>
 *   <li>{@code getID} → {@code ID}（全大写前缀保留原样）</li>
 * </ul>
 *
 * <p>注意：这里不做全小写转换，因为 Java 属性名本身就是驼峰风格，
 * 强制全小写会导致 {@code userName} 变成 {@code username}，与实际字段不匹配。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class PropertyResolver {

    private static final String GET_PREFIX = "get";
    private static final String IS_PREFIX = "is";
    private static final String SET_PREFIX = "set";

    private PropertyResolver() {
        // 工具类，禁止实例化
    }

    /**
     * 从 getter 方法解析属性名。
     *
     * <p>示例：</p>
     * <pre>{@code
     * PropertyResolver.resolve(User.class.getMethod("getAge"))    // → "age"
     * PropertyResolver.resolve(User.class.getMethod("isDeleted")) // → "deleted"
     * }</pre>
     *
     * @param method getter 方法（必须是无参方法）
     * @return 属性名（驼峰风格）
     * @throws IllegalArgumentException 如果方法名不符合 getter 命名规范
     */
    public static String resolve(Method method) {
        String name = method.getName();

        // 去掉前缀
        String propertyName;
        if (name.startsWith(GET_PREFIX) && name.length() > GET_PREFIX.length()) {
            propertyName = name.substring(GET_PREFIX.length());
        } else if (name.startsWith(IS_PREFIX) && name.length() > IS_PREFIX.length()) {
            propertyName = name.substring(IS_PREFIX.length());
        } else {
            throw new IllegalArgumentException(
                "方法名 '" + name + "' 不符合 getter 命名规范（应以 get 或 is 开头）"
            );
        }

        // 首字母小写（保留驼峰的其余部分）
        if (propertyName.isEmpty()) {
            throw new IllegalArgumentException("方法名 '" + name + "' 去掉前缀后为空");
        }

        // 如果属性名只有一个字母（如 getX()），直接小写
        if (propertyName.length() == 1) {
            return propertyName.toLowerCase();
        }

        // 如果前两个字母都大写（如 getID），保留原样（全大写缩写）
        if (Character.isUpperCase(propertyName.charAt(0))
            && Character.isUpperCase(propertyName.charAt(1))) {
            return propertyName;
        }

        // 常规情况：首字母小写 + 其余保留
        return Character.toLowerCase(propertyName.charAt(0)) + propertyName.substring(1);
    }

    /**
     * 从方法引用（Getter）解析属性名。
     *
     * <p>内部通过 SerializedLambda 获取 implMethodName，再调用 {@link #resolve(Method)}。</p>
     *
     * @param getter  方法引用，如 {@code User::getAge}
     * @param <T>     实体类型
     * @param <R>     属性类型
     * @return 属性名
     */
    public static <T, R> String resolveFromGetter(Getter<T, R> getter) {
        return LambdaUtils.propertyOf(getter);
    }
}
