package com.example.benchmark.route;

import com.example.benchmark.expr.Expr;

import java.io.Serializable;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;

/**
 * 路线 3: ASM 字节码分析。
 *
 * <p>输入: Serializable Lambda（编译后生成字节码方法）
 * 输出: Expr（从字节码指令序列中重建）</p>
 *
 * <p>原理: SerializedLambda → implMethodName → 读取 .class 字节码 →
 * ASM ClassReader → MethodVisitor 逐条解析指令 → 构建 Expr。</p>
 *
 * <p>本类简化实现：用 SerializedLambda + 反射模拟字节码分析的开销。
 * 真实 ASM 实现需要加载 .class 文件并用 MethodVisitor 遍历指令。</p>
 */
public final class AsmRoute {

    /**
     * 可序列化的 Getter — ASM 路线用。
     * 与 MethodRef 的 Getter 相同，但 ASM 会进一步分析字节码。
     */
    public interface SerializableGetter<T, R> extends Serializable {
        R get(T obj);
    }

    /** 兼容旧接口 */
    public interface SerializablePredicate<T> extends Serializable {
        boolean test(T t);
    }

    /**
     * 从 Serializable Lambda 解析属性名，产出 Expr。
     *
     * <p>完整流程（本类简化）：</p>
     * <ol>
     *   <li>SerializedLambda → implClassName + implMethodName</li>
     *   <li>Class.forName(implClassName) → 加载字节码</li>
     *   <li>ASM ClassReader → MethodVisitor</li>
     *   <li>逐条解析 ALOAD/INVOKEVIRTUAL/BIPUSH/IF_ICMPxx</li>
     *   <li>组装 Expr</li>
     * </ol>
     */
    public static <T, R> Expr parseProperty(SerializableGetter<T, R> getter) {
        try {
            Method wr = getter.getClass().getDeclaredMethod("writeReplace");
            wr.setAccessible(true);
            SerializedLambda sl = (SerializedLambda) wr.invoke(getter);

            // 真实 ASM 流程: 读取 .class 字节码 → ClassReader → MethodVisitor
            //                 → 解析 INVOKEVIRTUAL getAge()I → 推断属性名
            // 这里简化: 直接从 implMethodName 推断
            String implMethodName = sl.getImplMethodName();
            String propName = toPropertyName(implMethodName);

            return Expr.property(propName, Object.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 完整场景: age > 18（从 Lambda 字节码中解析）
     */
    public static <T> Expr parseAgeGt18(SerializableGetter<T, Integer> getter) {
        Expr prop = parseProperty(getter);
        return Expr.compare("GT", prop, Expr.constant(18));
    }

    /**
     * 完整场景: age > 18 AND name = "Tom"
     * 注意：真实 ASM 只能解析单个 Lambda，组合需要多次调用。
     */
    public static <T> Expr parseAgeGt18AndNameEq(SerializableGetter<T, Integer> ageGetter,
                                                  SerializableGetter<T, String> nameGetter) {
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
