package com.example.demo.proxy;

import com.example.expression.PropertyExpression;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 实体代理工厂 — 创建代理对象，录制 getter 调用路径。
 *
 * <p>核心原理：当代码调用 {@code proxy.getAge()} 时，
 * InvocationHandler 拦截调用，记录方法名 "getAge"，
 * 然后返回一个占位值（0 / "" / false）。</p>
 *
 * <p>录制完成后，通过 {@link #getRecordedPath()} 获取调用路径，
 * 再转换为 {@link PropertyExpression}。</p>
 *
 * <h2>为什么需要接口？</h2>
 * <p>JDK Proxy 只能代理接口，不能代理具体类。
 * 这是 {@link java.lang.reflect.Proxy} 的固有限制。
 * 如果需要代理具体类，需要使用 CGLIB 或 ByteBuddy。</p>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 创建代理
 * UserEntity proxy = EntityProxyFactory.create(UserEntity.class);
 *
 * // 录制调用路径
 * EntityProxyFactory.startRecording();
 * proxy.getAge();  // 录制 "getAge"
 * EntityProxyFactory.stopRecording();
 *
 * // 获取属性表达式
 * PropertyExpression prop = EntityProxyFactory.getRecordedProperty();
 * // → PropertyExpression("age")
 * }</pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class EntityProxyFactory {

    private static final Logger log = LoggerFactory.getLogger(EntityProxyFactory.class);

    /** 当前录制的调用路径（ThreadLocal 保证线程安全） */
    private static final ThreadLocal<List<String>> CALL_PATH = new ThreadLocal<>();

    /** 最后一次录制的属性引用（用于单次录制场景） */
    private static final AtomicReference<PropertyExpression> LAST_RECORDED = new AtomicReference<>();

    private EntityProxyFactory() {
        // 工具类，禁止实例化
    }

    /**
     * 创建代理对象。
     *
     * @param entityClass 实体接口类型
     * @param <T>         接口类型
     * @return 代理实例
     */
    @SuppressWarnings("unchecked")
    public static <T> T create(Class<T> entityClass) {
        if (!entityClass.isInterface()) {
            throw new IllegalArgumentException(
                "JDK Proxy 只能代理接口: " + entityClass.getName()
                    + "。请将实体类提取为接口。"
            );
        }

        return (T) Proxy.newProxyInstance(
            entityClass.getClassLoader(),
            new Class[]{entityClass},
            new RecordingHandler(entityClass)
        );
    }

    /**
     * 开始录制 getter 调用路径。
     *
     * <p>调用此方法后，代理对象的 getter 调用会被记录。
     * 每次调用 {@link #stopRecording()} 后，路径会被清除。</p>
     */
    public static void startRecording() {
        CALL_PATH.set(new ArrayList<>());
        LAST_RECORDED.set(null);
        log.debug("开始录制");
    }

    /**
     * 停止录制并返回调用路径。
     *
     * @return getter 方法名列表
     */
    public static List<String> stopRecording() {
        List<String> path = CALL_PATH.get();
        CALL_PATH.remove();
        log.debug("停止录制，路径: {}", path);
        return path;
    }

    /**
     * 获取当前正在录制的调用路径（不停止录制）。
     *
     * @return 当前路径，如果未在录制则返回 null
     */
    public static List<String> getRecordedPath() {
        return CALL_PATH.get();
    }

    /**
     * 获取最后一次录制的 PropertyExpression。
     *
     * @return PropertyExpression，如果未录制则返回 null
     */
    public static PropertyExpression getRecordedProperty() {
        return LAST_RECORDED.get();
    }

    /**
     * 一步完成：创建代理 + 录制单次 getter 调用 + 返回 PropertyExpression。
     *
     * <p>这是最简单的使用方式：</p>
     * <pre>{@code
     * PropertyExpression prop = EntityProxyFactory.recordProperty(
     *     UserEntity.class, UserEntity::getAge
     * );
     * // → PropertyExpression("age")
     * }</pre>
     *
     * @param entityClass 实体接口类型
     * @param recorder    录制 Lambda（调用一次 getter）
     * @param <T>         接口类型
     * @return PropertyExpression
     */
    public static <T> PropertyExpression recordProperty(
        Class<T> entityClass, PropertyRecorder<T> recorder
    ) {
        startRecording();
        T proxy = create(entityClass);
        recorder.record(proxy);
        List<String> path = stopRecording();

        if (path == null || path.isEmpty()) {
            throw new IllegalStateException("录制失败：没有 getter 调用被记录");
        }

        String methodName = path.get(0);
        String propertyName = resolvePropertyName(methodName);
        PropertyExpression prop = new PropertyExpression(propertyName, Object.class);
        LAST_RECORDED.set(prop);

        log.debug("录制完成: {} → Property({})", methodName, propertyName);
        return prop;
    }

    /**
     * getter 方法名 → 属性名。
     * "getAge" → "age", "isDeleted" → "deleted"
     */
    static String resolvePropertyName(String methodName) {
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

    /**
     * 检查当前线程是否正在录制。
     */
    static boolean isRecording() {
        return CALL_PATH.get() != null;
    }

    /**
     * 向当前录制路径添加方法名。
     */
    static void recordCall(String methodName) {
        List<String> path = CALL_PATH.get();
        if (path != null) {
            path.add(methodName);
        }
    }

    /**
     * 录制用的 InvocationHandler。
     *
     * <p>拦截所有方法调用：</p>
     * <ul>
     *   <li>getter 调用 → 记录方法名，返回占位值</li>
     *   <li>toString/hashEquals → 正常处理</li>
     * </ul>
     */
    private record RecordingHandler(Class<?> entityClass) implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String methodName = method.getName();

            // 如果正在录制，记录 getter 调用
            if (isRecording() && method.getParameterCount() == 0) {
                recordCall(methodName);
                log.debug("录制: {}.{}", entityClass.getSimpleName(), methodName);
            }

            // 返回对应类型的占位值
            return getDefaultValue(method.getReturnType());
        }

        /**
         * 根据返回类型返回默认占位值。
         *
         * <p>这些值不会被使用，只是为了让 getter 调用不报 NPE。</p>
         */
        private Object getDefaultValue(Class<?> type) {
            if (type == int.class || type == Integer.class) return 0;
            if (type == long.class || type == Long.class) return 0L;
            if (type == double.class || type == Double.class) return 0.0;
            if (type == float.class || type == Float.class) return 0.0f;
            if (type == boolean.class || type == Boolean.class) return false;
            if (type == String.class) return "";
            return null; // 其他引用类型返回 null
        }
    }

    /**
     * getter 录制函数式接口。
     *
     * @param <T> 实体接口类型
     */
    @FunctionalInterface
    public interface PropertyRecorder<T> {
        void record(T proxy);
    }
}
