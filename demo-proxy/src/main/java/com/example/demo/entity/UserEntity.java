package com.example.demo.entity;

/**
 * 用户实体接口 — JDK Proxy 必须代理接口。
 *
 * <p>为什么需要接口？因为 {@link java.lang.reflect.Proxy} 只能代理接口，
 * 不能代理具体类。这是 JDK Proxy 的固有限制。</p>
 *
 * <p>如果需要代理具体类，可以使用 CGLIB（Spring AOP 的默认方式），
 * 但本 Demo 为了零依赖，只使用 JDK 原生 API。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public interface UserEntity {

    Long getId();
    String getName();
    Integer getAge();
    String getEmail();
    Boolean isDeleted();
}
