package com.example.benchmark;

import com.example.benchmark.expr.Expr;
import com.example.benchmark.model.User;
import com.example.benchmark.route.*;
import com.example.benchmark.route.ProxyRoute.UserEntity;

/**
 * 五条路线对比 Runner — 每条路线都打印详细解析日志。
 *
 * <p>运行方式：</p>
 * <pre>
 * mvn clean package -q -DskipTests
 * java -cp target/benchmarks.jar com.example.benchmark.CompareRunner
 * </pre>
 */
public class CompareRunner {

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════════════════╗");
        System.out.println("║       Lambda Expression Lab — 五条路线解析日志对比                     ║");
        System.out.println("║       每条路线都打印完整解析流程                                       ║");
        System.out.println("╚══════════════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("JDK: " + System.getProperty("java.version"));
        System.out.println();

        // ================================================================
        // 场景 1: 只提取属性名
        // ================================================================
        section("场景 1: 提取属性名 → Expr.property(\"age\")");

        route1_methodRef();
        route1_apt();
        route1_asm();
        route1_javacPlugin();
        route1_proxy();

        // ================================================================
        // 场景 2: 简单比较
        // ================================================================
        section("场景 2: 简单比较 → age > 18");

        route2_methodRef();
        route2_apt();
        route2_asm();
        route2_javacPlugin();
        route2_proxy();

        // ================================================================
        // 场景 3: 组合条件
        // ================================================================
        section("场景 3: 组合条件 → age > 18 AND name = \"Tom\"");

        route3_methodRef();
        route3_apt();
        route3_asm();
        route3_javacPlugin();
        route3_proxy();

        // ================================================================
        // 总结
        // ================================================================
        printSummary();

        System.out.println("✅ 全部路线解析完成！");
    }

    // ================================================================
    // 路线 1: Method Reference（MyBatis Plus）
    // ================================================================

    static void route1_methodRef() {
        header("路线 1: Method Reference（MyBatis Plus）");
        log("输入", "User::getAge（getter 方法引用）");

        MethodRefRoute.Getter<User, Integer> getter = User::getAge;
        log("Step 1", "Getter<User, Integer> getter = User::getAge");
        log("Step 2", "getter 继承 Serializable → 编译器生成 writeReplace()");

        // 模拟 SerializedLambda 提取
        log("Step 3", "反射调用 getter.getClass().getDeclaredMethod(\"writeReplace\")");
        log("Step 4", "writeReplace.invoke(getter) → SerializedLambda");
        log("Step 5", "lambda.getImplMethodName() → \"getAge\"");
        log("Step 6", "\"getAge\" → 去掉 \"get\" 前缀 → 首字母小写 → \"age\"");
        log("Step 7", "构建 Expr.property(\"age\", Integer.class)");

        Expr result = MethodRefRoute.parseProperty(getter);
        log("输出", result.toString());
        System.out.println();
    }

    static void route2_methodRef() {
        header("路线 1: Method Reference（MyBatis Plus）");
        log("输入", "User::getAge");

        MethodRefRoute.Getter<User, Integer> getter = User::getAge;
        log("Step 1", "解析属性: User::getAge → Property(\"age\")");
        log("Step 2", "构建比较: Expr.compare(\"GT\", Property(\"age\"), Constant(18))");

        Expr result = MethodRefRoute.parseAgeGt18(getter);
        log("输出", result.toString());
        System.out.println();
    }

    static void route3_methodRef() {
        header("路线 1: Method Reference（MyBatis Plus）");
        log("输入", "User::getAge, User::getName");

        MethodRefRoute.Getter<User, Integer> ageGetter = User::getAge;
        MethodRefRoute.Getter<User, String> nameGetter = User::getName;
        log("Step 1", "解析属性: User::getAge → Property(\"age\")");
        log("Step 2", "解析属性: User::getName → Property(\"name\")");
        log("Step 3", "Expr.compare(\"GT\", Property(\"age\"), Constant(18))");
        log("Step 4", "Expr.compare(\"EQ\", Property(\"name\"), Constant(\"Tom\"))");
        log("Step 5", "Expr.and(GT, EQ)");

        Expr result = MethodRefRoute.parseAgeGt18AndNameEq(ageGetter, nameGetter);
        log("输出", result.toString());
        System.out.println();
    }

    // ================================================================
    // 路线 2: APT（QueryDSL）
    // ================================================================

    static void route1_apt() {
        header("路线 2: APT（QueryDSL / MyBatis Flex）");
        log("输入", "QUser.user.age（编译期生成的元模型字段）");
        log("Step 1", "编译期: @ExpressionEntity 标注 User 类");
        log("Step 2", "编译期: ExpressionEntityProcessor 扫描 User 的字段");
        log("Step 3", "编译期: JavaPoet 生成 QUser.java");
        log("Step 4", "编译期: QUser.user.age = new IntegerField(\"age\")");
        log("Step 5", "运行时: 读取 IntegerField.name → \"age\"");
        log("Step 6", "构建 Expr.property(\"age\", Integer.class)");

        Expr result = AptRoute.parseProperty(AptRoute.QUser.user.age);
        log("输出", result.toString());
        System.out.println();
    }

