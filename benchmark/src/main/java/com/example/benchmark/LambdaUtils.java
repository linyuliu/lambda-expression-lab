package com.example.benchmark;

import com.example.benchmark.model.Getter;

import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;

/**
 * Method Reference 解析器 — 从 Getter 提取属性名。
 * JDK 8 兼容。
 */
public final class LambdaUtils {

    private LambdaUtils() {}

    public static String propertyOf(Getter<?, ?> getter) {
        SerializedLambda lambda = toSerializedLambda(getter);
        String implClassName = lambda.getImplClass().replace('/', '.');
        String methodName = lambda.getImplMethodName();

        try {
            Class<?> implClass = Class.forName(implClassName);
            for (Method method : implClass.getDeclaredMethods()) {
                if (method.getName().equals(methodName) && method.getParameterCount() == 0) {
                    return resolvePropertyName(methodName);
                }
            }
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }

        throw new RuntimeException("找不到方法: " + methodName);
    }

    static SerializedLambda toSerializedLambda(Getter<?, ?> getter) {
        try {
            Method writeReplace = getter.getClass().getDeclaredMethod("writeReplace");
            writeReplace.setAccessible(true);
            Object replacement = writeReplace.invoke(getter);
            if (replacement instanceof SerializedLambda) {
                return (SerializedLambda) replacement;
            }
            throw new RuntimeException("非 SerializedLambda");
        } catch (Exception e) {
            throw new RuntimeException("无法提取 SerializedLambda", e);
        }
    }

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
}
