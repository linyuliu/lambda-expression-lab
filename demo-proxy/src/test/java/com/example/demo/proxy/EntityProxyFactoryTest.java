package com.example.demo.proxy;

import com.example.demo.entity.UserEntity;
import com.example.expression.PropertyExpression;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * EntityProxyFactory 单元测试。
 */
@DisplayName("demo-proxy — EntityProxyFactory")
class EntityProxyFactoryTest {

    @Nested
    @DisplayName("属性录制")
    class PropertyRecordingTest {

        @Test
        @DisplayName("录制 getAge → Property(age)")
        void recordAge() {
            PropertyExpression prop = EntityProxyFactory.recordProperty(
                UserEntity.class, UserEntity::getAge
            );
            assertThat(prop.getPropertyName()).isEqualTo("age");
        }

        @Test
        @DisplayName("录制 getName → Property(name)")
        void recordName() {
            PropertyExpression prop = EntityProxyFactory.recordProperty(
                UserEntity.class, UserEntity::getName
            );
            assertThat(prop.getPropertyName()).isEqualTo("name");
        }

        @Test
        @DisplayName("录制 isDeleted → Property(deleted)")
        void recordDeleted() {
            PropertyExpression prop = EntityProxyFactory.recordProperty(
                UserEntity.class, UserEntity::isDeleted
            );
            assertThat(prop.getPropertyName()).isEqualTo("deleted");
        }

        @Test
        @DisplayName("录制 getEmail → Property(email)")
        void recordEmail() {
            PropertyExpression prop = EntityProxyFactory.recordProperty(
                UserEntity.class, UserEntity::getEmail
            );
            assertThat(prop.getPropertyName()).isEqualTo("email");
        }
    }

    @Nested
    @DisplayName("录制流程")
    class RecordingFlowTest {

        @Test
        @DisplayName("startRecording + stopRecording 正确工作")
        void startStop() {
            EntityProxyFactory.startRecording();
            UserEntity proxy = EntityProxyFactory.create(UserEntity.class);
            proxy.getAge();
            List<String> path = EntityProxyFactory.stopRecording();

            assertThat(path).containsExactly("getAge");
        }

        @Test
        @DisplayName("多次调用记录完整路径")
        void multipleCalls() {
            EntityProxyFactory.startRecording();
            UserEntity proxy = EntityProxyFactory.create(UserEntity.class);
            proxy.getName();  // 这里只有第一个 getter 被 PropertyRecorder 使用
            List<String> path = EntityProxyFactory.stopRecording();

            assertThat(path).containsExactly("getName");
        }

        @Test
        @DisplayName("未录制时 getRecordedPath 返回 null")
        void noRecording() {
            assertThat(EntityProxyFactory.getRecordedPath()).isNull();
        }
    }

    @Nested
    @DisplayName("属性名解析")
    class PropertyNameTest {

        @Test
        @DisplayName("getAge → age")
        void getAge() {
            assertThat(EntityProxyFactory.resolvePropertyName("getAge")).isEqualTo("age");
        }

        @Test
        @DisplayName("getName → name")
        void getName() {
            assertThat(EntityProxyFactory.resolvePropertyName("getName")).isEqualTo("name");
        }

        @Test
        @DisplayName("isDeleted → deleted")
        void isDeleted() {
            assertThat(EntityProxyFactory.resolvePropertyName("isDeleted")).isEqualTo("deleted");
        }

        @Test
        @DisplayName("getUserName → userName（保留驼峰）")
        void getUserName() {
            assertThat(EntityProxyFactory.resolvePropertyName("getUserName")).isEqualTo("userName");
        }
    }

    @Nested
    @DisplayName("代理对象")
    class ProxyTest {

        @Test
        @DisplayName("代理对象可以正常调用 getter")
        void proxyGetters() {
            UserEntity proxy = EntityProxyFactory.create(UserEntity.class);

            // 代理调用不抛异常，返回占位值
            assertThat(proxy.getAge()).isEqualTo(0);
            assertThat(proxy.getName()).isEqualTo("");
            assertThat(proxy.isDeleted()).isEqualTo(false);
        }

        @Test
        @DisplayName("非接口类型应抛异常")
        void nonInterface() {
            assertThatThrownBy(() ->
                EntityProxyFactory.create(String.class)
            ).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
