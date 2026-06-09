# Lambda Expression Lab

> 从 MyBatis Plus 到 Drink：Java Lambda 解析技术全景图

---

## 1. 项目背景

Java ORM 领域长期存在一个问题：开发者希望像 C# LINQ 一样编写：

```java
query.where(u -> u.getAge() > 18);
```

但 JVM **不保留** Lambda 的抽象语法树（AST）。`u -> u.getAge() > 18` 编译后变成 `invokedynamic` 指令，只保留可执行逻辑，**不保留 AST / Token / Source**。

### .NET 对比

```csharp
// C# — 编译器直接生成 Expression Tree
Expression<Func<User, bool>> expr = u => u.Age > 18;
// 运行时可直接访问完整结构：MemberAccess(Age) > Constant(18)
```

```java
// Java — 编译后只有 invokedynamic，AST 信息丢失
Predicate<User> p = u -> u.getAge() > 18;
// 运行时只能执行，无法反推结构
```

因此 Java 无法像 EF Core 那样直接解析 Lambda。

### 主流框架的不同方案

| 框架 | 写法 | 技术路线 |
|------|------|----------|
| MyBatis Plus | `.eq(User::getAge, 18)` | Method Reference + SerializedLambda |
| MyBatis Flex | `.where(ACCOUNT.AGE.gt(18))` | 预生成元模型 (APT) |
| QueryDSL | `QUser.user.age.gt(18)` | Annotation Processor |
| Drink | `.where(u -> u.getAge() > 18)` | Javac Plugin |

---

## 2. 项目目标

统一实现 **五种** Lambda → Expression 的技术路线：

```java
Expression expr = parse(u -> u.getAge() > 18);
// 输出：BinaryExpression(PropertyExpression("age"), GT, ConstantExpression(18))
// 生成 SQL：WHERE age > 18
```

五种路线：

| # | 名称 | 灵感来源 | 复杂度 | 适用场景 |
|---|------|----------|--------|----------|
| 1 | Method Reference | MyBatis Plus | ★☆☆ | getter 解析 |
| 2 | Annotation Processor | QueryDSL | ★★☆ | 编译期元模型 |
| 3 | Bytecode Analysis (ASM) | 通用 | ★★★ | 运行时 Lambda 解析 |
| 4 | Javac Plugin | Drink | ★★★★ | 编译期 AST 拦截 |
| 5 | JDK Proxy Recording | 规则引擎 / DSL 框架 | ★★☆ | 条件 DSL / 工作流 |

### 为什么加第五种？

JDK Proxy 录制（Fake Expression Tree）不是真正的 AST 解析，但：
- 实现成本远低于 ASM / Javac Plugin
- 不依赖字节码结构，升级无风险
- 非常适合：数据权限 DSL、工作流条件、动态表单规则、AI Agent 条件编排
- 工程实用性最高

---

## 3. 项目结构

```
lambda-expression-lab/
├── DESIGN.md                        # 本文档
├── pom.xml                          # 父 POM（Maven 多模块）
├── common-expression/               # 模块 0：统一表达式树
│   ├── pom.xml
│   ├── README.md
│   └── src/
├── demo-method-reference/           # 模块 1：Method Reference
│   ├── pom.xml
│   ├── README.md
│   └── src/
├── demo-apt/                        # 模块 2：Annotation Processor
│   ├── pom.xml
│   ├── README.md
│   └── src/
├── demo-bytecode/                   # 模块 3：ASM Bytecode Analysis
│   ├── pom.xml
│   ├── README.md
│   └── src/
├── demo-javac-plugin/               # 模块 4：Javac Plugin
│   ├── pom.xml
│   ├── README.md
│   └── src/
├── demo-proxy/                      # 模块 5：JDK Proxy Recording
│   ├── pom.xml
│   ├── README.md
│   └── src/
├── demo-sql-generator/              # 模块 6：SQL Generator
│   ├── pom.xml
│   ├── README.md
│   └── src/
├── benchmark/                       # 模块 7：性能基准
│   ├── pom.xml
│   └── src/
└── docs/                            # 博客文档
    ├── 01-Java为什么没有ExpressionTree.md
    ├── 02-MyBatisPlus原理.md
    ├── 03-QueryDSL原理.md
    ├── 04-Drink原理.md
    ├── 05-ASM解析Lambda.md
    ├── 06-JavacPlugin解析Lambda.md
    ├── 07-Java与NET-ExpressionTree对比.md
    ├── 08-为什么EFCore比JavaORM优雅.md
    └── 09-未来JXORM设计.md
```

