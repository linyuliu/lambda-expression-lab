# Javac Plugin 解析 Lambda：编译期 AST 拦截

> Javac Plugin 是最接近 C# Expression Tree 的方案：直接访问编译器的 AST。

## 核心原理

Java 编译器（javac）在编译源码时，先生成 AST（抽象语法树）。通过 `com.sun.source.tree` API 可以直接访问这些 AST 节点。

### 编译流程

```
源码 (.java)
  ↓ javac parser
AST (抽象语法树)        ← Javac Plugin 在这里拦截
  ↓ javac analyzer
类型检查 + 语义分析
  ↓ javac code gen
字节码 (.class)
```

### AST 节点

```java
// Lambda 表达式: u -> u.getAge() > 18
LambdaExpressionTree
  └─ BinaryTree (GREATER_THAN)
       ├─ MethodInvocationTree (getAge)
       │    └─ MemberSelectTree (u.getAge)
       └─ LiteralTree (18)
```

## 实现方式

### 方式 1: Javac Plugin SPI

```java
// META-INF/services/com.sun.source.util.Plugin
public class LambdaExpressionPlugin implements Plugin {
    @Override
    public String getName() { return "lambda-expression-lab"; }

    @Override
    public void init(JavacTask task, String... args) {
        task.addTaskListener(new TaskListener() {
            @Override
            public void finished(TaskEvent e) {
                if (e.getKind() == TaskEvent.Kind.ANALYZE) {
                    // 遍历 AST
                    LambdaFinder finder = new LambdaFinder();
                    for (Tree tree : e.getCompilationUnit()) {
                        finder.scan(tree, null);
                    }
                    // finder.lastLambda 就是 LambdaExpressionTree
                }
            }
        });
    }
}

// AST 遍历器
class LambdaFinder extends SimpleTreeVisitor<Void, Void> {
    LambdaExpressionTree lastLambda;

    @Override
    public Void visitLambda(LambdaExpressionTree node, Void unused) {
        lastLambda = node;
        return super.visitLambda(node, unused);
    }
}
```

### 方式 2: 解析 AST 节点

```java
/**
 * 递归解析 AST 表达式节点。
 */
static Expression parseExpression(Tree tree) {
    Tree.Kind kind = tree.getKind();

    // 二元比较: age > 18
    if (kind == Tree.Kind.GREATER_THAN) {
        BinaryTree binary = (BinaryTree) tree;
        Expression left = parseExpression(binary.getLeftOperand());
        Expression right = parseExpression(binary.getRightOperand());
        return new BinaryExpression(left, Operator.GT, right);
    }

    // 常量: 18
    if (tree instanceof LiteralTree literal) {
        return new ConstantExpression(literal.getValue(), int.class);
    }

    // 方法调用: getAge()
    if (tree instanceof MethodInvocationTree method) {
        if (method.getMethodSelect() instanceof MemberSelectTree select) {
            String name = select.getIdentifier().toString();
            if (isGetter(name)) {
                return new PropertyExpression(resolvePropertyName(name), Object.class);
            }
        }
    }

    // 逻辑 AND
    if (kind == Tree.Kind.AND) {
        BinaryTree binary = (BinaryTree) tree;
        Expression left = parseExpression(binary.getLeftOperand());
        Expression right = parseExpression(binary.getRightOperand());
        return new LogicalExpression(LogicalOperator.AND, List.of(left, right));
    }

    throw new IllegalArgumentException("不支持: " + kind);
}
```

## Maven 配置

```xml
<!-- 需要 --add-exports 访问 javac 内部 API -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <compilerArgs>
            <arg>--add-exports</arg>
            <arg>jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED</arg>
            <arg>--add-exports</arg>
            <arg>jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED</arg>
        </compilerArgs>
    </configuration>
</plugin>
```

## 性能

```
property_javacPlugin   137 ns/op   ← 正则解析的开销
property_apt             1.6 ns/op ← 编译期生成，快 85 倍
```

Javac Plugin 的正则解析在单次调用中最慢，但在编译期场景中，这个开销只发生一次。

## 下一步

- [07-Java 与 .NET 对比](07-Java与NET-ExpressionTree对比.md)
- [09-未来 JX ORM 设计](09-未来JXORM设计.md)
