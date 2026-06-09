package com.example.benchmark;

import com.example.benchmark.expr.Expr;
import com.example.benchmark.model.User;
import com.example.benchmark.route.*;
import com.example.benchmark.route.ProxyRoute.UserEntity;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.concurrent.TimeUnit;

/**
 * Lambda 解析基准测试 — 五条路线等价对比。
 *
 * <p>三条场景，难度递增：</p>
 * <ol>
 *   <li>property — 只提取属性名</li>
 *   <li>simpleExpr — 构建 age > 18</li>
 *   <li>compositeExpr — 构建 age > 18 AND name = "Tom"</li>
 * </ol>
 *
 * <p>每条路线做等价工作，最终都产出 {@link Expr} 对象。</p>
 *
 * <h2>运行</h2>
 * <pre>
 * mvn clean package && java -jar target/benchmarks.jar
 * </pre>
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
@Fork(2)
public class LambdaParseBenchmark {

    // Method Reference 用
    private MethodRefRoute.Getter<User, Integer> ageGetter;
    private MethodRefRoute.Getter<User, String> nameGetter;

    // ASM 用
    private AsmRoute.SerializablePredicate<User> ageLambda;
    private AsmRoute.SerializablePredicate<User> nameLambda;

    // Proxy 用
    private UserEntity proxy;

    @Setup
    public void setup() {
        ageGetter = User::getAge;
        nameGetter = User::getName;
        ageLambda = u -> u.getAge() > 0;
        nameLambda = u -> u.getName() != null;
        proxy = ProxyRoute.createProxy(UserEntity.class);
    }

    // ================================================================
    // 场景 1: 只提取属性名 → Expr.property
    // ================================================================

    @Benchmark
    public Expr property_methodRef() {
        return MethodRefRoute.parseProperty(ageGetter);
    }

    @Benchmark
    public Expr property_apt() {
        return AptRoute.parseProperty(AptRoute.QUser.user.age);
    }

    @Benchmark
    public Expr property_asm() {
        return AsmRoute.parseProperty(ageLambda);
    }

    @Benchmark
    public Expr property_javacPlugin() {
        return JavacPluginRoute.parseFromSource("u -> u.getAge() > 0");
    }

    @Benchmark
    public Expr property_proxy() {
        return ProxyRoute.recordProperty(proxy, UserEntity::getAge);
    }

    // ================================================================
    // 场景 2: 简单比较 age > 18 → Expr.compare
    // ================================================================

    @Benchmark
    public Expr simpleExpr_methodRef() {
        return MethodRefRoute.parseAgeGt18(ageGetter);
    }

    @Benchmark
    public Expr simpleExpr_apt() {
        return AptRoute.parseAgeGt18();
    }

    @Benchmark
    public Expr simpleExpr_asm() {
        return AsmRoute.parseAgeGt18(ageLambda);
    }

    @Benchmark
    public Expr simpleExpr_javacPlugin() {
        return JavacPluginRoute.parseAgeGt18();
    }

    @Benchmark
    public Expr simpleExpr_proxy() {
        return ProxyRoute.parseAgeGt18(proxy);
    }

    // ================================================================
    // 场景 3: 组合条件 age > 18 AND name = "Tom" → Expr.and
    // ================================================================

    @Benchmark
    public Expr compositeExpr_methodRef() {
        return MethodRefRoute.parseAgeGt18AndNameEq(ageGetter, nameGetter);
    }

    @Benchmark
    public Expr compositeExpr_apt() {
        return AptRoute.parseAgeGt18AndNameEq();
    }

    @Benchmark
    public Expr compositeExpr_asm() {
        return AsmRoute.parseAgeGt18AndNameEq(ageLambda, nameLambda);
    }

    @Benchmark
    public Expr compositeExpr_javacPlugin() {
        return JavacPluginRoute.parseAgeGt18AndNameEq();
    }

    @Benchmark
    public Expr compositeExpr_proxy() {
        return ProxyRoute.parseAgeGt18AndNameEq(proxy);
    }

    // ================================================================
    // 入口
    // ================================================================

    public static void main(String[] args) throws Exception {
        String ver = System.getProperty("java.version");
        System.out.println("=== Lambda Expression Lab Benchmark ===");
        System.out.println("JDK: " + ver);
        System.out.println();

        new Runner(new OptionsBuilder()
            .include(LambdaParseBenchmark.class.getSimpleName())
            .forks(2)
            .build())
            .run();
    }
}
