package com.example.bytecode;

import com.example.demo.entity.User;
import com.example.expression.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * BytecodeLambdaParser 单元测试。
 */
@DisplayName("demo-bytecode — BytecodeLambdaParser")
class BytecodeLambdaParserTest {

    private final BytecodeLambdaParser parser = new BytecodeLambdaParser();

    @Nested
    @DisplayName("简单比较")
    class SimpleComparisonTest {

        @Test
        @DisplayName("u -> u.getAge() > 18 → GT(age, 18)")
        void gt() {
            SerializablePredicate<User> p = u -> u.getAge() > 18;
            Expression expr = parser.parse(p, User.class);

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            BinaryExpression binary = (BinaryExpression) expr;
            assertThat(binary.getOperator()).isEqualTo(Operator.GT);
        }

        @Test
        @DisplayName("u -> u.getAge() >= 18 → GE(age, 18)")
        void ge() {
            SerializablePredicate<User> p = u -> u.getAge() >= 18;
            Expression expr = parser.parse(p, User.class);

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.GE);
        }

        @Test
        @DisplayName("u -> u.getAge() < 18 → LT(age, 18)")
        void lt() {
            SerializablePredicate<User> p = u -> u.getAge() < 18;
            Expression expr = parser.parse(p, User.class);

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.LT);
        }

        @Test
        @DisplayName("u -> u.getAge() <= 18 → LE(age, 18)")
        void le() {
            SerializablePredicate<User> p = u -> u.getAge() <= 18;
            Expression expr = parser.parse(p, User.class);

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.LE);
        }
    }

    @Nested
    @DisplayName("equals 方法")
    class EqualsTest {

        @Test
        @DisplayName("u -> u.getName().equals(\"Tom\") → EQ(name, \"Tom\")")
        void equalsTom() {
            SerializablePredicate<User> p = u -> u.getName().equals("Tom");
            Expression expr = parser.parse(p, User.class);

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            BinaryExpression binary = (BinaryExpression) expr;
            assertThat(binary.getOperator()).isEqualTo(Operator.EQ);
        }
    }

    @Nested
    @DisplayName("解析结果验证")
    class ResultTest {

        @Test
        @DisplayName("解析结果包含正确的属性名")
        void propertyName() {
            SerializablePredicate<User> p = u -> u.getAge() > 18;
            Expression expr = parser.parse(p, User.class);

            if (expr instanceof BinaryExpression binary
                && binary.getLeft() instanceof PropertyExpression prop) {
                assertThat(prop.getPropertyName()).isEqualTo("age");
            } else {
                fail("期望 BinaryExpression(Property(age), GT, Constant(18))");
            }
        }

        @Test
        @DisplayName("解析结果包含正确的常量值")
        void constantValue() {
            SerializablePredicate<User> p = u -> u.getAge() > 18;
            Expression expr = parser.parse(p, User.class);

            if (expr instanceof BinaryExpression binary
                && binary.getRight() instanceof ConstantExpression ce) {
                assertThat(ce.getValue()).isEqualTo(18);
            } else {
                fail("期望常量 18");
            }
        }
    }

    @Nested
    @DisplayName("边界情况")
    class EdgeCaseTest {

        @Test
        @DisplayName("debug 模式不抛异常")
        void debugMode() {
            BytecodeLambdaParser debugParser = new BytecodeLambdaParser(true);
            SerializablePredicate<User> p = u -> u.getAge() > 18;
            Expression expr = debugParser.parse(p, User.class);
            assertThat(expr).isNotNull();
        }
    }
}
