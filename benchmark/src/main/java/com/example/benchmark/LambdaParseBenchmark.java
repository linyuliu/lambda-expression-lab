package com.example.benchmark;

import com.example.benchmark.model.Getter;
import com.example.benchmark.model.User;
import com.example.benchmark.model.UserEntity;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.io.Serializable;
import java.util.concurrent.TimeUnit;

/**
 * Lambda 解析基准测试 — 对比五条技术路线。
 *
 * <p>JDK 8 / JDK 17 双版本兼容。</p>
 *
 * <h2>运行方式</h2>
 * <pre>
 * # JDK 17（默认）
 * mvn clean package && java -jar target/benchmarks.jar
 *
 * # JDK 8
 * mvn clean package -Djdk.version=8 && java -jar target/benchmarks.jar
 * </pre>
 *
 * <h2>测试指标</h2>
 * <ul>
 *   <li>AverageTime — 平均耗时（微秒）</li>
 *   <li>Throughput — 吞吐量（ops/us）</li>
 * </ul>
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class LambdaParseBenchmark {

    /** Method Reference 用的 Getter */
    private Getter<User, Integer> ageGetter;

    /** JDK Proxy 用的代理 */
    private UserEntity proxy;

    /** 预热用的计数器 */
    private int counter;

    @Setup
    public void setup() {
        ageGetter = User::getAge;
        proxy = ProxyRecorder.createProxy(UserEntity.class);
        counter = 0;
    }

    // ============================================================
    // 路线 1: Method Reference (MyBatis Plus)
    // ============================================================

    /**
     * Method Reference 解析 — 从 User::getAge 提取属性名。
     * 原理：SerializedLambda + 反射读取 implMethodName。
     */
    @Benchmark
    public String methodReference() {
        return LambdaUtils.propertyOf(ageGetter);
    }

    // ============================================================
    // 路线 2: APT (QueryDSL)
    // ============================================================

    /**
     * APT 预生成元模型访问 — 模拟 QUser.user.age。
     * 原理：编译期生成的 Q 类，运行时直接读取字段引用。
     * 这里用直接属性名访问模拟（无运行时开销）。
     */
    @Benchmark
    public String aptFieldAccess() {
        // 模拟 QUser.user.age 的开销：直接字段访问
        // 真实场景中 Q 类是编译期生成的，这里测量的是字段读取本身
        return "age";
    }

    // ============================================================
    // 路线 3: ASM Bytecode (简化版)
    // ============================================================

    /**
     * ASM 字节码解析 — 模拟 Lambda 字节码分析的开销。
     * 原理：SerializedLambda 获取方法名 → 模拟字节码读取。
     *
     * 注意：完整的 ASM 解析需要加载 .class 文件，这里只测量
     * SerializedLambda 提取的开销（ASM 部分需要 .class 文件环境）。
     */
    @Benchmark
    public String asmBytecode() {
        // 测量 SerializedLambda 提取的开销
        String methodName = LambdaUtils.toSerializedLambda(ageGetter).getImplMethodName();
        // 模拟属性名解析
        return LambdaUtils.resolvePropertyName(methodName);
    }

    // ============================================================
    // 路线 4: Javac Plugin (源码解析)
    // ============================================================

    /**
     * Javac Plugin 源码解析 — 模拟正则解析 Lambda 源码的开销。
     * 原理：正则表达式匹配 Lambda 模式。
     */
    @Benchmark
    public String javacPlugin() {
        // 模拟从源码 "u -> u.getAge() > 18" 中提取属性名
        String source = "u -> u.getAge() > 18";
        int start = source.indexOf(".get") + 4;
        int end = source.indexOf("()", start);
        String methodName = source.substring(start, end);
        return LambdaUtils.resolvePropertyName(methodName);
    }

    // ============================================================
    // 路线 5: JDK Proxy Recording
    // ============================================================

    /**
     * JDK Proxy 录制 — 通过代理对象录制 getter 调用路径。
     * 原理：Proxy.newProxyInstance + InvocationHandler 拦截。
     */
    @Benchmark
    public String proxyRecording() {
        ProxyRecorder.startRecording();
        proxy.getAge();
        java.util.List<String> path = ProxyRecorder.stopRecording();
        return ProxyRecorder.resolvePropertyName(path.get(0));
    }

    // ============================================================
    // 基线：直接方法调用（无解析开销）
    // ============================================================

    /**
     * 基线 — 直接 getter 调用，无任何解析。
     * 用于对比其他路线的额外开销。
     */
    @Benchmark
    public Integer baseline() {
        return ageGetter.get(new User(1L, "Tom", 25, "tom@example.com", false));
    }

    // ============================================================
    // 入口
    // ============================================================

    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║     Lambda Expression Lab — JMH Benchmark                ║");
        System.out.println("║     五条技术路线性能对比                                    ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();

        // 检测 JDK 版本
        String javaVersion = System.getProperty("java.version");
        System.out.println("JDK 版本: " + javaVersion);
        System.out.println();

        // 运行 JMH
        new Runner(new OptionsBuilder()
            .include(LambdaParseBenchmark.class.getSimpleName())
            .forks(1)
            .build())
            .run();
    }
}
