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
 * 批量解析基准测试 — 模拟 ORM 启动时解析 1000 个 getter。
 *
 * <p>衡量批量吞吐量（ops/ms），对比不同路线在高并发场景下的表现。</p>
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class BatchBenchmark {

    private static final int N = 1000;

    private MethodRefRoute.Getter<User, Integer>[] ageGetters;
    private UserEntity proxy;

    @Setup
    @SuppressWarnings("unchecked")
    public void setup() {
        ageGetters = new MethodRefRoute.Getter[N];
        for (int i = 0; i < N; i++) {
            ageGetters[i] = User::getAge;
        }
        proxy = ProxyRoute.createProxy(UserEntity.class);
    }

    @Benchmark
    public int batch_methodRef() {
        int sum = 0;
        for (int i = 0; i < N; i++) {
            sum += MethodRefRoute.parseProperty(ageGetters[i]).getName().length();
        }
        return sum;
    }

    @Benchmark
    public int batch_apt() {
        int sum = 0;
        for (int i = 0; i < N; i++) {
            sum += AptRoute.parseProperty(AptRoute.QUser.user.age).getName().length();
        }
        return sum;
    }

    @Benchmark
    public int batch_asm() {
        AsmRoute.SerializablePredicate<User> lambda = u -> u.getAge() > 0;
        int sum = 0;
        for (int i = 0; i < N; i++) {
            sum += AsmRoute.parseProperty(lambda).getName().length();
        }
        return sum;
    }

    @Benchmark
    public int batch_proxy() {
        int sum = 0;
        for (int i = 0; i < N; i++) {
            sum += ProxyRoute.recordProperty(proxy, UserEntity::getAge).getName().length();
        }
        return sum;
    }

    public static void main(String[] args) throws Exception {
        new Runner(new OptionsBuilder()
            .include(BatchBenchmark.class.getSimpleName())
            .forks(1)
            .build())
            .run();
    }
}