---

## 4. 模块设计

### 4.0 common-expression — 统一表达式树

**所有模块共享的表达式模型。**

```java
// === 基础接口 ===
public interface Expression {
    <R> R accept(ExpressionVisitor<R> visitor);
}

public interface ExpressionVisitor<R> {
    R visitProperty(PropertyExpression expr);
    R visitConstant(ConstantExpression expr);
    R visitBinary(BinaryExpression expr);
    R visitLogical(LogicalExpression expr);
    R visitMethodCall(MethodCallExpression expr);
    R visitIn(InExpression expr);
    R visitLike(LikeExpression expr);
    R visitNot(NotExpression expr);
}

// === 表达式节点 ===

// 属性访问：user.getAge() → Property("age")
public class PropertyExpression implements Expression {
    private final String propertyName;
    private final String fullPath;      // e.g. "user.address.city"
    private final Class<?> propertyType;
}

// 常量：18, "Tom"
public class ConstantExpression implements Expression {
    private final Object value;
    private final Class<?> type;
}

// 二元比较：age > 18
public class BinaryExpression implements Expression {
    private final Expression left;
    private final Operator operator;
    private final Expression right;
}

// 逻辑组合：age > 18 AND name = "Tom"
public class LogicalExpression implements Expression {
    private final LogicalOperator operator;  // AND, OR
    private final List<Expression> operands;
}

// 方法调用：name.equals("Tom")
public class MethodCallExpression implements Expression {
    private final String methodName;
    private final Expression target;
    private final List<Expression> arguments;
}

// IN：age IN (18, 19, 20)
public class InExpression implements Expression {
    private final Expression property;
    private final List<Expression> values;
}

// LIKE：name LIKE "%Tom%"
public class LikeExpression implements Expression {
    private final Expression property;
    private final String pattern;
}

// NOT
public class NotExpression implements Expression {
    private final Expression operand;
}

// === 运算符 ===

public enum Operator {
    EQ("="), NE("!="), GT(">"), GE(">="), LT("<"), LE("<=");
    private final String symbol;
}

public enum LogicalOperator {
    AND, OR, NOT
}
```

**要求：**
- Expression 节点必须实现 `equals()` 和 `hashCode()`
- 所有节点必须是不可变对象（immutable）
- 提供 `ExpressionPrinter` 工具类，支持树形打印和缩进格式化
- 提供 `ExpressionSerializer`，支持 JSON 序列化 / 反序列化

---

### 4.1 demo-method-reference — MyBatis Plus 路线

**目标：** 解析 `User::getAge` → `PropertyExpression("age")`

**核心技术：** `SerializedLambda`

```java
// === API 设计 ===

// 1. 函数式接口
@FunctionalInterface
public interface Getter<T, R> extends Serializable {
    R get(T obj);
}

// 2. 核心工具类
public class LambdaUtils {
    /**
     * 从 Getter 提取属性名
     * LambdaUtils.propertyOf(User::getAge) → "age"
     */
    public static <T, R> String propertyOf(Getter<T, R> getter) { ... }

    /**
     * 从 Getter 提取 PropertyExpression
     */
    public static <T, R> PropertyExpression toProperty(Getter<T, R> getter) { ... }
}

// 3. 属性解析器
public class PropertyResolver {
    /**
     * 解析 getter 方法名 → 属性名
     * "getAge" → "age"
     * "isDeleted" → "deleted"
     * "getUserName" → "userName"
     */
    public static String resolve(Method method) { ... }
}

// 4. 使用示例
Getter<User, Integer> getter = User::getAge;
PropertyExpression prop = LambdaUtils.toProperty(getter);
// → PropertyExpression(propertyName="age", type=Integer.class)
```

**实现步骤：**
1. 定义 `Getter<T, R>` 接口（extends `Serializable`）
2. 实现 `LambdaUtils.propertyOf()`：
   - 调用 `getter.getClass().getDeclaredMethod("writeReplace")`
   - 强转为 `SerializedLambda`
   - 获取 `getImplMethodName()` → 方法名
