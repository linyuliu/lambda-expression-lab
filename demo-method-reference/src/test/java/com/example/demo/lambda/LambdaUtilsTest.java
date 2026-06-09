package com.example.demo.lambda;

import com.example.demo.entity.User;
import com.example.expression.PropertyExpression;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * LambdaUtils 单元测试。
 *
 * <p>覆盖所有 getter 类型的解析场景，确保与 MyBatis Plus 行为一致。</p>
 */
@DisplayName("demo-method-reference — LambdaUtils")
class LambdaUtilsTest {

    // ============================================================
    // propertyOf() — 属性名提取
    // ============================================================

    @Nested
    @DisplayName("propertyOf() — 属性名提取")
    class PropertyOfTest {

        @Test
        @DisplayName("标准 getter: User::getAge → age")
        void standardGetter() {
            String name = LambdaUtils.propertyOf(User::getAge);
            assertThat(name).isEqualTo("age");
        }

        @Test
        @DisplayName("String getter: User::getName → name")
        void stringGetter() {
            String name = LambdaUtils.propertyOf(User::getName);
            assertThat(name).isEqualTo("name");
        }

        @Test
        @DisplayName("boolean getter (is前缀): User::isDeleted → deleted")
        void booleanGetter() {
            String name = LambdaUtils.propertyOf(User::isDeleted);
            assertThat(name).isEqualTo("deleted");
        }

        @Test
        @DisplayName("email getter: User::getEmail → email")
        void emailGetter() {
            String name = LambdaUtils.propertyOf(User::getEmail);
            assertThat(name).isEqualTo("email");
        }
    }

    // ============================================================
    // toProperty() — PropertyExpression 构建
    // ============================================================

    @Nested
    @DisplayName("toProperty() — PropertyExpression 构建")
    class ToPropertyTest {

        @Test
        @DisplayName("User::getAge → PropertyExpression(age, Integer)")
        void ageProperty() {
            PropertyExpression prop = LambdaUtils.toProperty(User::getAge);

            assertThat(prop.getPropertyName()).isEqualTo("age");
            assertThat(prop.getPropertyType()).isEqualTo(Integer.class);
            assertThat(prop.toString()).isEqualTo("Property(age)");
        }

        @Test
        @DisplayName("User::getName → PropertyExpression(name, String)")
        void nameProperty() {
            PropertyExpression prop = LambdaUtils.toProperty(User::getName);

            assertThat(prop.getPropertyName()).isEqualTo("name");
            assertThat(prop.getPropertyType()).isEqualTo(String.class);
        }

        @Test
        @DisplayName("User::isDeleted → PropertyExpression(deleted, Boolean)")
        void deletedProperty() {
            PropertyExpression prop = LambdaUtils.toProperty(User::isDeleted);

            assertThat(prop.getPropertyName()).isEqualTo("deleted");
            assertThat(prop.getPropertyType()).isEqualTo(Boolean.class);
        }
    }

    // ============================================================
    // SerializedLambda 提取
    // ============================================================

    @Nested
    @DisplayName("SerializedLambda 提取")
    class SerializedLambdaTest {

        @Test
        @DisplayName("Getter 必须实现 Serializable，否则提取失败")
        void notSerializable() {
            // Getter<User, Integer> 继承了 Serializable，应该成功
            Getter<User, Integer> getter = User::getAge;
            assertThatCode(() -> LambdaUtils.toSerializedLambda(getter))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("SerializedLambda 包含正确的 implMethodName")
        void implMethodName() {
            var lambda = LambdaUtils.toSerializedLambda(User::getAge);
            assertThat(lambda.getImplMethodName()).isEqualTo("getAge");
        }
    }
}
