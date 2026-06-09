package com.example.benchmark.route;

import com.example.benchmark.expr.Expr;
import com.example.benchmark.model.User;

import java.io.Serializable;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;

/**
 * 路线 1: Method Reference（MyBatis Plus 路线）。
 *
 * <p>输入: User::getAge（getter 方法引用）
 * 输出: Expr.property("age", Integer.class)</p>
 *
 * <p>原理: Serializable 的 Getter 接口 → SerializedLambda → implMethodName → 属性名。</p>
 */
public final class MethodRefRoute {

    /** 可序列化的 Getter —— MyBatis Plus 的核心技巧 */
    public interface Getter<T, R> extends Serializable {
        R get(T obj);
    }

    /**
     * 从 getter 方法引用解析属性名，产出 Expr。
     */
    public static Expr parseProperty(Getter<User, ?> getter) {
        try {
            // 1. 反射调用 writeReplace 获取 SerializedLambda
            Method wr = getter.getClass().getDeclaredMethod("writeReplace");
            wr.setAccessible(true);
            SerializedLambda lambda = (SerializedLambda) wr.invoke(getter);

            // 2. 从 implMethodName 推断属性名
            String methodName = lambda.getImplMethodName();
            String propName = toPropertyName(methodName);

            // 3. 返回统一 Expr
            return Expr.property(propName, Object.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 完整场景: age > 18 → Expr.compare("GT", property("age"), constant(18))
     */
    public static Expr parseAgeGt18(Getter<User, Integer> getter) {
        Expr prop = parseProperty(getter);
        return Expr.compare("GT", prop, Expr.constant(18));
    }

    /**
     * 完整场景: age > 18 AND name = "Tom"
     */
    public static Expr parseAgeGt18AndNameEq(Getter<User, Integer> ageGetter,
                                              Getter<User, String> nameGetter) {
        Expr ageProp = parseProperty(ageGetter);
        Expr nameProp = parseProperty(nameGetter);
        return Expr.and(
            Expr.compare("GT", ageProp, Expr.constant(18)),
            Expr.compare("EQ", nameProp, Expr.constant("Tom"))
        );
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
}
