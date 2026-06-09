package com.example.demo.model;

import com.example.apt.ExpressionEntity;

/**
 * 用户实体 — 被 {@code @ExpressionEntity} 标注。
 *
 * <p>在真实的 QueryDSL / MyBatis Flex 项目中，编译期会自动扫描此注解，
 * 生成对应的 {@code QUser} 类。</p>
 *
 * <p>本 Demo 中，{@code QUser} 已手写在 {@code com.example.demo.model.QUser}，
 * 展示了处理器自动生成的输出结果。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
@ExpressionEntity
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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Boolean isDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }

    @Override
    public String toString() {
        return "User{id=%d, name='%s', age=%d, email='%s', deleted=%s}"
            .formatted(id, name, age, email, deleted);
    }
}
