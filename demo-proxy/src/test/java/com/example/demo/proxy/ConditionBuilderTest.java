package com.example.demo.proxy;

import com.example.demo.entity.UserEntity;
import com.example.expression.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * ConditionBuilder 单元测试。
 */
@DisplayName("demo-proxy — ConditionBuilder")
class ConditionBuilderTest {

    @Nested
    @DisplayName("单条件")
    class SingleConditionTest {

        @Test
        @DisplayName("gt: age > 18")
        void gt() {
            Expression expr = ConditionBuilder.create()
                .field(UserEntity.class, UserEntity::getAge).gt(18)
                .build();

            assertThat(expr).isInstanceOf(BinaryExpression.class);
            BinaryExpression binary = (BinaryExpression) expr;
            assertThat(binary.getOperator()).isEqualTo(Operator.GT);
        }

        @Test
        @DisplayName("eq: name = \"Tom\"")
        void eq() {
            Expression expr = ConditionBuilder.create()
                .field(UserEntity.class, UserEntity::getName).eq("Tom")
                .build();

            assertThat(expr).isInstanceOf(BinaryExpression.class);
        }

        @Test
        @DisplayName("like: name LIKE \"%Tom%\"")
        void like() {
            Expression expr = ConditionBuilder.create()
                .field(UserEntity.class, UserEntity::getName).like("%Tom%")
                .build();

            assertThat(expr).isInstanceOf(LikeExpression.class);
        }
    }

    @Nested
    @DisplayName("组合条件")
    class CompositeTest {

        @Test
        @DisplayName("AND: age > 18 AND name = \"Tom\"")
        void and() {
            Expression expr = ConditionBuilder.create()
                .field(UserEntity.class, UserEntity::getAge).gt(18)
                .and()
                .field(UserEntity.class, UserEntity::getName).eq("Tom")
                .build();

            assertThat(expr).isInstanceOf(LogicalExpression.class);
            LogicalExpression logical = (LogicalExpression) expr;
            assertThat(logical.getOperator()).isEqualTo(LogicalOperator.AND);
            assertThat(logical.getOperands()).hasSize(2);
        }

        @Test
        @DisplayName("OR: age < 18 OR age > 60")
        void or() {
            Expression expr = ConditionBuilder.create()
                .field(UserEntity.class, UserEntity::getAge).lt(18)
                .or()
                .field(UserEntity.class, UserEntity::getAge).gt(60)
                .build();

            assertThat(expr).isInstanceOf(LogicalExpression.class);
            assertThat(((LogicalExpression) expr).getOperator()).isEqualTo(LogicalOperator.OR);
        }

        @Test
        @DisplayName("三条件 AND: age > 18 AND name LIKE '%Tom%' AND deleted = false")
        void tripleAnd() {
            Expression expr = ConditionBuilder.create()
                .field(UserEntity.class, UserEntity::getAge).gt(18)
                .and()
                .field(UserEntity.class, UserEntity::getName).like("%Tom%")
                .and()
                .field(UserEntity.class, UserEntity::isDeleted).eq(false)
                .build();

            // 二叉树结构：AND(AND(a, b), c)，外层有 2 个操作数
            assertThat(expr).isInstanceOf(LogicalExpression.class);
            LogicalExpression outer = (LogicalExpression) expr;
            assertThat(outer.getOperator()).isEqualTo(LogicalOperator.AND);
            assertThat(outer.getOperands()).hasSize(2);
            // 左子树也是 AND
            assertThat(outer.getOperands().get(0)).isInstanceOf(LogicalExpression.class);
        }
    }

    @Nested
    @DisplayName("边界情况")
    class EdgeCaseTest {

        @Test
        @DisplayName("空条件应抛异常")
        void emptyBuild() {
            assertThatThrownBy(() ->
                ConditionBuilder.create().build()
            ).isInstanceOf(IllegalStateException.class);
        }
    }
}
