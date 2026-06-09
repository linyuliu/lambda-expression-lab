package com.example.benchmark.model;

/**
 * 用户实体 — JDK 8 兼容。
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

    public Long getId() { return id; }
    public String getName() { return name; }
    public Integer getAge() { return age; }
    public String getEmail() { return email; }
    public Boolean isDeleted() { return deleted; }
}
