package com.example.plugin;

import com.example.expression.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * LambdaAstParser 单元测试。
 */
@DisplayName("demo-javac-plugin — LambdaAstParser")
class LambdaAstParserTest {

    @Nested
    @DisplayName("简单比较")
    class SimpleComparisonTest {

        @Test
        @DisplayName("getAge() > 18 → GT")
        void gt() {
            Expression expr = LambdaAstParser.parseLambdaFromSource("u -> u.getAge() > 18");
            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.GT);
        }

        @Test
        @DisplayName("getAge() >= 18 → GE")
        void ge() {
            Expression expr = LambdaAstParser.parseLambdaFromSource("u -> u.getAge() >= 18");
            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.GE);
        }

        @Test
        @DisplayName("getAge() < 18 → LT")
        void lt() {
            Expression expr = LambdaAstParser.parseLambdaFromSource("u -> u.getAge() < 18");
            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.LT);
        }

        @Test
        @DisplayName("getAge() <= 18 → LE")
        void le() {
            Expression expr = LambdaAstParser.parseLambdaFromSource("u -> u.getAge() <= 18");
            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.LE);
        }

        @Test
        @DisplayName("getName().equals(\"Tom\") → EQ")
        void eq() {
            Expression expr = LambdaAstParser.parseLambdaFromSource(
                "u -> u.getName().equals(\"Tom\")");
            assertThat(expr).isInstanceOf(BinaryExpression.class);
            assertThat(((BinaryExpression) expr).getOperator()).isEqualTo(Operator.EQ);
        }
    }

    @Nested
    @DisplayName("组合条件")
    class CompositeTest {

        @Test
        @DisplayName("AND: getAge() > 18 && getName().equals(\"Tom\")")
        void and() {
            Expression expr = LambdaAstParser.parseLambdaFromSource(
                "u -> u.getAge() > 18 && u.getName().equals(\"Tom\")");
            assertThat(expr).isInstanceOf(LogicalExpression.class);
            assertThat(((LogicalExpression) expr).getOperator()).isEqualTo(LogicalOperator.AND);
        }

        @Test
        @DisplayName("OR: getAge() < 18 || getAge() > 60")
        void or() {
            Expression expr = LambdaAstParser.parseLambdaFromSource(
                "u -> u.getAge() < 18 || u.getAge() > 60");
            assertThat(expr).isInstanceOf(LogicalExpression.class);
            assertThat(((LogicalExpression) expr).getOperator()).isEqualTo(LogicalOperator.OR);
        }
    }

    @Nested
    @DisplayName("边界情况")
    class EdgeCaseTest {

        @Test
        @DisplayName("无 Lambda 源码应抛异常")
        void noLambda() {
            assertThatThrownBy(() ->
                LambdaAstParser.parseLambdaFromSource("int x = 1;")
            ).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("null 源码应抛 NPE")
        void nullSource() {
            assertThatThrownBy(() ->
                LambdaAstParser.parseLambdaFromSource(null)
            ).isInstanceOf(NullPointerException.class);
        }
    }
}
