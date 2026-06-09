package com.example.demo.concurrent;

import com.example.demo.entity.User;
import com.example.demo.lambda.Getter;
import com.example.expression.PropertyExpression;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * ConcurrentExpressionParser 单元测试。
 *
 * <p>验证并发解析的正确性和基本性能特征。</p>
 */
@DisplayName("demo-method-reference — ConcurrentExpressionParser")
class ConcurrentExpressionParserTest {

    @Test
    @DisplayName("批量解析：结果数量与输入一致")
    void parseAll_count() {
        List<Getter<User, ?>> getters = List.of(
            User::getAge, User::getName, User::getEmail, User::isDeleted
        );

        try (var parser = new ConcurrentExpressionParser(2)) {
            List<PropertyExpression> results = parser.parseAll(getters);

            assertThat(results).hasSize(4);
            assertThat(results).allMatch(r -> r != null);
        }
    }

    @Test
    @DisplayName("批量解析：属性名正确对应")
    void parseAll_propertyNames() {
        List<Getter<User, ?>> getters = List.of(
            User::getAge, User::getName
        );

        try (var parser = new ConcurrentExpressionParser(2)) {
            List<PropertyExpression> results = parser.parseAll(getters);

            assertThat(results.get(0).getPropertyName()).isEqualTo("age");
            assertThat(results.get(1).getPropertyName()).isEqualTo("name");
        }
    }

    @Test
    @DisplayName("单个异步解析：返回正确的 Future")
    void parseAsync() {
        try (var parser = new ConcurrentExpressionParser(2)) {
            var future = parser.parseAsync(User::getAge);

            assertThat(future).isNotNull();
            assertThatCode(() -> {
                PropertyExpression prop = future.get();
                assertThat(prop.getPropertyName()).isEqualTo("age");
            }).doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("计数器：submittedCount 和 completedCount 正确递增")
    void counters() {
        try (var parser = new ConcurrentExpressionParser(2)) {
            assertThat(parser.getSubmittedCount()).isEqualTo(0);
            assertThat(parser.getCompletedCount()).isEqualTo(0);

            parser.parseAll(List.of(
                (Getter<User, ?>) User::getAge,
                (Getter<User, ?>) User::getName
            ));

            assertThat(parser.getSubmittedCount()).isEqualTo(2);
            assertThat(parser.getCompletedCount()).isEqualTo(2);
        }
    }
}