3. 实现 `PropertyResolver`：
   - 去掉 `get` / `is` 前缀
   - 首字母小写
   - 处理 `getUserName` → `userName`（不强制全小写）
4. 编写单元测试

**限制（必须在 README 中说明）：**
- ✅ 支持：`User::getAge`（getter 方法引用）
- ❌ 不支持：`u -> u.getAge() > 18`（Lambda 表达式，AST 信息丢失）

---

### 4.2 demo-apt — Annotation Processor 路线

**目标：** 编译期生成 `QUser`，支持 `QUser.user.age.gt(18)`

**核心技术：** `javax.annotation.processing`

```java
// === 使用方代码 ===

@ExpressionEntity
public class User {
    private Integer age;
    private String name;
    private Boolean deleted;
    // getters/setters
}

// === 编译期自动生成 ===

/**
 * Generated by lambda-expression-lab-apt. DO NOT EDIT.
 */
public class QUser {
    public static final QUser user = new QUser();

    public final IntegerField age = new IntegerField("age");
    public final StringField name = new StringField("name");
    public final BooleanField deleted = new BooleanField("deleted");
}

// === 字段类型 ===

public abstract class FieldPath {
    private final String propertyName;

    public Expression eq(Object value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName), Operator.EQ, new ConstantExpression(value)
        );
    }

    public Expression gt(Object value) { /* ... */ }
    public Expression lt(Object value) { /* ... */ }
    public Expression ge(Object value) { /* ... */ }
    public Expression le(Object value) { /* ... */ }
    public Expression ne(Object value) { /* ... */ }
    public Expression like(String pattern) { /* ... */ }
    public Expression in(Object... values) { /* ... */ }
}

public class IntegerField extends FieldPath { /* ... */ }
public class StringField extends FieldPath { /* ... */ }
public class BooleanField extends FieldPath { /* ... */ }

// === 使用 ===
Expression expr = QUser.user.age.gt(18)
    .and(QUser.user.name.eq("Tom"));
// → LogicalExpression(AND, [GT(age, 18), EQ(name, "Tom")])
```

**实现步骤：**
1. 定义 `@ExpressionEntity` 注解
2. 实现 `AbstractProcessor`：
   - 扫描被 `@ExpressionEntity` 标注的类
   - 读取所有字段（含 private，通过 `Element.getEnclosedElements()`）
   - 生成 `Q{ClassName}` 源文件（使用 `JavaPoet` 或手动拼接 `StringBuilder`）
3. Maven 配置：
   - 注解处理器 JAR 放入 `annotationProcessorPaths`
   - 生成源码目录：`target/generated-sources/annotations`
4. IDEA 兼容：确保 Maven reimport 后 IDEA 能识别生成的类
5. 编写单元测试

**要求：**
- 支持继承（递归收集父类字段）
- 支持 Lombok（如果字段有 `@Getter`，也能识别）
- 支持字段类型：`String`, `Integer`, `Long`, `Boolean`, `LocalDate`, `LocalDateTime`, `BigDecimal`
- 生成的类必须有 Javadoc 注释和 `@Generated` 注解

---

### 4.3 demo-bytecode — ASM 路线

**目标：** 运行时解析 `Predicate<User> p = u -> u.getAge() > 18;`

**核心技术：** SerializedLambda + ASM 字节码分析

```java
// === API 设计 ===

public class BytecodeLambdaParser {
    /**
     * 解析 Lambda 表达式
     * @param predicate Lambda 表达式
     * @param entityClass 实体类类型
     * @return 表达式树
     */
    public static <T> Expression parse(Predicate<T> predicate, Class<T> entityClass) { ... }
}

// === 使用 ===
Predicate<User> p = u -> u.getAge() > 18;
Expression expr = BytecodeLambdaParser.parse(p, User.class);
// → BinaryExpression(PropertyExpression("age"), GT, ConstantExpression(18))
```

**实现流程：**

```
Lambda 表达式
    ↓
SerializedLambda（获取 implMethodName + implMethodSignature）
    ↓
Class.forName(implClass).getResource(classFile)
    ↓
ASM ClassReader → MethodVisitor
    ↓
逐条解析字节码指令
    ↓
构建 Expression 树
```

