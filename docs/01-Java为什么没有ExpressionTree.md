# Java 为什么没有 Expression Tree？

> 从一个简单的 Lambda 表达式说起：为什么 Java 无法像 C# 一样直接解析 Lambda 的结构？

## 问题起源

在 ORM 框架中，我们希望这样写查询：

```java
// 理想中的写法
query.where(u -> u.getAge() > 18);
```

但 Java 做不到。而 C# 可以：

```csharp
// C# — 完美运行
Expression<Func<User, bool>> expr = u => u.Age > 18;
// 运行时可直接访问: expr.Body → BinaryExpression(MemberAccess("Age"), GreaterThan, Constant(18))
```

## 根本原因

### C# 编译器的行为

C# 编译器遇到 `Expression<Func<User, bool>>` 时，**不生成可执行代码**，而是生成一棵 **表达式树（Expression Tree）**：

```
源码: u => u.Age > 18
  ↓ 编译器
Expression Tree:
  BinaryExpression
  ├── MemberExpression (u.Age)
  ├── GreaterThan
  └── ConstantExpression (18)
```

这棵树在运行时可以被**直接访问和遍历**。

### Java 编译器的行为

Java 编译器遇到 `Predicate<User> p = u -> u.getAge() > 18` 时，生成的是**可执行字节码**：

```
源码: u -> u.getAge() > 18
  ↓ 编译器
字节码:
  invokedynamic #0, 0    // 创建 Lambda 实例
  // 实际逻辑在 lambda$main$0 方法中:
  ALOAD_0                 // 加载参数 u
  INVOKEVIRTUAL getAge()I // 调用 getter
  BIPUSH 18               // 压入常量
  IF_ICMPLE L1            // 比较
  ICONST_1                // return true
  IRETURN
  L1: ICONST_0            // return false
  IRETURN
```

**AST 信息在编译后完全丢失。** 运行时只能执行这段字节码，无法反推出 `age > 18` 这个结构。

### 对比

| 特性 | C# Expression Tree | Java Lambda |
|------|-------------------|-------------|
| 编译产物 | 表达式树对象 | 字节码指令 |
| AST 保留 | ✅ 完整保留 | ❌ 完全丢失 |
| 运行时可访问 | ✅ 直接访问 | ❌ 只能执行 |
| 性能 | 较慢（需要遍历树） | 很快（直接执行） |

## 为什么 Java 不支持？

这不是 Java 的"缺陷"，而是**设计选择**：

1. **Java 的 Lambda 是语法糖** — 编译后变成 `invokedynamic` 指令，本质上和匿名类一样
2. **性能优先** — Java 选择了"编译为高效字节码"，而不是"保留 AST 结构"
3. **JVM 规范限制** — 字节码格式不保留源码级别的信息

## 那 Java 怎么办？

正因为 Java 没有 Expression Tree，ORM 框架才发明了各种"黑科技"：

| 框架 | 方案 | 代表 |
|------|------|------|
| MyBatis Plus | SerializedLambda | `User::getAge` |
| QueryDSL | Annotation Processor | `QUser.user.age` |
| Drink | Javac Plugin | `u -> u.getAge() > 18` |
| 规则引擎 | JDK Proxy | `proxy.getAge()` |

这四种方案各有优劣，本项目全部实现并对比。

## 下一步

- [02-MyBatis Plus 原理](02-MyBatisPlus原理.md) — SerializedLambda 如何从方法引用中提取属性名
- [07-Java 与 .NET Expression Tree 对比](07-Java与NET-ExpressionTree对比.md) — 深入对比两种设计