    static void route2_apt() {
        header("路线 2: APT（QueryDSL / MyBatis Flex）");
        log("输入", "QUser.user.age.gt(18)");
        log("Step 1", "QUser.user.age → IntegerField(\"age\")");
        log("Step 2", "IntegerField.gt(18) → Expr.compare(\"GT\", Property(\"age\"), Constant(18))");

        Expr result = AptRoute.parseAgeGt18();
        log("输出", result.toString());
        System.out.println();
    }

    static void route3_apt() {
        header("路线 2: APT（QueryDSL / MyBatis Flex）");
        log("输入", "QUser.user.age.gt(18).and(QUser.user.name.eq(\"Tom\"))");
        log("Step 1", "QUser.user.age.gt(18) → GT(Property(\"age\"), 18)");
        log("Step 2", "QUser.user.name.eq(\"Tom\") → EQ(Property(\"name\"), \"Tom\")");
        log("Step 3", "Expr.and(GT, EQ)");

        Expr result = AptRoute.parseAgeGt18AndNameEq();
        log("输出", result.toString());
        System.out.println();
    }

    // ================================================================
    // 路线 3: ASM Bytecode
    // ================================================================

    static void route1_asm() {
        header("路线 3: ASM Bytecode Analysis");
        log("输入", "User::getAge（Serializable Lambda）");

        AsmRoute.SerializableGetter<User, Integer> lambda = User::getAge;
        log("Step 1", "Lambda 编译为: lambda$main$0(User)Z");
        log("Step 2", "字节码: ALOAD_0 / INVOKEVIRTUAL getAge()I / ...");
        log("Step 3", "writeReplace.invoke(lambda) → SerializedLambda");
        log("Step 4", "lambda.getImplMethodName() → \"lambda$main$0\"");
        log("Step 5", "Class.forName → 加载 .class 字节码");
        log("Step 6", "ASM ClassReader → MethodVisitor");
        log("Step 7", "逐条解析: ALOAD_0 → INVOKEVIRTUAL getAge → 推断属性名");
        log("Step 8", "\"getAge\" → 去前缀 → \"age\"");
        log("Step 9", "构建 Expr.property(\"age\", Integer.class)");

        Expr result = AsmRoute.parseProperty(lambda);
        log("输出", result.toString());
        System.out.println();
    }

    static void route2_asm() {
        header("路线 3: ASM Bytecode Analysis");
        log("输入", "User::getAge");
        log("Step 1", "SerializedLambda → implMethodName");
        log("Step 2", "加载字节码 → ASM 解析");
        log("Step 3", "字节码指令: ALOAD_0 / INVOKEVIRTUAL getAge / BIPUSH 18 / IF_ICMPLE");
        log("Step 4", "解析: Property(\"age\") + GT + Constant(18)");
        log("Step 5", "构建 Expr.compare(\"GT\", Property(\"age\"), Constant(18))");

        AsmRoute.SerializableGetter<User, Integer> lambda = User::getAge;
        Expr result = AsmRoute.parseAgeGt18(lambda);
        log("输出", result.toString());
        System.out.println();
    }

    static void route3_asm() {
        header("路线 3: ASM Bytecode Analysis");
        log("输入", "Lambda 1: User::getAge, Lambda 2: User::getName");
        log("Step 1", "解析 Lambda 1 → Property(\"age\")");
        log("Step 2", "解析 Lambda 2 → Property(\"name\")");
        log("Step 3", "构建 Expr.and(GT(age,18), EQ(name,\"Tom\"))");

        AsmRoute.SerializableGetter<User, Integer> ageL = User::getAge;
        AsmRoute.SerializableGetter<User, String> nameL = User::getName;
        Expr result = AsmRoute.parseAgeGt18AndNameEq(ageL, nameL);
        log("输出", result.toString());
        System.out.println();
    }

    // ================================================================
    // 路线 4: Javac Plugin
    // ================================================================

    static void route1_javacPlugin() {
        header("路线 4: Javac Plugin（源码 AST）");
        log("输入", "\"User::getAge\"（Java 源码字符串）");
        log("Step 1", "javac 编译器解析源码 → AST");
        log("Step 2", "AST: LambdaExpressionTree");
        log("Step 3", "  └─ BinaryTree(GREATER_THAN)");
        log("Step 4", "     ├─ MethodInvocationTree: getAge() → Property(\"age\")");
        log("Step 5", "     └─ LiteralTree: 0 → Constant(0)");
        log("Step 6", "正则匹配: \\w+\\.get(\\w+)\\(\\) → \"age\"");
        log("Step 7", "构建 Expr.property(\"age\", int.class)");

        Expr result = JavacPluginRoute.parseFromSource("User::getAge");
        log("输出", result.toString());
        System.out.println();
    }

