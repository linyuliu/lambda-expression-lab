package com.example.benchmark.model;

/**
 * 用户实体接口 — JDK Proxy 路线需要。
 */
public interface UserEntity {
    Long getId();
    String getName();
    Integer getAge();
    String getEmail();
    Boolean isDeleted();
}
