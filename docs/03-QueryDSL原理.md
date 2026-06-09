# QueryDSL 原理：Annotation Processor 编译期元模型

> QueryDSL 的 `QUser.user.age.gt(18)` 是如何实现的？答案是：编译期自动生成。

## 核心原理

QueryDSL 使用 **Annotation Processor（注解处理器）** 在编译期扫描实体类，自动生成 Q 类元模型。

### 使用方式

```java
// 1. 定义实体类
@ExpressionEntity
public class User {
    private String name;
    private Integer age;
}

// 2. 编译期自动生成 QUser（你不需要手写）
public final class QUser {
    public static final QUser user = new QUser();
    public final StringField name = new StringField("name");
    public final IntegerField age = new IntegerField("age");
}

// 3. 使用 Q 类构建表达式
Expression expr = QUser.user.age.gt(18);
// → BinaryExpression(Property("age"), GT, Constant(18))
```

### Annotation Processor 工作流程

```
javac 编译 User.java（含 @ExpressionEntity）
    ↓
ExpressionEntityProcessor.process() 被调用
    ↓
扫描 User 的所有字段（name, age, email, deleted）
    ↓
用 JavaPoet 生成 QUser.java 源码
    ↓
javac 将 QUser.java 编译为 QUser.class
    ↓
用户代码直接使用 QUser.user.age.gt(18)
```

## 实现代码

### 1. 定义注解

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.SOURCE)
public @interface ExpressionEntity {
}
```

### 2. 实现注解处理器

```java
@SupportedAnnotationTypes("com.example.apt.ExpressionEntity")
@SupportedSourceVersion(SourceVersion.RELEASE_17)
public class ExpressionEntityProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations,
                           RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(ExpressionEntity.class)) {
            TypeEntity typeElement = (TypeElement) element;
            generateQClass(typeElement);  // 生成 Q 类
        }
        return true;
    }

    private void generateQClass(TypeElement entityClass) throws IOException {
        String entityName = entityClass.getSimpleName().toString();
        String qClassName = "Q" + entityName;

        // 收集所有字段
        List<VariableElement> fields = getAllFields(entityClass);

        // 用 JavaPoet 生成源码
        TypeSpec.Builder builder = TypeSpec.classBuilder(qClassName)
            .addModifiers(Modifier.PUBLIC, Modifier.FINAL);

        // 添加单例: public static final QUser user = new QUser();
        builder.addField(FieldSpec.builder(
            ClassName.get(packageName, qClassName), "user",
            Modifier.PUBLIC, Modifier.STATIC, Modifier.FINAL
        ).initializer("new QUser()").build());

        // 为每个字段生成 FieldPath
        for (VariableElement field : fields) {
            String fieldName = field.getSimpleName().toString();
            String fieldType = getFieldPathType(field); // Integer → "IntegerField"
            builder.addField(FieldSpec.builder(
                ClassName.get("com.example.apt.field", fieldType), fieldName,
                Modifier.PUBLIC, Modifier.FINAL
            ).initializer("new $T($S)", fieldType, fieldName).build());
        }

        // 写入文件
        JavaFile javaFile = JavaFile.builder(packageName, builder.build()).build();
        javaFile.writeTo(processingEnv.getFiler());
    }
}
```

### 3. FieldPath 类型体系

```java
// 基类：提供比较方法
public abstract class FieldPath<T> {
    private final String propertyName;

    public Expression eq(T value) {
        return new BinaryExpression(
            new PropertyExpression(propertyName, getType()),
            Operator.EQ,
            new ConstantExpression(value, getType())
        );
    }

    public Expression gt(T value) { /* 类似 */ }
    public Expression lt(T value) { /* 类似 */ }
    public Expression like(String pattern) { /* 类似 */ }
    public Expression in(T... values) { /* 类似 */ }
}

// 具体类型
public class IntegerField extends FieldPath<Integer> { }
public class StringField extends FieldPath<String> { }
public class BooleanField extends FieldPath<Boolean> { }
```

## 与 MyBatis Plus 的对比

| 特性 | MyBatis Plus | QueryDSL |
|------|-------------|----------|
| 技术 | SerializedLambda | Annotation Processor |
| 写法 | `User::getAge` | `QUser.user.age` |
| 时机 | 运行时 | 编译期 |
| 性能 | ~25 ns/op | ~1.6 ns/op |
| Lambda 支持 | ❌ | ❌ |
| IDE 支持 | ✅ 自动补全 | ✅ 自动补全 |

**APT 的核心优势是性能**：编译期生成的 Q 类，运行时只是读取字段引用，几乎零开销。

## 下一步

- [04-Drink 原理](04-Drink原理.md) — 最接近 C# 的方案
- [06-Javac Plugin 解析 Lambda](06-JavacPlugin解析Lambda.md) — 编译期 AST 拦截
