package com.example.benchmark;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * JDK Proxy 录制器 — 通过代理对象录制 getter 调用路径。
 * JDK 8 兼容。
 */
public final class ProxyRecorder {

    private static final ThreadLocal<List<String>> CALL_PATH = new ThreadLocal<List<String>>();

    private ProxyRecorder() {}

    @SuppressWarnings("unchecked")
    public static <T> T createProxy(Class<T> entityClass) {
        return (T) Proxy.newProxyInstance(
            entityClass.getClassLoader(),
            new Class[]{entityClass},
            new RecordingHandler()
        );
    }

    public static void startRecording() {
        CALL_PATH.set(new ArrayList<String>());
    }

    public static List<String> stopRecording() {
        List<String> path = CALL_PATH.get();
        CALL_PATH.remove();
        return path;
    }

    static void recordCall(String methodName) {
        List<String> path = CALL_PATH.get();
        if (path != null) {
            path.add(methodName);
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

    private static class RecordingHandler implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String methodName = method.getName();
            if (CALL_PATH.get() != null && method.getParameterCount() == 0) {
                recordCall(methodName);
            }
            Class<?> returnType = method.getReturnType();
            if (returnType == int.class || returnType == Integer.class) return 0;
            if (returnType == long.class || returnType == Long.class) return 0L;
            if (returnType == boolean.class || returnType == Boolean.class) return false;
            if (returnType == String.class) return "";
            return null;
        }
    }
}
