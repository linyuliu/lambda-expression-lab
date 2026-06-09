package com.example.demo.lambda;

import com.example.expression.PropertyExpression;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;

/**
 * Lambda 工具类 — 核心方法引用解析器。
 *
 * <p>这是整个 Method Reference 路线的核心，原理与 MyBatis Plus 的
 * {@code LambdaUtils} 完全一致。</p>
 *
 * <h2>原理简述</h2>
 * <p>当 Java 编译器遇到 {@code User::getAge} 这种方法引用时：</p>
 * <ol>
 *   <li>生成一个实现了 {@code Getter<User, Integer>} 的匿名类</li>
 *   <li>该匿名类持有 {@code CapturedSite} 信息（类名、方法名、方法签名）</li>
 *   <li>JVM 在运行时通过 {@code invokedynamic} 调用目标方法</li>
 *   <li>匿名类的 {@code writeReplace()} 方法返回 {@link SerializedLambda}，
 *       其中包含完整的元信息</li>
 * </ol>
 *
 * <h2>关键限制</h2>
 * <p>此方法只能解析 <b>方法引用</b>（{@code User::getAge}），
 * <b>不能</b>解析 Lambda 表达式（{@code u -> u.getAge() > 18}）。</p>
 * <p>原因：Lambda 表达式编译后生成的是字节码方法（如 {@code lambda$main$0}），
 * 不保留 AST 结构。要解析 Lambda 表达式，需要 ASM（模块 3）或 Javac Plugin（模块 4）。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 * @see java.lang.invoke.SerializedLambda
 */
public final class LambdaUtils {

    private static final Logger log = LoggerFactory.getLogger(LambdaUtils.class);

    private LambdaUtils() {
        // 工具类，禁止实例化
    }

    /**
     * 从 Getter 方法引用中提取属性名。
     *
     * <p>原理：Getter 继承了 Serializable，编译器会为 Lambda 生成
     * {@code writeReplace()} 方法，返回 {@link SerializedLambda}。
     * 通过反射调用 writeReplace，拿到 SerializedLambda，
     * 再读取 implMethodName（实现方法名），最后去掉 get/is 前缀。</p>
     *
     * <p>使用示例：</p>
     * <pre>{@code
     * String age = LambdaUtils.propertyOf(User::getAge);        // → "age"
     * String name = LambdaUtils.propertyOf(User::getName);      // → "name"
     * String deleted = LambdaUtils.propertyOf(User::isDeleted); // → "deleted"
     * }</pre>
     *
     * @param getter 方法引用
     * @param <T>    实体类型
     * @param <R>    属性类型
     * @return 属性名（驼峰风格）
     * @throws IllegalArgumentException 如果无法提取 SerializedLambda
     */
    public static <T, R> String propertyOf(Getter<T, R> getter) {
        // Step 1: 获取 SerializedLambda
        SerializedLambda lambda = toSerializedLambda(getter);
        log.debug("SerializedLambda: implClass={}, implMethodName={}, implMethodSignature={}",
            lambda.getImplClass(), lambda.getImplMethodName(), lambda.getImplMethodSignature());

        // Step 2: 加载实现类
        String implClassName = lambda.getImplClass().replace('/', '.');
        Class<?> implClass;
        try {
            implClass = Class.forName(implClassName);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("找不到实现类: " + implClassName, e);
        }

        // Step 3: 根据方法名和签名找到 Method 对象
        String methodName = lambda.getImplMethodName();
        Method method = findMethod(implClass, methodName, lambda.getImplMethodSignature());

        // Step 4: 解析属性名
        return PropertyResolver.resolve(method);
    }

    /**
     * 从 Getter 方法引用中提取 PropertyExpression。
     *
     * <p>比 {@link #propertyOf(Getter)} 多返回属性类型信息，
     * 直接构造 {@link PropertyExpression} 实例。</p>
     *
     * @param getter 方法引用
     * @param <T>    实体类型
     * @param <R>    属性类型
     * @return PropertyExpression 实例
     */
    public static <T, R> PropertyExpression toProperty(Getter<T, R> getter) {
        SerializedLambda lambda = toSerializedLambda(getter);
        String implClassName = lambda.getImplClass().replace('/', '.');

        try {
            Class<?> implClass = Class.forName(implClassName);
            String methodName = lambda.getImplMethodName();
            Method method = findMethod(implClass, methodName, lambda.getImplMethodSignature());
            String propertyName = PropertyResolver.resolve(method);
            Class<?> returnType = method.getReturnType();

            log.debug("解析完成: {} → Property({}, {})",
                methodName, propertyName, returnType.getSimpleName());

            return new PropertyExpression(propertyName, returnType);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("找不到实现类: " + implClassName, e);
        }
    }

    /**
     * 从 Getter 提取 SerializedLambda。
     *
     * <p>核心原理：Getter 继承 Serializable → 编译器生成 writeReplace() → 返回 SerializedLambda。</p>
     *
     * @param getter 方法引用
     * @param <T>    实体类型
     * @param <R>    属性类型
     * @return SerializedLambda 实例
     */
    static <T, R> SerializedLambda toSerializedLambda(Getter<T, R> getter) {
        try {
            // 反射调用 writeReplace()，这是 Serializable 的魔法方法
            Method writeReplace = getter.getClass().getDeclaredMethod("writeReplace");
            writeReplace.setAccessible(true);
            Object replacement = writeReplace.invoke(getter);

            if (replacement instanceof SerializedLambda lambda) {
                return lambda;
            }

            throw new IllegalArgumentException(
                "writeReplace() 返回了非 SerializedLambda 类型: "
                    + (replacement == null ? "null" : replacement.getClass().getName())
            );
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(
                "无法从 " + getter.getClass().getName() + " 提取 SerializedLambda。"
                    + "请确保 Getter 接口继承了 Serializable。", e
            );
        }
    }

    /**
     * 根据方法名和 JVM 方法签名找到对应的 Method 对象。
     *
     * @param clazz     目标类
     * @param methodName 方法名
     * @param signature JVM 方法签名（如 "(Ljava/lang/Object;)Ljava/lang/Object;"）
     * @return 匹配的 Method
     */
    private static Method findMethod(Class<?> clazz, String methodName, String signature) {
        // 将 JVM 签名转为可读的参数类型
        // SerializedLambda 的签名格式：(参数类型)返回类型
        // 我们只需要按方法名匹配（简化实现，生产环境应精确匹配签名）
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == 0) {
                return method;
            }
        }

        // 如果本类找不到，递归搜索父类
        Class<?> superClass = clazz.getSuperclass();
        if (superClass != null && superClass != Object.class) {
            return findMethod(superClass, methodName, signature);
        }

        throw new IllegalArgumentException(
            "在 " + clazz.getName() + " 及其父类中找不到方法: " + methodName
        );
    }
}