**字节码解析逻辑：**

```
// u -> u.getAge() > 18 编译后的字节码：
ALOAD_0                    // 加载参数 u
INVOKEVIRTUAL getAge()I    // 调用 getter → PropertyExpression("age")
BIPUSH 18                  // 压入常量 → ConstantExpression(18)
IF_ICMPLE label            // 比较指令 → Operator.GT（注意：字节码是"跳过"语义）
```

**必须支持的表达式：**
- `u -> u.getAge() > 18`（getter + GT + 常量）
- `u -> u.getAge() >= 18`（GE）
- `u -> u.getAge() < 18`（LT）
- `u -> u.getAge() <= 18`（LE）
- `u -> u.getAge() == 18`（EQ，注意 int 用 if_icmpne）
- `u -> u.getName().equals("Tom")`（方法调用 → EQ）
- `u -> u.getAge() > 18 && u.getName().equals("Tom")`（AND）
- `u -> u.getAge() > 18 || u.getName().equals("Tom")`（OR）
- `u -> u.getName().contains("Tom")`（LIKE）
- `u -> !u.getDeleted()`（NOT）

**必须输出调试信息：**

```java
// 开启 DEBUG 模式时，输出字节码指令日志：
// [DEBUG] ALOAD_0
// [DEBUG] INVOKEVIRTUAL User.getAge()I
// [DEBUG] BIPUSH 18
// [DEBUG] IF_ICMPLE L1
// [DEBUG] → 解析结果: GT(age, 18)
```

**必须在 README 中说明的风险：**
- 依赖 JVM 字节码结构（不同 JVM 实现可能不同）
- JDK 升级可能改变编译器生成的字节码
- `javac` 和 `ecj`（Eclipse 编译器）生成的字节码可能不同
- 不支持复杂的多语句 Lambda

**依赖：**
- `org.ow2.asm:asm:9.7`

---

### 4.4 demo-javac-plugin — Drink 路线

**目标：** 编译期拦截 Lambda AST，直接解析源码结构

**核心技术：** `com.sun.source.tree` + `com.sun.tools.javac` + Javac Plugin SPI

```java
// === 使用方代码 ===

public class UserQuery {
    public Expression build() {
        return LambdaParser.parse(u -> u.getAge() > 18);
    }
}

// === 编译期，Plugin 将 Lambda AST 转换为 Expression ===
```

**实现流程：**

```
Java 源码: u -> u.getAge() > 18
    ↓
Javac Parser（编译器内部）
    ↓
LambdaExpressionTree（com.sun.source.tree）
    ↓
Javac Plugin 拦截
    ↓
遍历 AST 节点：
  - BinaryTreeTree(>) → BinaryExpression(GT)
  - MemberSelectTree(u.getAge) → PropertyExpression("age")
  - LiteralTree(18) → ConstantExpression(18)
    ↓
生成字节码：将 Expression 对象嵌入 class 文件
```

**必须支持的 AST 节点：**
- `BinaryTree`（GT, LT, EQ, NE, GE, LE）
- `ConditionalAndExpressionTree`（AND）
- `ConditionalOrExpressionTree`（OR）
- `ParenthesizedTree`（括号）
- `MethodInvocationTree`（equals, contains 等）
- `LiteralTree`（常量）
- `MemberSelectTree`（字段访问 / getter 调用）
- `UnaryTree`（NOT）
- `LambdaExpressionTree`（Lambda 本身）

**Plugin SPI 实现：**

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
                    // 遍历 AST，找到 LambdaExpressionTree
                    // 解析为 Expression 对象
                    // 生成字节码注入
                }
            }
        });
    }
}
```

**Maven 配置示例：**

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <compilerArgs>
            <arg>-Xplugin:LambdaExpressionLab</arg>
        </compilerArgs>
    </configuration>
    <dependencies>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>demo-javac-plugin</artifactId>
            <version>${project.version}</version>
        </dependency>
    </dependencies>
</plugin>
```

**要求：**
- 支持 JDK 17+（LTS）
- 提供插件安装教程（Maven / Gradle）
- 提供 IDEA 配置指南
- 单元测试使用 `javax.tools.JavaCompiler` 编程式编译

