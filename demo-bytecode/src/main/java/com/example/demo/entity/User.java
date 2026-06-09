package com.example.demo.entity;

import java.util.Objects;

/**
 * 用户实体。
 */
public class User {
    private Long id;
    private String name;
    private Integer age;
    private String email;
    private Boolean deleted;

    public User() {}
    public User(Long id, String name, Integer age, String email, Boolean deleted) {
        this.id = id; this.name = name; this.age = age; this.email = email; this.deleted = deleted;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Integer getAge() { return age; }
    public String getEmail() { return email; }
    public Boolean isDeleted() { return deleted; }

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setAge(Integer age) { this.age = age; }
    public void setEmail(String email) { this.email = email; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User u)) return false;
        return Objects.equals(id, u.id);
    }
    @Override public int hashCode() { return Objects.hash(id); }
    @Override public String toString() {
        return "User{id=%d, name='%s', age=%d}".formatted(id, name, age);
    }
}
