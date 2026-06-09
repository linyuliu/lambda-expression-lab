package com.example.expression;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * 统一表达式树的单元测试。
 *
 * <p>覆盖所有 Expression 节点类型的基本行为：</p>
 * <ul>
 *   <li>构造、访问器、equals/hashCode</li>
 *   <li>Visitor 模式的正确分派</li>
 *   <li>ExpressionPrinter 的格式化输出</li>
 * </ul>
 */
@DisplayName("common-expression — 统一表达式树")
class ExpressionTest {

    // ============================================================
    // PropertyExpression
    // ============================================================

    @Nested
    @DisplayName("PropertyExpression（属性表达式）")
    class PropertyExpressionTest {

        @Test
        @DisplayName("简单属性：age")
        void simpleProperty() {
            var expr = new PropertyExpression("age", Integer.class);

            assertThat(expr.getPropertyName()).isEqualTo("age");
            assertThat(expr.getFullPath()).isEqualTo("age");
            assertThat(expr.getPropertyType()).isEqualTo(Integer.class);
            assertThat(expr.toString()).isEqualTo("Property(age)");
        }

        @Test
        @DisplayName("嵌套属性：address.city")
        void nestedProperty() {
            var expr = new PropertyExpression("city", "address.city", String.class);

            assertThat(expr.getPropertyName()).isEqualTo("city");
            assertThat(expr.getFullPath()).isEqualTo("address.city");
            assertThat(expr.toString()).isEqualTo("Property(address.city)");
        }

        @Test
        @DisplayName("equals/hashCode：相同属性应相等")
        void equality() {
            var a = new PropertyExpression("age", Integer.class);
            var b = new PropertyExpression("age", Integer.class);
            var c = new PropertyExpression("name", String.class);

            assertThat(a).isEqualTo(b);
            assertThat(a).hasSameHashCodeAs(b);
            assertThat(a).isNotEqualTo(c);
        }

        @Test
        @DisplayName("null 参数应抛 NPE")
        void nullSafety() {
            assertThatThrownBy(() -> new PropertyExpression(null, Integer.class))
                .isInstanceOf(NullPointerException.class);
        }
    }

    // ============================================================
    // ConstantExpression
    // ============================================================

    @Nested
    @DisplayName("ConstantExpression（常量表达式）")
    class ConstantExpressionTest {

        @Test
        @DisplayName("整数常量：18")
        void intConstant() {
            var expr = new ConstantExpression(18, Integer.class);

            assertThat(expr.getValue()).isEqualTo(18);
            assertThat(expr.getType()).isEqualTo(Integer.class);
            assertThat(expr.toString()).isEqualTo("18");
        }

        @Test
        @DisplayName("字符串常量：\"Tom\"")
        void stringConstant() {
            var expr = new ConstantExpression("Tom", String.class);

            assertThat(expr.getValue()).isEqualTo("Tom");
            assertThat(expr.toString()).isEqualTo("\"Tom\"");
        }

        @Test
        @DisplayName("工厂方法 of()：自动推断类型")
        void factoryMethod() {
            var expr = ConstantExpression.of(42);

            assertThat(expr.getValue()).isEqualTo(42);
            assertThat(expr.getType()).isEqualTo(Integer.class);
        }

        @Test
        @DisplayName("null 值：toString 输出 NULL")
        void nullConstant() {
            var expr = new ConstantExpression(null, Object.class);

            assertThat(expr.getValue()).isNull();
            assertThat(expr.toString()).isEqualTo("NULL");
        }
    }

    // ============================================================
    // BinaryExpression
    // ============================================================

    @Nested
    @DisplayName("BinaryExpression（二元比较）")
    class BinaryExpressionTest {

        @Test
        @DisplayName("age > 18")
        void gt() {
            var expr = new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GT,
                ConstantExpression.of(18)
            );

            assertThat(expr.toString()).isEqualTo("Property(age) > 18");
        }

        @Test
        @DisplayName("name = \"Tom\"")
        void eq() {
            var expr = new BinaryExpression(
                new PropertyExpression("name", String.class),
                Operator.EQ,
                ConstantExpression.of("Tom")
            );

            assertThat(expr.toString()).isEqualTo("Property(name) = \"Tom\"");
        }