**为什么这是最接近 C# 的方案：**
- 直接访问源码 AST，与 C# Expression Tree 本质相同
- 不依赖字节码结构，升级安全
- 可以获取完整的源码信息（注释、位置等）

---

### 4.5 demo-proxy — JDK Proxy 录制路线（Fake Expression Tree）

**目标：** 通过代理对象录制 getter 调用路径，构建属性表达式

**核心技术：** `java.lang.reflect.Proxy` + `ThreadLocal` 录制

```java
// === API 设计 ===

public class ProxyExpressionParser {
    /**
     * 解析单个属性访问
     * @param accessor 录制 Lambda: u -> u.getAge()
     * @return 属性路径
     */
    public static <T> PropertyExpression parseProperty(Function<T, ?> accessor, Class<T> entityClass) { ... }

    /**
     * 解析条件表达式
     * @param recorder 录制 Lambda
     * @return 表达式树
     */
    public static <T> Expression parseCondition(ConditionRecorder<T> recorder, Class<T> entityClass) { ... }
}

@FunctionalInterface
public interface ConditionRecorder<T> {
    Condition record(T proxy);
}

// 条件构建器
public class Condition {
    private Expression expression;

    public Condition and(Condition other) { ... }
    public Condition or(Condition other) { ... }

    // 比较操作（由字段类型触发）
    public static Condition gt(FieldRef<?> field, Object value) { ... }
    public static Condition eq(FieldRef<?> field, Object value) { ... }
    // ...
}

public class FieldRef<T> {
    private final String propertyName;
    private final Class<T> type;

    public Condition eq(T value) { return Condition.eq(this, value); }
    public Condition gt(T value) { return Condition.gt(this, value); }
    public Condition lt(T value) { return Condition.lt(this, value); }
    public Condition like(String pattern) { ... }
    public Condition in(T... values) { ... }
}
```

**实现流程：**

```
用户代码：parseCondition(u -> Condition.gt(u.getAge(), 18))
    ↓
JDK Proxy 代理 User 对象
    ↓
u.getAge() 被拦截
    ↓
记录调用路径：getAge → PropertyExpression("age")
    ↓
返回 FieldRef，触发 gt() 调用
    ↓
构建 BinaryExpression(GT, age, 18)
```

**核心实现：**

```java
public class EntityProxyFactory {
    private static final ThreadLocal<List<String>> CALL_PATH = new ThreadLocal<>();

    public static <T> T create(Class<T> entityClass) {
        return (T) Proxy.newProxyInstance(
            entityClass.getClassLoader(),
            new Class[]{entityClass},
            (proxy, method, args) -> {
                // 记录方法调用路径
                String methodName = method.getName();
                CALL_PATH.get().add(methodName);

                // 返回对应类型的代理或默认值
                Class<?> returnType = method.getReturnType();
                if (returnType == Integer.class || returnType == int.class) {
                    return 0; // 占位，实际值由 Condition 提供
                }
                // ... 其他类型
                return null;
            }
        );
    }

    public static List<String> getCallPath() { return CALL_PATH.get(); }
    public static void startRecording() { CALL_PATH.set(new ArrayList<>()); }
    public static void stopRecording() { CALL_PATH.remove(); }
}
```

**使用示例：**

```java
// 方式一：简单属性录制
PropertyExpression prop = ProxyExpressionParser.parseProperty(
    User::getAge, User.class
);
// → PropertyExpression("age")

// 方式二：条件录制
Expression expr = ProxyExpressionParser.parseCondition(
    u -> Condition.gt(u.getAge(), 18).and(Condition.eq(u.getName(), "Tom")),
    User.class
);
// → LogicalExpression(AND, [GT(age, 18), EQ(name, "Tom")])

// 方式三：链式 DSL（推荐）
Expression expr = DSL.where(User.class, u -> u
    .field(User::getAge).gt(18)
    .and(u.field(User::getName).eq("Tom"))
);
```

**优势（必须在 README 中说明）：**
- 实现成本低（无字节码操作、无编译器插件）
- 不依赖 JVM 实现细节，升级无风险
- 天然支持链式 DSL，API 美观
- 非常适合规则引擎、工作流条件、数据权限等场景
- 支持运行时动态构建（条件可从配置/数据库加载）

