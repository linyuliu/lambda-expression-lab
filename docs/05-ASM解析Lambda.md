# ASM 解析 Lambda：运行时字节码分析

> 如何在运行时解析 `u -> u.getAge() > 18`？答案是：读取编译后的字节码。

## 核心原理

Lambda 表达式编译后生成一个**私有静态方法**，通过 ASM 读取该方法的字节码，逐条解析指令，重建表达式树。

### 字节码示例

```java
// 源码: u -> u.getAge() > 18
// 编译后生成 lambda$main$0 方法:

ALOAD_0                    // 加载参数 u
INVOKEVIRTUAL getAge()I    // 调用 getter → PropertyExpression("age")
BIPUSH 18                  // 压入常量 → ConstantExpression(18)
IF_ICMPLE L1               // 比较（跳过语义取反 → GT）
ICONST_1                   // true
GOTO L2
L1: ICONST_0               // false
L2: IRETURN
```

### 解析流程

```
Lambda 表达式: u -> u.getAge() > 18
    ↓
SerializedLambda → implMethodName = "lambda$main$0"
    ↓
Class.forName → 加载 .class 字节码
    ↓
ASM ClassReader → MethodVisitor
    ↓
逐条解析:
  ALOAD_0        → push PARAM_0
  INVOKEVIRTUAL  → push PropertyExpression("age")
  BIPUSH 18      → push ConstantExpression(18)
  IF_ICMPLE      → pop 两个值, pendingOperator = GT
  ICONST_1/0     → 布尔返回模式
    ↓
BinaryExpression(Property("age"), GT, Constant(18))
```

## 实现代码

```java
public class BytecodeLambdaParser {

    public <T> Expression parse(SerializablePredicate<T> predicate, Class<T> entityClass) {
        // Step 1: 获取 SerializedLambda
        SerializedLambda lambda = toSerializedLambda(predicate);
        String implClassName = lambda.getImplClass().replace('/', '.');
        String implMethodName = lambda.getImplMethodName();

        // Step 2: 加载类的字节码
        byte[] classBytes = loadClassBytes(implClassName);

        // Step 3: 用 ASM 解析目标方法
        LambdaMethodVisitor visitor = new LambdaMethodVisitor(entityClass);
        ClassReader cr = new ClassReader(classBytes);
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name,
                                             String descriptor, String signature,
                                             String[] exceptions) {
                if (name.equals(implMethodName)) {
                    return visitor; // 找到目标方法，返回自定义 Visitor
                }
                return null;
            }
        }, ClassReader.SKIP_DEBUG);

        return visitor.getResult();
    }

    /**
     * 自定义 MethodVisitor — 逐条解析字节码指令。
     */
    private class LambdaMethodVisitor extends MethodVisitor {
        private final List<Object> stack = new ArrayList<>();
        private Expression result;
        private Operator pendingOperator;

        @Override
        public void visitMethodInsn(int opcode, String owner, String name,
                                     String descriptor, boolean isInterface) {
            // getter 调用: INVOKEVIRTUAL getAge()I
            if (opcode == Opcodes.INVOKEVIRTUAL
                && descriptor.startsWith("()") && !descriptor.equals("()V")) {
                String propName = resolvePropertyName(name);
                stack.add(new PropertyExpression(propName, Object.class));
            }
        }

        @Override
        public void visitIntInsn(int opcode, int operand) {
            // BIPUSH 18
            stack.add(new ConstantExpression(operand, int.class));
        }

        @Override
        public void visitJumpInsn(int opcode, Label label) {
            // IF_ICMPLE → 取反为 GT
            pendingOperator = switch (opcode) {
                case Opcodes.IF_ICMPEQ -> Operator.NE;
                case Opcodes.IF_ICMPNE -> Operator.EQ;
                case Opcodes.IF_ICMPLT -> Operator.GE;
                case Opcodes.IF_ICMPGE -> Operator.LT;
                case Opcodes.IF_ICMPGT -> Operator.LE;
                case Opcodes.IF_ICMPLE -> Operator.GT;
                default -> null;
            };
        }

        @Override
        public void visitEnd() {
            // 组装最终结果
            if (pendingOperator != null && stack.size() >= 2) {
                Object right = stack.remove(stack.size() - 1);
                Object left = stack.remove(stack.size() - 1);
                if (left instanceof PropertyExpression pe
                    && right instanceof ConstantExpression ce) {
                    result = new BinaryExpression(pe, pendingOperator, ce);
                }
            }
        }
    }
}
```

## JDK 兼容性问题

### 自动拆箱

JDK 26 的字节码包含自动拆箱操作：

```
ALOAD_0
INVOKEVIRTUAL getAge()Ljava/lang/Integer;  // 返回 Integer（包装类）
INVOKEVIRTUAL intValue()I                   // 自动拆箱！
BIPUSH 18
IF_ICMPLE L1
```

`intValue()` 会被误判为 getter。需要排除拆箱方法：

```java
boolean isUnboxing = ("intValue".equals(name) || "longValue".equals(name))
    && descriptor.startsWith("()") && owner.startsWith("java/lang/");
```

### 风险

- 依赖 JVM 字节码结构（不同 JVM 实现可能不同）
- JDK 升级可能改变编译器生成的字节码
- `javac` 和 `ecj`（Eclipse）生成的字节码可能不同

## 下一步

- [06-Javac Plugin 解析 Lambda](06-JavacPlugin解析Lambda.md) — 更优雅的编译期方案
- [08-为什么 EF Core 比 Java ORM 优雅](08-为什么EFCore比JavaORM优雅.md)