        @Test
        @DisplayName("null 参数应抛 NPE")
        void nullSafety() {
            assertThatThrownBy(() ->
                new BinaryExpression(null, Operator.GT, ConstantExpression.of(1))
            ).isInstanceOf(NullPointerException.class);
        }
    }

    // ============================================================
    // LogicalExpression
    // ============================================================

    @Nested
    @DisplayName("LogicalExpression（逻辑组合）")
    class LogicalExpressionTest {

        @Test
        @DisplayName("AND 组合：age > 18 AND name = \"Tom\"")
        void and() {
            var left = new BinaryExpression(
                new PropertyExpression("age", Integer.class), Operator.GT, ConstantExpression.of(18)
            );
            var right = new BinaryExpression(
                new PropertyExpression("name", String.class), Operator.EQ, ConstantExpression.of("Tom")
            );
            var expr = LogicalExpression.and(left, right);

            assertThat(expr.getOperator()).isEqualTo(LogicalOperator.AND);
            assertThat(expr.getOperands()).hasSize(2);
            assertThat(expr.toString()).contains("AND");
        }

        @Test
        @DisplayName("OR 组合")
        void or() {
            var left = new BinaryExpression(
                new PropertyExpression("age", Integer.class), Operator.LT, ConstantExpression.of(10)
            );
            var right = new BinaryExpression(
                new PropertyExpression("age", Integer.class), Operator.GT, ConstantExpression.of(60)
            );
            var expr = LogicalExpression.or(left, right);

            assertThat(expr.getOperator()).isEqualTo(LogicalOperator.OR);
        }

        @Test
        @DisplayName("少于 2 个操作数应抛异常")
        void tooFewOperands() {
            var single = new BinaryExpression(
                new PropertyExpression("age", Integer.class), Operator.GT, ConstantExpression.of(18)
            );
            assertThatThrownBy(() ->
                new LogicalExpression(LogicalOperator.AND, List.of(single))
            ).isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ============================================================
    // MethodCallExpression
    // ============================================================

    @Nested
    @DisplayName("MethodCallExpression（方法调用）")
    class MethodCallExpressionTest {

        @Test
        @DisplayName("name.equals(\"Tom\")")
        void equals() {
            var expr = new MethodCallExpression(
                "equals",
                new PropertyExpression("name", String.class),
                List.of(ConstantExpression.of("Tom"))
            );

            assertThat(expr.getMethodName()).isEqualTo("equals");
            assertThat(expr.toString()).contains("equals");
        }
    }

    // ============================================================
    // InExpression
    // ============================================================

    @Nested
    @DisplayName("InExpression（IN 表达式）")
    class InExpressionTest {

        @Test
        @DisplayName("status IN (1, 2, 3)")
        void inIntegers() {
            var expr = new InExpression(
                new PropertyExpression("status", Integer.class),
                List.of(ConstantExpression.of(1), ConstantExpression.of(2), ConstantExpression.of(3))
            );

            assertThat(expr.getValues()).hasSize(3);
            assertThat(expr.toString()).contains("IN").contains("1").contains("2").contains("3");
        }

        @Test
        @DisplayName("空值列表应抛异常")
        void emptyValues() {
            assertThatThrownBy(() ->
                new InExpression(
                    new PropertyExpression("status", Integer.class),
                    List.of()
                )
            ).isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ============================================================
    // LikeExpression
    // ============================================================

    @Nested
    @DisplayName("LikeExpression（LIKE 表达式）")
    class LikeExpressionTest {

        @Test
        @DisplayName("name LIKE \"%Tom%\"")
        void like() {
            var expr = new LikeExpression(
                new PropertyExpression("name", String.class),
                "%Tom%"
            );

            assertThat(expr.toString()).contains("LIKE").contains("%Tom%");
        }
    }

    // ============================================================
    // NotExpression
    // ============================================================

    @Nested
    @DisplayName("NotExpression（NOT 表达式）")
    class NotExpressionTest {

        @Test
        @DisplayName("NOT deleted")
        void not() {
            var expr = new NotExpression(
                new PropertyExpression("deleted", Boolean.class)
            );

            assertThat(expr.toString()).contains("NOT");
        }
    }

    // ============================================================
    // ExpressionPrinter
    // ============================================================

    @Nested
    @DisplayName("ExpressionPrinter（树形打印器）")
    class PrinterTest {

        @Test
        @DisplayName("打印简单二元表达式")
        void printBinary() {
            var expr = new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GT,
                ConstantExpression.of(18)
            );
            String result = ExpressionPrinter.format(expr);

            assertThat(result).contains(">").contains("Property(age)").contains("Constant(18)");
        }

        @Test
        @DisplayName("打印复合 AND 表达式")
        void printLogical() {
            var left = new BinaryExpression(
                new PropertyExpression("age", Integer.class), Operator.GT, ConstantExpression.of(18)
            );
            var right = new BinaryExpression(
                new PropertyExpression("name", String.class), Operator.EQ, ConstantExpression.of("Tom")
            );
            var expr = LogicalExpression.and(left, right);
            String result = ExpressionPrinter.format(expr);

            // 树形输出应包含 AND 和分支符号
            assertThat(result).contains("AND");
            assertThat(result).contains("├──");
            assertThat(result).contains("└──");
        }
    }

    // ============================================================
    // Visitor 模式
    // ============================================================

    @Nested
    @DisplayName("Visitor 模式")
    class VisitorTest {

        @Test
        @DisplayName("accept 正确分派到对应的 visit 方法")
        void dispatch() {
            // 用一个计数器 Visitor 验证分派正确性
            var counter = new ExpressionVisitor<String>() {
                @Override public String visitProperty(PropertyExpression e)   { return "P"; }
                @Override public String visitConstant(ConstantExpression e)   { return "C"; }
                @Override public String visitBinary(BinaryExpression e)       { return "B"; }
                @Override public String visitLogical(LogicalExpression e)     { return "L"; }
                @Override public String visitMethodCall(MethodCallExpression e) { return "M"; }
                @Override public String visitIn(InExpression e)               { return "I"; }
                @Override public String visitLike(LikeExpression e)           { return "LK"; }
                @Override public String visitNot(NotExpression e)             { return "N"; }
            };

            assertThat(new PropertyExpression("x", Integer.class).accept(counter)).isEqualTo("P");
            assertThat(ConstantExpression.of(1).accept(counter)).isEqualTo("C");
            assertThat(new NotExpression(ConstantExpression.of(true)).accept(counter)).isEqualTo("N");
        }
    }
}
