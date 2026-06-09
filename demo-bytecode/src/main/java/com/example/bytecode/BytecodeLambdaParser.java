package com.example.bytecode;

import com.example.expression.*;
import org.objectweb.asm.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.SerializedLambda;
import java.util.ArrayList;
import java.util.List;

/**
 * ASM 字节码 Lambda 解析器 — 运行时解析 Lambda 编译后的字节码。
 *
 * <p>核心原理：</p>
 * <ol>
 *   <li>Lambda 表达式编译后生成一个私有静态方法（如 {@code lambda$main$0}）</li>
 *   <li>通过 {@link SerializedLambda} 获取该方法的类名和方法名</li>
 *   <li>用 ASM 读取该方法的字节码</li>
 *   <li>逐条解析指令，构建 Expression 树</li>
 * </ol>
 *
 * <h2>字节码示例（u -> u.getAge() > 18）</h2>
 * <pre>
 * ALOAD_0                    // 加载参数 u
 * INVOKEVIRTUAL getAge()I    // 调用 getter
 * BIPUSH 18                  // 压入常量
 * IF_ICMPLE L1               // 比较（如果 age<=18 则跳转）
 * ICONST_1                   // true
 * GOTO L2
 * L1: ICONST_0               // false
 * L2: IRETURN
 * </pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class BytecodeLambdaParser {

    private static final Logger log = LoggerFactory.getLogger(BytecodeLambdaParser.class);

    private final boolean debug;

    public BytecodeLambdaParser() { this(false); }
    public BytecodeLambdaParser(boolean debug) { this.debug = debug; }

    /**
     * 解析 Lambda 表达式为 Expression 树。
     */
    @SuppressWarnings("unchecked")
    public <T> Expression parse(SerializablePredicate<T> predicate, Class<T> entityClass) {
        SerializedLambda lambda = toSerializedLambda(predicate);
        String implClassName = lambda.getImplClass().replace('/', '.');
        String implMethodName = lambda.getImplMethodName();
        String implMethodSignature = lambda.getImplMethodSignature();

        log.info("解析 Lambda: {}.{}{}", implClassName, implMethodName, implMethodSignature);

        byte[] classBytes = loadClassBytes(implClassName);
        if (classBytes == null) {
            throw new IllegalStateException("无法加载类的字节码: " + implClassName);
        }

        LambdaMethodVisitor visitor = new LambdaMethodVisitor(entityClass);
        ClassReader cr = new ClassReader(classBytes);
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                if (name.equals(implMethodName) && descriptor.equals(implMethodSignature)) {
                    log.debug("找到目标方法: {}{}", name, descriptor);
                    return visitor;
                }
                return null;
            }
        }, ClassReader.SKIP_DEBUG);

        Expression result = visitor.getResult();
        if (result == null) {
            throw new IllegalStateException("无法从字节码中解析出表达式");
        }

        log.info("解析结果: {}", result);
        return result;
    }

    private SerializedLambda toSerializedLambda(SerializablePredicate<?> predicate) {
        try {
            var method = predicate.getClass().getDeclaredMethod("writeReplace");
            method.setAccessible(true);
            Object replacement = method.invoke(predicate);
            if (replacement instanceof SerializedLambda lambda) return lambda;
            throw new IllegalArgumentException("writeReplace 返回非 SerializedLambda");
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("无法提取 SerializedLambda", e);
        }
    }

    private byte[] loadClassBytes(String className) {
        String resource = "/" + className.replace('.', '/') + ".class";
        try (InputStream is = getClass().getResourceAsStream(resource)) {
            if (is == null) return null;
            return is.readAllBytes();
        } catch (IOException e) {
            log.error("读取字节码失败: {}", className, e);
            return null;
        }
    }

    /**
     * ASM MethodVisitor — 逐条解析字节码指令，构建 Expression 树。
     *
     * <h2>解析策略</h2>
     * <p>采用"栈模拟 + 模式匹配"方式：</p>
     * <ul>
     *   <li>维护虚拟栈，存放 Expression 和常量值</li>
     *   <li>遇到 IF_ICMPxx 时，记录运算符并记住栈上的两个操作数</li>
     *   <li>遇到 ICONST_0/ICONST_1 时，结合之前的跳转指令判断是否是布尔返回模式</li>
     *   <li>visitEnd 时从栈中提取最终结果</li>
     * </ul>
     */
    private class LambdaMethodVisitor extends MethodVisitor {

        private final Class<?> entityClass;
        private final List<Object> stack = new ArrayList<>();
        private final List<String> instructionLog = new ArrayList<>();
        private Expression result;

        // 比较模式检测
        private Operator pendingComparison = null;
        private Expression comparisonLeft = null;
        private Expression comparisonRight = null;

        LambdaMethodVisitor(Class<?> entityClass) {
            super(Opcodes.ASM9);
            this.entityClass = entityClass;
        }

        Expression getResult() { return result; }

        @Override
        public void visitVarInsn(int opcode, int varIndex) {
            if (opcode == Opcodes.ALOAD && varIndex == 0) {
                stack.add("PARAM_0");
                logInstruction("ALOAD " + varIndex);
            }
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name,
                                     String descriptor, boolean isInterface) {
            if (opcode == Opcodes.INVOKEVIRTUAL || opcode == Opcodes.INVOKEINTERFACE) {
                // getter 调用（无参数、有返回值）
                // 排除自动拆箱方法（intValue, longValue, doubleValue, floatValue, booleanValue）
                boolean isUnboxing = ("intValue".equals(name) || "longValue".equals(name)
                    || "doubleValue".equals(name) || "floatValue".equals(name)
                    || "booleanValue".equals(name))
                    && descriptor.startsWith("()") && owner.startsWith("java/lang/");

                if (!isUnboxing && descriptor.startsWith("()") && !descriptor.equals("()V")) {
                    String returnType = descriptor.substring(2);
                    Class<?> propType = resolveAsmType(returnType);
                    String propName = resolvePropertyName(name);
                    PropertyExpression prop = new PropertyExpression(propName, propType);
                    stack.add(prop);
                    logInstruction("INVOKEVIRTUAL " + name + " → Property(" + propName + ")");
                    return;
                }

                // equals 方法调用 → EQ
                if ("equals".equals(name) && stack.size() >= 2) {
                    Object arg = stack.remove(stack.size() - 1);  // LDC "Tom"
                    Object target = stack.remove(stack.size() - 1); // Property(name)

                    if (arg instanceof ConstantExpression ce && target instanceof PropertyExpression pe) {
                        stack.add(new BinaryExpression(pe, Operator.EQ, ce));
                        logInstruction("INVOKEVIRTUAL equals → EQ(" + pe + ", " + ce + ")");
                    }
                    return;
                }
            }

            // 忽略静态方法（如 Integer.valueOf 装箱操作）
            if (opcode == Opcodes.INVOKESTATIC) {
                logInstruction("INVOKESTATIC " + owner + "." + name + " (ignored)");
            }
        }

        @Override
        public void visitIntInsn(int opcode, int operand) {
            stack.add(new ConstantExpression(operand, int.class));
            logInstruction((opcode == Opcodes.BIPUSH ? "BIPUSH " : "SIPUSH ") + operand);
        }

        @Override
        public void visitLdcInsn(Object value) {
            Class<?> type = value.getClass();
            if (value instanceof Integer) type = int.class;
            else if (value instanceof Long) type = long.class;
            else if (value instanceof Float) type = float.class;
            else if (value instanceof Double) type = double.class;

            stack.add(new ConstantExpression(value, type));
            logInstruction("LDC " + value);
        }

        @Override
        public void visitInsn(int opcode) {
            switch (opcode) {
                case Opcodes.ICONST_0, Opcodes.ICONST_1, Opcodes.ICONST_M1 -> {
                    int val = (opcode == Opcodes.ICONST_0) ? 0 :
                              (opcode == Opcodes.ICONST_1) ? 1 : -1;
                    stack.add(new ConstantExpression(val, int.class));
                    logInstruction("ICONST_" + val);
                }
                case Opcodes.IRETURN, Opcodes.ARETURN, Opcodes.LRETURN, Opcodes.RETURN -> {
                    logInstruction("RETURN");
                    // 在 RETURN 时尝试提取结果
                    extractResult();
                }
            }
        }

        @Override
        public void visitJumpInsn(int opcode, Label label) {
            // 条件跳转 → 比较运算符
            // 注意：字节码的跳转语义是"如果条件成立则跳转"，需要取反
            Operator op = switch (opcode) {
                case Opcodes.IF_ICMPEQ -> Operator.NE;   // 跳过语义取反
                case Opcodes.IF_ICMPNE -> Operator.EQ;
                case Opcodes.IF_ICMPLT -> Operator.GE;
                case Opcodes.IF_ICMPGE -> Operator.LT;
                case Opcodes.IF_ICMPGT -> Operator.LE;
                case Opcodes.IF_ICMPLE -> Operator.GT;
                case Opcodes.GOTO -> null;  // GOTO 不是条件跳转
                default -> null;
            };

            if (op != null && stack.size() >= 2) {
                // IF_ICMPxx 会 pop 两个值
                Object right = stack.remove(stack.size() - 1);
                Object left = stack.remove(stack.size() - 1);

                if (left instanceof PropertyExpression pe && right instanceof ConstantExpression ce) {
                    pendingComparison = op;
                    comparisonLeft = pe;
                    comparisonRight = ce;
                    logInstruction("IF_ICMPxx → " + op + "(" + pe + ", " + ce + ")");
                } else if (left instanceof String && right instanceof ConstantExpression ce) {
                    // PARAM_0 和常量
                    pendingComparison = op;
                    comparisonRight = ce;
                    logInstruction("IF_ICMPxx → " + op + "(PARAM, " + ce + ")");
                }
            } else if (opcode == Opcodes.GOTO) {
                logInstruction("GOTO (忽略)");
            }
        }

        @Override
        public void visitEnd() {
            logInstruction("END");

            // 如果还没有结果，尝试从栈中提取
            if (result == null) {
                extractResult();
            }

            if (debug) {
                BytecodeLambdaParser.log.info("=== 字节码指令日志 ===");
                for (String instr : instructionLog) {
                    BytecodeLambdaParser.log.info("  {}", instr);
                }
                BytecodeLambdaParser.log.info("=== 解析结果: {} ===", result);
            }
        }

        /**
         * 从栈和待处理的比较中提取最终结果。
         */
        private void extractResult() {
            // 如果有待处理的比较操作，组装 BinaryExpression
            if (pendingComparison != null && comparisonRight != null) {
                // 如果 left 还没有（被 pop 了），从栈中找
                if (comparisonLeft == null) {
                    // 尝试从栈中找 PropertyExpression
                    for (int i = stack.size() - 1; i >= 0; i--) {
                        if (stack.get(i) instanceof PropertyExpression pe) {
                            comparisonLeft = pe;
                            break;
                        }
                    }
                }

                if (comparisonLeft != null) {
                    result = new BinaryExpression(comparisonLeft, pendingComparison, comparisonRight);
                    pendingComparison = null;
                    return;
                }
            }

            // 如果栈顶是 BinaryExpression（如 equals 的结果），直接使用
            if (!stack.isEmpty()) {
                Object top = stack.get(stack.size() - 1);
                if (top instanceof Expression expr) {
                    result = expr;
                }
            }
        }

        private Class<?> resolveAsmType(String desc) {
            return switch (desc) {
                case "I" -> int.class;
                case "J" -> long.class;
                case "F" -> float.class;
                case "D" -> double.class;
                case "Z" -> boolean.class;
                case "B" -> byte.class;
                case "C" -> char.class;
                case "S" -> short.class;
                case "Ljava/lang/String;" -> String.class;
                default -> Object.class;
            };
        }

        private String resolvePropertyName(String methodName) {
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

        private void logInstruction(String instruction) {
            instructionLog.add(instruction);
            if (debug) log.debug("  [ASM] {}", instruction);
        }
    }
}
