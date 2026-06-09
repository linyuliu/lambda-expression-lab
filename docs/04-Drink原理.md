# Drink 原理：Javac Plugin 编译期 AST 拦截

> Drink 框架实现了 Java 中最接近 C# Expression Tree 的方案：直接解析 Lambda 的源码 AST。

## 核心原理

Drink 使用 **Javac Plugin** 在编译期拦截 Java 编译器的 AST（抽象语法树），直接访问 Lambda 表达式的结构。

### 与 C# 的对比

```
C#:    Expression<Func<User, bool>> expr = u => u.Age > 18;
       // 编译器直接生成 Expression Tree
       // 运行时可直接访问 expr.Body

Java:  // Javac Plugin 在编译期拦截 LambdaExpressionTree
       // 直接访问源码 AST（不是字节码）
       // 可以获取完整的源码信息
```

### AST 节点类型

Java 编译器的 AST 包含以下节点类型：

```
LambdaExpressionTree        →  Lambda 表达式（u -> ...）
├── BinaryTree              →  二元运算（>, <, ==, &&, ||）
├── MethodInvocationTree    →  方法调用（equals, contains）
├── LiteralTree             →  常量（18, "Tom"）
├── MemberSelectTree        →  属性访问（u.getAge）
└── IdentifierTree          →  标识符（Lambda 参数 u）
```

## 实现方式

### 方式 1: Javac Plugin（Drink 的方式）

```java
// 实现 Plugin 接口
public class LambdaExpressionPlugin implements Plugin {
    @Override
    public String getName() { return "lambda-expression-lab"; }

    @Override
    public void init(JavacTask task, String... args) {
        task.addTaskListener(new TaskListener() {
            @Override
            public void finished(TaskEvent e) {
                if (e.getKind() == TaskEvent.Kind.ANALYZE) {
                    // 遍历 AST，找到 LambdaExpressionTree
                    // 解析为 Expression 对象
                }
            }
        });
    }
}
```

### 方式 2: 源码解析（本项目的简化实现）

```java
/**
 * 从 Java 源码字符串中解析 Lambda 表达式。
 * 使用正则模拟 AST 解析的思路。
 */
public static Expression parseFromSource(String source) {
    // 匹配: u.getAge() > 18
    Pattern pattern = Pattern.compile(
        "\\w+\\.(get(\\w+)|is(\\w+))\\(\\)\\s*>\\s*(\\d+)");
    Matcher matcher = pattern.matcher(source);

    if (matcher.find()) {
        String propName = toPropertyName(matcher.group(1)); // "age"
        int value = Integer.parseInt(matcher.group(4));     // 18

        return Expr.compare("GT",
            Expr.property(propName, int.class),
            Expr.constant(value));
    }
    throw new RuntimeException("无法解析: " + source);
}
```

## JMH 性能对比

```
场景: 提取属性名 → Expr.property("age")
property_apt            1.6 ns/op   ← 编译期生成，最快
property_asm           23.9 ns/op   ← 字节码解析
property_methodRef     24.6 ns/op   ← SerializedLambda
property_proxy         30.0 ns/op   ← JDK Proxy
property_javacPlugin  137.3 ns/op   ← 源码正则解析，最慢
```

**Javac Plugin 在单次解析中最慢**，因为正则表达式的编译和匹配开销较大。但在编译期场景中，这个开销只发生一次。

## 优势与劣势

| 优势 | 劣势 |
|------|------|
| 直接访问源码 AST | 需要 javac 内部 API |
| 不依赖字节码结构 | JDK 升级需要 --add-exports |
| 完整的源码信息 | 实现复杂度最高 |
| 支持所有 Java 语法 | 只在编译期有效 |

## 下一步

- [05-ASM 解析 Lambda](05-ASM解析Lambda.md) — 运行时字节码分析
- [07-Java 与 .NET 对比](07-Java与NET-ExpressionTree对比.md)
