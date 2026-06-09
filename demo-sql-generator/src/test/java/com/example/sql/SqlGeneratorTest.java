package com.example.sql;

import com.example.expression.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * SqlGenerator 单元测试。
 */
@DisplayName("demo-sql-generator — SqlGenerator")
class SqlGeneratorTest {

    @Nested
    @DisplayName("简单比较")
    class SimpleTest {

        @Test
        @DisplayName("age > 18 → age > ? [18]")
        void gt() {
            Expression expr = new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GT,
                ConstantExpression.of(18)
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).isEqualTo("age > ?");
            assertThat(r.getParams()).containsExactly(18);
        }

        @Test
        @DisplayName("name = \"Tom\" → name = ? [\"Tom\"]")
        void eq() {
            Expression expr = new BinaryExpression(
                new PropertyExpression("name", String.class),
                Operator.EQ,
                ConstantExpression.of("Tom")
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).isEqualTo("name = ?");
            assertThat(r.getParams()).containsExactly("Tom");
        }

        @Test
        @DisplayName("age >= 18 → age >= ? [18]")
        void ge() {
            Expression expr = new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GE,
                ConstantExpression.of(18)
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).isEqualTo("age >= ?");
        }
    }

    @Nested
    @DisplayName("逻辑组合")
    class LogicalTest {

        @Test
        @DisplayName("AND: (age > ?) AND (name = ?)")
        void and() {
            Expression expr = LogicalExpression.and(
                new BinaryExpression(
                    new PropertyExpression("age", Integer.class),
                    Operator.GT,
                    ConstantExpression.of(18)
                ),
                new BinaryExpression(
                    new PropertyExpression("name", String.class),
                    Operator.EQ,
                    ConstantExpression.of("Tom")
                )
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).contains("AND");
            assertThat(r.getParams()).containsExactly(18, "Tom");
        }

        @Test
        @DisplayName("OR: (age < ?) OR (age > ?)")
        void or() {
            Expression expr = LogicalExpression.or(
                new BinaryExpression(
                    new PropertyExpression("age", Integer.class),
                    Operator.LT,
                    ConstantExpression.of(10)
                ),
                new BinaryExpression(
                    new PropertyExpression("age", Integer.class),
                    Operator.GT,
                    ConstantExpression.of(60)
                )
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).contains("OR");
            assertThat(r.getParams()).containsExactly(10, 60);
        }
    }

    @Nested
    @DisplayName("特殊查询")
    class SpecialTest {

        @Test
        @DisplayName("IN: status IN (?, ?, ?)")
        void in() {
            Expression expr = new InExpression(
                new PropertyExpression("status", Integer.class),
                List.of(ConstantExpression.of(1), ConstantExpression.of(2), ConstantExpression.of(3))
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).isEqualTo("status IN (?, ?, ?)");
            assertThat(r.getParams()).containsExactly(1, 2, 3);
        }

        @Test
        @DisplayName("LIKE: name LIKE ?")
        void like() {
            Expression expr = new LikeExpression(
                new PropertyExpression("name", String.class),
                "%Tom%"
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).isEqualTo("name LIKE ?");
            assertThat(r.getParams()).containsExactly("%Tom%");
        }

        @Test
        @DisplayName("NOT: NOT (deleted)")
        void not() {
            Expression expr = new NotExpression(
                new PropertyExpression("deleted", Boolean.class)
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).isEqualTo("NOT (deleted)");
            assertThat(r.getParams()).isEmpty();
        }
    }

    @Nested
    @DisplayName("列名映射")
    class ColumnMappingTest {

        @Test
        @DisplayName("驼峰转下划线: userName → user_name")
        void camelToSnake() {
            Expression expr = new BinaryExpression(
                new PropertyExpression("userName", String.class),
                Operator.EQ,
                ConstantExpression.of("Tom")
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            assertThat(r.getSql()).isEqualTo("user_name = ?");
        }

        @Test
        @DisplayName("自定义映射: 不转换")
        void identity() {
            Expression expr = new BinaryExpression(
                new PropertyExpression("userName", String.class),
                Operator.EQ,
                ConstantExpression.of("Tom")
            );
            SqlResult r = SqlGenerator.generate(expr, SqlDialect.MYSQL, SqlGenerator.ColumnMapper.IDENTITY);
            assertThat(r.getSql()).isEqualTo("userName = ?");
        }
    }

    @Nested
    @DisplayName("方言对比")
    class DialectTest {

        @Test
        @DisplayName("MySQL 和 PostgreSQL 生成相同的 SQL（简单查询）")
        void sameSql() {
            Expression expr = new BinaryExpression(
                new PropertyExpression("age", Integer.class),
                Operator.GT,
                ConstantExpression.of(18)
            );
            SqlResult mysql = SqlGenerator.generate(expr, SqlDialect.MYSQL);
            SqlResult pg = SqlGenerator.generate(expr, SqlDialect.POSTGRESQL);

            // 简单查询两者 SQL 相同
            assertThat(mysql.getSql()).isEqualTo(pg.getSql());
        }
    }
}