**限制：**
- 不能直接解析 `u -> u.getAge() > 18`（运算符重载）
- 需要通过 `Condition.gt()` 等方法显式表达比较
- 本质上是"录制调用路径"而非"解析 AST"

---

### 4.6 demo-sql-generator — SQL 生成器

**目标：** 将 Expression 树转换为 SQL WHERE 子句

```java
public class SqlGenerator {
    /**
     * 生成 SQL
     * @param expression 表达式树
     * @param dialect SQL 方言
     * @return SQL 片段 + 参数列表
     */
    public static SqlResult generate(Expression expression, SqlDialect dialect) { ... }
}

public enum SqlDialect {
    MYSQL, POSTGRESQL
}

public class SqlResult {
    private final String sql;           // "age > ? AND name = ?"
    private final List<Object> params;  // [18, "Tom"]
}

// === 使用 ===
Expression expr = parse(u -> u.getAge() > 18);
SqlResult result = SqlGenerator.generate(expr, SqlDialect.MYSQL);
// → sql: "age > ?"
// → params: [18]
```

**生成逻辑：**

| Expression | MySQL | PostgreSQL |
|-----------|-------|------------|
| `EQ(name, "Tom")` | `name = ?` | `name = ?` |
| `GT(age, 18)` | `age > ?` | `age > ?` |
| `LIKE(name, "%Tom%")` | `name LIKE ?` | `name LIKE ?` |
| `IN(status, [1,2,3])` | `status IN (?, ?, ?)` | `status IN (?, ?, ?)` |
| `AND(a, b)` | `(a) AND (b)` | `(a) AND (b)` |
| `OR(a, b)` | `(a) OR (b)` | `(a) OR (b)` |
| `NOT(a)` | `NOT (a)` | `NOT (a)` |

**要求：**
- 使用参数化查询（`?` 占位符），防止 SQL 注入
- 支持嵌套 AND/OR 的括号处理
- 支持字段名映射（Java 属性名 → 数据库列名，可配置驼峰转下划线）
- 提供 `ColumnMapping` 接口支持自定义映射

---

### 4.7 benchmark — 性能基准

**使用 JMH（Java Microbenchmark Harness）。**

```java
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3)
@Measurement(iterations = 5)
@Fork(1)
public class LambdaParseBenchmark {

    @Benchmark
    public void methodReference() {
        LambdaUtils.toProperty(User::getAge);
    }

    @Benchmark
    public void apt() {
        QUser.user.age.gt(18);
    }

    @Benchmark
    public void bytecode() {
        BytecodeLambdaParser.parse(u -> u.getAge() > 18, User.class);
    }

    @Benchmark
    public void javacPlugin() {
        // 由 Javac Plugin 在编译期完成，运行时无开销
        UserQuery.build();
    }

    @Benchmark
    public void proxy() {
        ProxyExpressionParser.parseProperty(User::getAge, User.class);
    }
}
```

**测试指标：**
- 首次解析耗时（冷启动）
- 后续解析耗时（热路径）
- 10,000 次解析总耗时
- 内存占用（GC 前后对比）
- JDK 8 vs JDK 17 vs JDK 21 对比

---

## 5. 验收标准

### 5.1 代码质量

```bash
mvn clean test              # 全部通过
mvn clean verify            # 含集成测试
mvn jacoco:report           # 覆盖率 ≥ 80%
mvn checkstyle:check        # 无违规
```

### 5.2 每个模块必须包含

- [ ] `README.md`（模块说明 + 使用示例 + 流程图）
- [ ] 至少一个完整的 `Demo` 类（可直接运行）
- [ ] 单元测试（覆盖所有支持的表达式类型）
- [ ] 时序图（Mermaid 格式，放在 README 中）
- [ ] 源码注释（关键逻辑必须有注释）

### 5.3 文档要求

- [ ] 9 篇博客文档（`docs/` 目录）
- [ ] 每篇 1500-3000 字
- [ ] 包含代码示例和对比表格
- [ ] 总结图表（Mermaid 或 ASCII art）

### 5.4 Demo 运行验证

