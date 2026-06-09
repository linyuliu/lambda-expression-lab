package com.example.demo.entity;

import java.util.Objects;

/**
 * 用户实体 — 模拟 ORM 中的数据模型。
 *
 * <p>所有 demo 模块共享类似的实体结构，便于对比不同技术路线的实现差异。</p>
 *
 * <p>注意：不使用 Lombok，手写 getter/setter — 教学项目需要清晰透明。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class User {

    private Long id;
    private String name;
    private Integer age;
    private String email;
    private Boolean deleted;

    public User() {}

    public User(Long id, String name, Integer age, String email, Boolean deleted) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.email = email;
        this.deleted = deleted;
    }

    /** 便捷构造器（不含 id，用于测试数据生成） */
    public User(String name, Integer age, String email) {
        this.name = name;
        this.age = age;
        this.email = email;
        this.deleted = false;
    }

    // === Getter（Method Reference 路线的核心：User::getAge 等） ===

    public Long getId() { return id; }
    public String getName() { return name; }
    public Integer getAge() { return age; }
    public String getEmail() { return email; }
    public Boolean isDeleted() { return deleted; }

    // === Setter ===

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setAge(Integer age) { this.age = age; }
    public void setEmail(String email) { this.email = email; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User user)) return false;
        return Objects.equals(id, user.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "User{id=%d, name='%s', age=%d, email='%s', deleted=%s}"
            .formatted(id, name, age, email, deleted);
    }
}
