# Java 与 .NET Expression Tree 深度对比

> 为什么 C# 可以直接解析 Lambda，而 Java 需要各种"黑科技"？

## 语言级对比

### C# 的 Expression Tree

```csharp
// 编译器直接生成 Expression Tree 对象
Expression<Func<User, bool>> expr = u => u.Age > 18;

// 运行时可直接访问完整结构
BinaryExpression body = (BinaryExpression) expr.Body;
// body.Left  → MemberExpression (u.Age)
// body.NodeType → ExpressionType.GreaterThan
// body.Right → ConstantExpression (18)
```

### Java 的 Lambda

```java
// 编译后只有字节码，AST 信息丢失
Predicate<User> p = u -> u.getAge() > 18;

// 运行时只能执行，无法访问结构
p.test(user); // true or false
// 没有 p.body、没有 p.left、没有 p.right
```

## 技术原理对比

| 特性 | C# Expression Tree | Java Lambda |
|------|-------------------|-------------|
| 编译产物 | Expression 对象 | 字节码指令 |
| AST 保留 | ✅ 完整保留 | ❌ 完全丢失 |
| 运行时可访问 | ✅ 直接访问 | ❌ 只能执行 |
| 性能 | 较慢（需要遍历树） | 很快（直接执行） |
| 类型信息 | ✅ 完整 | ❌ 部分丢失 |
| 源码位置 | ✅ 可获取 | ❌ 不可获取 |

## 设计哲学对比

### C# 的选择

```
便利性 > 性能
  ↓
编译器保留 AST
  ↓
Expression Tree 可直接访问
  ↓
EF Core / LINQ 优雅的查询语法
```

### Java 的选择

```
性能 > 便利性
  ↓
编译为高效字节码
  ↓
AST 信息丢失
  ↓
ORM 框架需要各种"黑科技"
```

## 五条路线的本质

正因为 Java 没有 Expression Tree，才催生了五种"补偿"方案：

| 路线 | 本质 | 信息来源 |
|------|------|---------|
| Method Reference | 从 Serializable Lambda 提取方法名 | SerializedLambda |
| APT | 编译期扫描字段生成元模型 | 源码注解 |
| ASM | 读取编译后的字节码 | .class 文件 |
| Javac Plugin | 拦截编译器的 AST | 源码 AST |
| JDK Proxy | 录制 getter 调用路径 | 运行时调用 |

## 性能对比

```
property_apt            1.6 ns/op   ← 编译期生成，最快
property_asm           23.9 ns/op   ← 字节码解析
property_methodRef     24.6 ns/op   ← SerializedLambda
property_proxy         30.0 ns/op   ← JDK Proxy
property_javacPlugin  137.3 ns/op   ← 源码正则解析
```

## 下一步

- [08-为什么 EF Core 比 Java ORM 优雅](08-为什么EFCore比JavaORM优雅.md)
- [09-未来 JX ORM 设计](09-未来JXORM设计.md)
