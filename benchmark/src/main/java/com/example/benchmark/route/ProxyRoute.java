package com.example.benchmark.route;

import com.example.benchmark.expr.Expr;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * 路线 5: JDK Proxy 录制（Fake Expression Tree）。
 *
 * <p>输入: proxy.getAge()（代理对象的 getter 调用）
 * 输出: Expr</p>
 *
 * <p>原理: JDK Proxy + InvocationHandler 拦截 getter 调用 →
 * 记录方法名 → 解析属性名 → 构建 Expr。</p>
 */
public final class ProxyRoute {

    /** 实体接口（JDK Proxy 只能代理接口） */
    public interface UserEntity {
        Long getId();
        String getName();
        Integer getAge();
        String getEmail();
        Boolean isDeleted();
    }

    private static final ThreadLocal<List<String>> PATH = new ThreadLocal<List<String>>();

    /**
     * 创建代理对象。
     */
    @SuppressWarnings("unchecked")
    public static <T> T createProxy(Class<T> iface) {
        return (T) Proxy.newProxyInstance(
            iface.getClassLoader(),
            new Class[]{iface},
            new Handler()
        );
    }

    /**
     * 录制一次 getter 调用，产出 Expr.property。
     */
    public static Expr recordProperty(UserEntity proxy, PropertyRecorder<UserEntity> recorder) {
        PATH.set(new ArrayList<String>());
        recorder.record(proxy);
        List<String> path = PATH.get();
        PATH.remove();

        if (path == null || path.isEmpty()) {
            throw new RuntimeException("录制失败");
        }
        String propName = toPropertyName(path.get(0));
        return Expr.property(propName, Object.class);
    }

    /**
     * 完整场景: age > 18
     */
    public static Expr parseAgeGt18(UserEntity proxy) {
        Expr prop = recordProperty(proxy, UserEntity::getAge);
        return Expr.compare("GT", prop, Expr.constant(18));
    }

    /**
     * 完整场景: age > 18 AND name = "Tom"
     */
    public static Expr parseAgeGt18AndNameEq(UserEntity proxy) {
        Expr ageProp = recordProperty(proxy, UserEntity::getAge);
        Expr nameProp = recordProperty(proxy, UserEntity::getName);
        return Expr.and(
            Expr.compare("GT", ageProp, Expr.constant(18)),
            Expr.compare("EQ", nameProp, Expr.constant("Tom"))
        );
    }

    @FunctionalInterface
    public interface PropertyRecorder<T> {
        void record(T proxy);
    }

    private static String toPropertyName(String methodName) {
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

    private static class Handler implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (PATH.get() != null && method.getParameterCount() == 0) {
                PATH.get().add(method.getName());
            }
            Class<?> rt = method.getReturnType();
            if (rt == int.class || rt == Integer.class) return 0;
            if (rt == long.class || rt == Long.class) return 0L;
            if (rt == boolean.class || rt == Boolean.class) return false;
            if (rt == String.class) return "";
            return null;
        }
    }
}