```bash
# 模块 1：Method Reference
cd demo-method-reference && mvn exec:java -Dexec.mainClass="com.example.demo.MethodRefDemo"

# 模块 2：APT
cd demo-apt && mvn clean compile && mvn exec:java -Dexec.mainClass="com.example.demo.AptDemo"

# 模块 3：Bytecode
cd demo-bytecode && mvn exec:java -Dexec.mainClass="com.example.demo.BytecodeDemo"

# 模块 4：Javac Plugin
cd demo-javac-plugin && mvn clean compile && mvn exec:java -Dexec.mainClass="com.example.demo.PluginDemo"

# 模块 5：Proxy
cd demo-proxy && mvn exec:java -Dexec.mainClass="com.example.demo.ProxyDemo"

# 模块 6：SQL Generator
cd demo-sql-generator && mvn exec:java -Dexec.mainClass="com.example.demo.SqlDemo"

# Benchmark
cd benchmark && mvn clean package && java -jar target/benchmarks.jar
```

---

## 6. 技术选型

| 技术 | 版本 | 用途 |
|------|------|------|
| Java | 17 (LTS) | 主版本 |
| Maven | 3.9+ | 构建工具 |
| JUnit 5 | 5.10+ | 单元测试 |
| AssertJ | 3.25+ | 断言库 |
| ASM | 9.7 | 字节码分析 |
| JavaPoet | 1.13+ | APT 代码生成 |
| JMH | 1.37+ | 性能基准 |
| JaCoCo | 0.8.11+ | 覆盖率 |
| Lombok | 1.18+ | 可选（减少样板代码） |
| SLF4J + Logback | 2.0+ / 1.4+ | 日志 |

---

## 7. 实现顺序（推荐）

```
Phase 1 — 基础
  1. common-expression（统一模型，其他模块依赖它）
  2. demo-method-reference（最简单，验证模型设计）

Phase 2 — 编译期方案
  3. demo-apt（编译期生成，不依赖运行时技巧）
  4. demo-javac-plugin（编译期 AST，最接近 C#）

Phase 3 — 运行时方案
  5. demo-bytecode（运行时字节码分析）
  6. demo-proxy（JDK Proxy 录制）

Phase 4 — 输出层
  7. demo-sql-generator（依赖 common-expression）

Phase 5 — 收尾
  8. benchmark（对比所有方案）
  9. docs（博客文档）
```

---

## 8. 注意事项

### 8.1 JDK 兼容性

- 主版本：JDK 17
- demo-bytecode 需要在 JDK 8 和 JDK 17 上都测试
- demo-javac-plugin 使用 `com.sun.source` API，需添加 `--add-exports`

### 8.2 Maven 多模块

- 父 POM 统一管理依赖版本
- 子模块不重复声明版本号
- common-expression 必须最先 install

### 8.3 com.sun.source 依赖

```xml
<!-- demo-javac-plugin 需要 -->
<dependency>
    <groupId>com.sun</groupId>
    <artifactId>tools</artifactId>
    <version>17</version>
    <scope>system</scope>
    <systemPath>${java.home}/../lib/tools.jar</systemPath>
</dependency>
```

JDK 17+ 中 `tools.jar` 已合并到 `jrt-fs`，需用 `--add-exports` 方式：

```xml
<compilerArgs>
    <arg>--add-exports</arg>
    <arg>jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED</arg>
    <arg>--add-exports</arg>
    <arg>jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED</arg>
    <arg>--add-exports</arg>
    <arg>jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED</arg>
</compilerArgs>
```

### 8.4 Git

- `.gitignore`：排除 `target/`、`.idea/`、`*.iml`
- 每个模块独立 commit 历史（便于 review）

---

## 9. 延伸价值

本项目不仅是技术演示，更是未来 **JX ORM** 的基础：

| 模块 | JX ORM 应用场景 |
|------|-----------------|
| Method Reference | 类型安全的属性引用 |
| APT | 编译期元模型生成 |
| Bytecode | 运行时 Lambda → SQL |
| Javac Plugin | 最优雅的 Lambda 解析 |
| Proxy | **数据权限 DSL / 工作流条件 / 动态表单 / AI Agent 条件编排** |

特别是 **Proxy 路线**，虽然技术上不是最"深"的，但在工程实践中价值最高——它可以让业务开发者用自然的 Java 语法编写规则条件，而不需要学习新的 DSL 语法。

---

_文档版本：v1.0 | 创建日期：2026-06-10_
