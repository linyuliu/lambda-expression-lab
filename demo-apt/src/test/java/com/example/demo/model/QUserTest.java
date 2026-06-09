package com.example.demo.model;

import com.example.expression.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * QUser 元模型单元测试。
 *
 * <p>验证 Q 类生成的字段引用能正确构建 Expression。</p>
 */
@DisplayName("demo-apt — QUser 元模型")
class QUserTest {

    @Nested
    @DisplayName("基本比较")
    class BasicComparisonTest {

        @Test
        @DisplayName("age.gt(18) → BinaryExpression(GT)")
        void gt() {
            Expression expr = QUser.user.age.gt(18);

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            BinaryExpression binary = (BinaryExpression) expr;
            assertThat(binary.getOperator()).isEqualTo(Operator.GT);
        }

        @Test
        @DisplayName("name.eq(\"Tom\") → BinaryExpression(EQ)")
        void eq() {
            Expression expr = QUser.user.name.eq("Tom");

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            BinaryExpression binary = (BinaryExpression) expr;
            assertThat(binary.getOperator()).isEqualTo(Operator.EQ);
        }

        @Test
        @DisplayName("age.lt(10) → BinaryExpression(LT)")
        void lt() {
            Expression expr = QUser.user.age.lt(10);
            assertThat(expr).isInstanceOf(BinaryExpression.class);
        }

        @Test
        @DisplayName("age.ge(18) → BinaryExpression(GE)")
        void ge() {
            Expression expr = QUser.user.age.ge(18);
            assertThat(expr).isInstanceOf(BinaryExpression.class);
        }

        @Test
        @DisplayName("age.le(60) → BinaryExpression(LE)")
        void le() {
            Expression expr = QUser.user.age.le(60);
            assertThat(expr).isInstanceOf(BinaryExpression.class);
        }

        @Test
        @DisplayName("name.ne(\"Tom\") → BinaryExpression(NE)")
        void ne() {
            Expression expr = QUser.user.name.ne("Tom");
            assertThat(expr).isInstanceOf(BinaryExpression.class);
        }
    }

    @Nested
    @DisplayName("特殊查询")
    class SpecialQueryTest {

        @Test
        @DisplayName("age.in(18, 19, 20) → InExpression")
        void in() {
            Expression expr = QUser.user.age.in(18, 19, 20);

            assertThat(expr).isInstanceOf(InExpression.class);
            InExpression in = (InExpression) expr;
            assertThat(in.getValues()).hasSize(3);
        }

        @Test
        @DisplayName("name.like(\"%Tom%\") → LikeExpression")
        void like() {
            Expression expr = QUser.user.name.like("%Tom%");

            assertThat(expr).isInstanceOf(LikeExpression.class);
            assertThat(((LikeExpression) expr).getPattern()).isEqualTo("%Tom%");
        }

        @Test
        @DisplayName("age.isNull() → BinaryExpression(EQ, null)")
        void isNull() {
            Expression expr = QUser.user.age.isNull();

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            BinaryExpression binary = (BinaryExpression) expr;
            assertThat(binary.getOperator()).isEqualTo(Operator.EQ);
            assertThat(((ConstantExpression) binary.getRight()).getValue()).isNull();
        }

        @Test
        @DisplayName("age.isNotNull() → BinaryExpression(NE, null)")
        void isNotNull() {
            Expression expr = QUser.user.age.isNotNull();

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            BinaryExpression binary = (BinaryExpression) expr;
            assertThat(binary.getOperator()).isEqualTo(Operator.NE);
        }
    }

    @Nested
    @DisplayName("组合表达式")
    class CompositeTest {

        @Test
        @DisplayName("AND 组合: age > 18 AND name = \"Tom\"")
        void and() {
            Expression expr = LogicalExpression.and(
                QUser.user.age.gt(18),
                QUser.user.name.eq("Tom")
            );

            assertThat(expr).isInstanceOf(LogicalExpression.class);
            LogicalExpression logical = (LogicalExpression) expr;
            assertThat(logical.getOperator()).isEqualTo(LogicalOperator.AND);
            assertThat(logical.getOperands()).hasSize(2);
        }

        @Test
        @DisplayName("OR 组合: age < 10 OR age > 60")
        void or() {
            Expression expr = LogicalExpression.or(
                QUser.user.age.lt(10),
                QUser.user.age.gt(60)
            );

            assertThat(expr).isInstanceOf(LogicalExpression.class);
            assertThat(((LogicalExpression) expr).getOperator()).isEqualTo(LogicalOperator.OR);
        }

        @Test
        @DisplayName("嵌套组合: age > 18 AND (name LIKE '%Tom%' OR email LIKE '%@gmail.com')")
        void nested() {
            Expression expr = LogicalExpression.and(
                QUser.user.age.gt(18),
                LogicalExpression.or(
                    QUser.user.name.like("%Tom%"),
                    QUser.user.email.like("%@gmail.com")
                )
            );

            assertThat(expr).isInstanceOf(LogicalExpression.class);
            // 树形结构验证
            LogicalExpression and = (LogicalExpression) expr;
            assertThat(and.getOperands().get(1)).isInstanceOf(LogicalExpression.class);
        }
    }

    @Nested
    @DisplayName("Q 类结构")
    class QClassStructureTest {

        @Test
        @DisplayName("QUser.user 是单例")
        void singleton() {
            assertThat(QUser.user).isNotNull();
            assertThat(QUser.user).isSameAs(QUser.user);
        }

        @Test
        @DisplayName("字段引用不为 null")
        void fieldsNotNull() {
            assertThat(QUser.user.id).isNotNull();
            assertThat(QUser.user.name).isNotNull();
            assertThat(QUser.user.age).isNotNull();
            assertThat(QUser.user.email).isNotNull();
            assertThat(QUser.user.deleted).isNotNull();
        }

        @Test
        @DisplayName("字段名正确")
        void fieldNames() {
            assertThat(QUser.user.id.getPropertyName()).isEqualTo("id");
            assertThat(QUser.user.name.getPropertyName()).isEqualTo("name");
            assertThat(QUser.user.age.getPropertyName()).isEqualTo("age");
            assertThat(QUser.user.email.getPropertyName()).isEqualTo("email");
            assertThat(QUser.user.deleted.getPropertyName()).isEqualTo("deleted");
        }
    }
}