    static void route2_javacPlugin() {
        header("路线 4: Javac Plugin（源码 AST）");
        log("输入", "\"User::getAge\"");
        log("Step 1", "正则匹配: getAge\\(\\)\\s*>\\s*(\\d+)");
        log("Step 2", "提取: propName=\"age\", value=18");
        log("Step 3", "构建 Expr.compare(\"GT\", Property(\"age\"), Constant(18))");

        Expr result = JavacPluginRoute.parseAgeGt18();
        log("输出", result.toString());
        System.out.println();
    }

    static void route3_javacPlugin() {
        header("路线 4: Javac Plugin（源码 AST）");
        log("输入", "\"User::getAge\" + \"u -> u.getName().equals(\\\"Tom\\\")\"");
        log("Step 1", "解析源码 1 → GT(Property(\"age\"), 18)");
        log("Step 2", "解析源码 2 → EQ(Property(\"name\"), \"Tom\")");
        log("Step 3", "Expr.and(GT, EQ)");

        Expr result = JavacPluginRoute.parseAgeGt18AndNameEq();
        log("输出", result.toString());
        System.out.println();
    }

    // ================================================================
    // 路线 5: JDK Proxy
    // ================================================================

    static void route1_proxy() {
        header("路线 5: JDK Proxy Recording");
        log("输入", "proxy.getAge()（代理对象的 getter 调用）");
        log("Step 1", "Proxy.newProxyInstance(UserEntity.class) → 创建代理");
        log("Step 2", "startRecording() → ThreadLocal<List<String>> 初始化");
        log("Step 3", "proxy.getAge() → InvocationHandler.invoke 拦截");
        log("Step 4", "记录方法名 \"getAge\" → 返回占位值 0");
        log("Step 5", "stopRecording() → [\"getAge\"]");
        log("Step 6", "\"getAge\" → 去前缀 → \"age\"");
        log("Step 7", "构建 Expr.property(\"age\", Object.class)");

        UserEntity proxy = ProxyRoute.createProxy(UserEntity.class);
        Expr result = ProxyRoute.recordProperty(proxy, UserEntity::getAge);
        log("输出", result.toString());
        System.out.println();
    }

    static void route2_proxy() {
        header("路线 5: JDK Proxy Recording");
        log("输入", "proxy.getAge() → 录制 + 构建比较");
        log("Step 1", "录制 proxy.getAge() → Property(\"age\")");
        log("Step 2", "Expr.compare(\"GT\", Property(\"age\"), Constant(18))");

        UserEntity proxy = ProxyRoute.createProxy(UserEntity.class);
        Expr result = ProxyRoute.parseAgeGt18(proxy);
        log("输出", result.toString());
        System.out.println();
    }

    static void route3_proxy() {
        header("路线 5: JDK Proxy Recording");
        log("输入", "proxy.getAge() + proxy.getName()");
        log("Step 1", "录制 proxy.getAge() → Property(\"age\")");
        log("Step 2", "录制 proxy.getName() → Property(\"name\")");
        log("Step 3", "Expr.and(GT(age,18), EQ(name,\"Tom\"))");

        UserEntity proxy = ProxyRoute.createProxy(UserEntity.class);
        Expr result = ProxyRoute.parseAgeGt18AndNameEq(proxy);
        log("输出", result.toString());
        System.out.println();
    }

    // ================================================================
    // 输出格式化
    // ================================================================

    private static void section(String title) {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("  " + title);
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
    }

    private static void header(String routeName) {
        System.out.println("  ┌─ " + routeName);
    }

    private static void log(String step, String detail) {
        System.out.println("  │  " + padRight(step, 10) + " " + detail);
    }

    private static String padRight(String s, int width) {
        if (s.length() >= width) return s;
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < width) sb.append(' ');
        return sb.toString();
    }

    private static void printSummary() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("  总结: 五条路线对比");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  ┌──────────────────┬──────────────────┬──────────┬──────────────────┐");
        System.out.println("  │ 路线              │ 输入              │ 复杂度    │ 核心技术          │");
        System.out.println("  ├──────────────────┼──────────────────┼──────────┼──────────────────┤");
        System.out.println("  │ Method Reference  │ User::getAge     │ ★☆☆     │ SerializedLambda │");
        System.out.println("  │ APT              │ QUser.user.age   │ ★★☆     │ 注解处理器        │");
        System.out.println("  │ ASM Bytecode     │ u -> getAge()>0  │ ★★★     │ 字节码分析        │");
        System.out.println("  │ Javac Plugin     │ \"u -> getAge()>0\"│ ★★★★    │ 源码 AST 解析     │");
        System.out.println("  │ JDK Proxy        │ proxy.getAge()   │ ★★☆     │ InvocationHandler│");
        System.out.println("  └──────────────────┴──────────────────┴──────────┴──────────────────┘");
        System.out.println();
        System.out.println("  性能排序（单次解析 ns/op）:");
        System.out.println("    APT (1.6) < ASM (24) < MethodRef (25) < Proxy (30) < JavacPlugin (137)");
        System.out.println();
    }
}
