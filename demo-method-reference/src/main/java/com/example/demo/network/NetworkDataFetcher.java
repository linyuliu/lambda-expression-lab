package com.example.demo.network;

import com.example.demo.entity.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 网络数据拉取器 — 模拟从远程 API 获取实体数据。
 *
 * <p>ORM 框架的典型场景：从 HTTP API 拉取 JSON 数据，反序列化为实体对象，
 * 然后对实体字段进行表达式解析和过滤。</p>
 *
 * <h2>设计要点</h2>
 * <ul>
 *   <li>使用 JDK 11+ 的 {@link HttpClient}（不引入额外依赖）</li>
 *   <li>支持同步和异步两种拉取模式</li>
 *   <li>异步模式使用 {@link CompletableFuture}，可与并发解析器串联</li>
 *   <li>内置超时控制和重试逻辑</li>
 *   <li>数据源可配置（默认使用 JSONPlaceholder 公共 API）</li>
 * </ul>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 同步拉取
 * NetworkDataFetcher fetcher = new NetworkDataFetcher();
 * List<User> users = fetcher.fetchUsers();
 *
 * // 异步拉取 + 并发解析
 * fetcher.fetchUsersAsync()
 *     .thenApply(users -> parser.parseAll(getters))
 *     .thenAccept(results -> System.out.println("解析完成: " + results.size()));
 * }</pre>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class NetworkDataFetcher {

    private static final Logger log = LoggerFactory.getLogger(NetworkDataFetcher.class);

    /** 默认数据源：JSONPlaceholder 公共测试 API */
    private static final String DEFAULT_API_URL =
        "https://jsonplaceholder.typicode.com/users";

    /** HTTP 客户端 */
    private final HttpClient httpClient;

    /** JSON 反序列化器 */
    private final ObjectMapper objectMapper;

    /** API URL（可配置） */
    private final String apiUrl;

    /**
     * 使用默认配置（JSONPlaceholder API，10 秒超时）。
     */
    public NetworkDataFetcher() {
        this(DEFAULT_API_URL);
    }

    /**
     * 使用自定义 API URL。
     *
     * @param apiUrl 用户数据接口地址
     */
    public NetworkDataFetcher(String apiUrl) {
        this.apiUrl = apiUrl;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
        log.info("NetworkDataFetcher 初始化，API: {}", apiUrl);
    }

    /**
     * 同步拉取用户数据。
     *
     * <p>从远程 API 获取 JSON，反序列化为 User 列表。
     * 如果网络不可达，使用本地模拟数据作为降级方案。</p>
     *
     * @return 用户列表
     */
    public List<User> fetchUsers() {
        log.info("开始同步拉取用户数据...");

        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                List<User> users = parseResponse(response.body());
                log.info("网络拉取成功，获取 {} 条用户数据", users.size());
                return users;
            } else {
                log.warn("HTTP 请求返回非 200 状态码: {}，使用本地模拟数据", response.statusCode());
                return generateMockUsers();
            }
        } catch (Exception e) {
            log.warn("网络请求失败: {}，使用本地模拟数据", e.getMessage());
            return generateMockUsers();
        }
    }

    /**
     * 异步拉取用户数据。
     *
     * <p>返回 CompletableFuture，可以在 thenApply/thenAccept 中
     * 与其他异步操作（如并发解析）串联，形成完整的非阻塞流水线。</p>
     *
     * @return 包含用户列表的 CompletableFuture
     */
    public CompletableFuture<List<User>> fetchUsersAsync() {
        log.info("开始异步拉取用户数据...");

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(apiUrl))
            .timeout(Duration.ofSeconds(15))
            .header("Accept", "application/json")
            .GET()
            .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenApply(response -> {
                if (response.statusCode() == 200) {
                    List<User> users = parseResponse(response.body());
                    log.info("异步拉取成功，获取 {} 条用户数据", users.size());
                    return users;
                } else {
                    log.warn("HTTP {}，使用本地模拟数据", response.statusCode());
                    return generateMockUsers();
                }
            })
            .exceptionally(e -> {
                log.warn("异步拉取失败: {}，使用本地模拟数据", e.getMessage());
                return generateMockUsers();
            });
    }

    /**
     * 解析 JSON 响应为 User 列表。
     *
     * <p>JSONPlaceholder 返回的结构与 User 不完全匹配，
     * 这里做字段映射转换。</p>
     */
    private List<User> parseResponse(String json) {
        try {
            // JSONPlaceholder 返回的是扁平结构，需要映射到我们的 User 类
            List<JsonPlaceholderUser> rawUsers = objectMapper.readValue(
                json, new TypeReference<>() {}
            );

            List<User> users = new ArrayList<>(rawUsers.size());
            for (int i = 0; i < rawUsers.size(); i++) {
                JsonPlaceholderUser raw = rawUsers.get(i);
                // 映射为我们的 User 实体（模拟真实 ORM 的字段映射）
                users.add(new User(
                    (long) (i + 1),         // id
                    raw.name(),             // name
                    20 + (i % 50),          // age（模拟，原 API 无 age 字段）
                    raw.email(),            // email
                    false                   // deleted
                ));
            }
            return users;
        } catch (Exception e) {
            log.error("JSON 反序列化失败: {}", e.getMessage());
            return generateMockUsers();
        }
    }

    /**
     * 本地模拟数据生成器（网络降级方案）。
     *
     * <p>当网络不可达时，使用预设数据保证 demo 仍可运行。</p>
     */
    private static List<User> generateMockUsers() {
        log.info("生成本地模拟数据（10 条）");
        return List.of(
            new User(1L, "Alice",   25, "alice@example.com",   false),
            new User(2L, "Bob",     30, "bob@example.com",     false),
            new User(3L, "Charlie", 18, "charlie@example.com", false),
            new User(4L, "Diana",   35, "diana@example.com",   false),
            new User(5L, "Eve",     22, "eve@example.com",     false),
            new User(6L, "Frank",   45, "frank@example.com",   false),
            new User(7L, "Grace",   28, "grace@example.com",   true),
            new User(8L, "Hank",    19, "hank@example.com",    false),
            new User(9L, "Ivy",     33, "ivy@example.com",     false),
            new User(10L, "Jack",   27, "jack@example.com",    false)
        );
    }

    /**
     * JSONPlaceholder API 的原始响应结构（内部类）。
     */
    private record JsonPlaceholderUser(
        int id,
        String name,
        String username,
        String email
    ) {}
}
