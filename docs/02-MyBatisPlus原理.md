# MyBatis Plus 原理：SerializedLambda 解析 Method Reference

> MyBatis Plus 的 `LambdaQueryWrapper` 是如何从 `User::getAge` 中提取出属性名 "age" 的？

## 核心原理

MyBatis Plus 使用了一个 Java 中很少有人知道的机制：**SerializedLambda**。

### 关键代码

```java
// 1. 定义一个继承 Serializable 的函数式接口
@FunctionalInterface
public interface Getter<T, R> extends Serializable {
    R get(T obj);
}

// 2. 用户编写方法引用
Getter<User, Integer> getter = User::getAge;

// 3. 通过反射提取 SerializedLambda
Method writeReplace = getter.getClass().getDeclaredMethod("writeReplace");
writeReplace.setAccessible(true);
SerializedLambda lambda = (SerializedLambda) writeReplace.invoke(getter);

// 4. 从 SerializedLambda 中获取方法名
String methodName = lambda.getImplMethodName(); // → "getAge"

// 5. 去掉 get/is 前缀，得到属性名
String propertyName = "age";
```

### 为什么需要 Serializable？

这是整个方案的关键：

```java
// ❌ 不行 — 没有 writeReplace 方法
public interface Getter<T, R> {
    R get(T obj);
}

// ✅ 可以 — Serializable 让编译器生成 writeReplace
public interface Getter<T, R> extends Serializable {
    R get(T obj);
}
```

当 Lambda 实现了 `Serializable`，Java 编译器会额外生成一个 `writeReplace()` 方法，返回 `SerializedLambda` 对象，其中包含：

- `implClassName` — 实现类名
- `implMethodName` — 实现方法名（如 "getAge"）
- `implMethodSignature` — 方法签名
- `capturedArgCount` — 捕获参数数量

### 完整流程

```
User::getAge
    ↓ 编译器
生成匿名类 implements Getter<User, Integer>, Serializable
    ↓ writeReplace()
SerializedLambda {
    implClass = "com/example/demo/entity/User"
    implMethodName = "getAge"
    implMethodSignature = "()Ljava/lang/Integer;"
}
    ↓ 去掉 "get" 前缀
"age"
```

## 实现代码

```java
/**
 * Lambda 工具类 — 核心方法引用解析器。
 */
public final class LambdaUtils {

    /**
     * 从 Getter 方法引用中提取属性名。
     *
     * @param getter 方法引用，如 User::getAge
     * @return 属性名，如 "age"
     */
    public static <T, R> String propertyOf(Getter<T, R> getter) {
        // Step 1: 获取 SerializedLambda
        SerializedLambda lambda = toSerializedLambda(getter);

        // Step 2: 获取方法名
        String methodName = lambda.getImplMethodName(); // "getAge"

        // Step 3: 去掉前缀
        return resolvePropertyName(methodName); // "age"
    }

    private static SerializedLambda toSerializedLambda(Getter<?, ?> getter) {
        try {
            Method writeReplace = getter.getClass()
                .getDeclaredMethod("writeReplace");
            writeReplace.setAccessible(true);
            return (SerializedLambda) writeReplace.invoke(getter);
        } catch (Exception e) {
            throw new RuntimeException("无法提取 SerializedLambda", e);
        }
    }

    private static String resolvePropertyName(String methodName) {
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
```

## 限制

**只能解析方法引用，不能解析 Lambda 表达式：**

```java
// ✅ 可以 — 方法引用
Getter<User, Integer> getter = User::getAge;
LambdaUtils.propertyOf(getter); // → "age"

// ❌ 不行 — Lambda 表达式
Predicate<User> p = u -> u.getAge() > 18;
// 没有 writeReplace，无法提取 SerializedLambda
// 而且 Lambda 的 implMethodName 是 "lambda$main$0"，不是 "getAge"
```

## 性能

从 JMH 基准测试结果看：

```
property_methodRef    24.6 ns/op   ← 反射调用 writeReplace 的开销
property_apt           1.6 ns/op   ← 直接读取字段，快 15 倍
```

SerializedLambda 的开销主要来自**反射调用 writeReplace**。在高并发场景下，可以缓存结果。

## 在 MyBatis Plus 中的使用

```java
// MyBatis Plus 的实际用法
LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(User::getAge, 18)        // 内部调用 LambdaUtils.propertyOf
       .like(User::getName, "Tom")  // 同上
       .orderByDesc(User::getId);   // 同上

// 生成的 SQL:
// SELECT * FROM user WHERE age = 18 AND name LIKE '%Tom%' ORDER BY id DESC
```

## 下一步

- [03-QueryDSL 原理](03-QueryDSL原理.md) — 编译期生成元模型
- [05-ASM 解析 Lambda](05-ASM解析Lambda.md) — 运行时解析字节码
