package com.example.benchmark;

import com.example.benchmark.model.Getter;
import com.example.benchmark.model.User;
import com.example.benchmark.model.UserEntity;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 批量解析基准测试 — 模拟 ORM 启动时批量解析所有实体的所有 getter。
 *
 * <p>测试 100 次解析的总耗时，对比不同路线的吞吐量差异。</p>
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class BatchBenchmark {

    private List<Getter<User, Integer>> getters;
    private UserEntity proxy;

    @Setup
    public void setup() {
        getters = new ArrayList<Getter<User, Integer>>();
        for (int i = 0; i < 100; i++) {
            getters.add(User::getAge);
        }
        proxy = ProxyRecorder.createProxy(UserEntity.class);
    }

    /**
     * 批量 Method Reference 解析 — 100 次。
     */
    @Benchmark
    public int batchMethodReference() {
        int sum = 0;
        for (Getter<User, Integer> getter : getters) {
            sum += LambdaUtils.propertyOf(getter).length();
        }
        return sum;
    }

    /**
     * 批量 JDK Proxy 录制 — 100 次。
     */
    @Benchmark
    public int batchProxyRecording() {
        int sum = 0;
        for (int i = 0; i < 100; i++) {
            ProxyRecorder.startRecording();
            proxy.getAge();
            List<String> path = ProxyRecorder.stopRecording();
            sum += path.get(0).length();
        }
        return sum;
    }

    /**
     * 批量基线 — 100 次直接 getter 调用。
     */
    @Benchmark
    public int batchBaseline() {
        User user = new User(1L, "Tom", 25, "tom@example.com", false);
        int sum = 0;
        for (int i = 0; i < 100; i++) {
            sum += user.getAge();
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
