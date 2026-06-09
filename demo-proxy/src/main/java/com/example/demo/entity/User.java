package com.example.demo.entity;

import java.util.Objects;

/**
 * 用户实体 — JDK Proxy 路线的代理目标。
 *
 * <p>注意：与 Method Reference 路线不同，这里实体类必须是<b>接口</b>或<b>有接口</b>，
 * 因为 JDK Proxy 只能代理接口方法。</p>
 *
 * <p>本 Demo 使用接口 {@link UserEntity} + 实现类的方式，
 * 代理时只代理接口，运行时传入真实对象。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class User implements UserEntity {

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

    @Override public Long getId() { return id; }
    @Override public String getName() { return name; }
    @Override public Integer getAge() { return age; }
    @Override public String getEmail() { return email; }
    @Override public Boolean isDeleted() { return deleted; }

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
