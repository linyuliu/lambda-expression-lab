# 为什么 EF Core 比 Java ORM 优雅

> 同样的查询，EF Core 只需要一行，Java ORM 需要各种 workaround。

## 查询对比

### EF Core（C#）

```csharp
// 直接写 Lambda，编译器生成 Expression Tree
var users = await context.Users
    .Where(u => u.Age > 18 && u.Name == "Tom")
    .OrderBy(u => u.Id)
    .ToListAsync();

// 生成的 SQL:
// SELECT * FROM users WHERE age > 18 AND name = 'Tom' ORDER BY id
```

### MyBatis Plus（Java）

```java
// 需要使用方法引用 + LambdaQueryWrapper
LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
wrapper.gt(User::getAge, 18)
       .eq(User::getName, "Tom")
       .orderByAsc(User::getId);
List<User> users = userMapper.selectList(wrapper);

// 生成的 SQL:
// SELECT * FROM user WHERE age > 18 AND name = 'Tom' ORDER BY id
```

### QueryDSL（Java）

```java
// 需要使用编译期生成的 Q 类
QUser user = QUser.user;
List<User> users = queryFactory.selectFrom(user)
    .where(user.age.gt(18).and(user.name.eq("Tom")))
    .orderBy(user.id.asc())
    .fetch();

// 生成的 SQL:
// SELECT * FROM user WHERE age > 18 AND name = 'Tom' ORDER BY id
```

## 为什么 EF Core 更优雅？

### 1. 语言级支持

```csharp
// C# — 编译器直接支持
.Where(u => u.Age > 18)

// Java — 需要框架提供的语法糖
.gt(User::getAge, 18)      // MyBatis Plus
.where(user.age.gt(18))    // QueryDSL
```

### 2. 类型安全

```csharp
// C# — 编译器检查类型
.Where(u => u.Age > 18)  // 如果 Age 是 String，编译报错

// Java — 运行时才发现错误
.gt(User::getAge, "18")  // MyBatis Plus 不报错，但 SQL 会出问题
```

### 3. IDE 支持

```csharp
// C# — 完整的 IntelliSense
.Where(u => u.Age > 18)
//        ↑ 自动补全: Age, Name, Email, CreatedAt...

// Java — 需要额外插件
QUser.user.age  // 需要 apt-maven-plugin 生成 Q 类
```

## Java 的补偿方案

| 方案 | 写法 | 优雅程度 |
|------|------|---------|
| MyBatis Plus | `.gt(User::getAge, 18)` | ★★★ |
| QueryDSL | `user.age.gt(18)` | ★★★★ |
| Drink | `u -> u.getAge() > 18` | ★★★★★ |
| JDK Proxy | `.field(User::getAge).gt(18)` | ★★★★ |

Drink 是最接近 EF Core 的方案，但需要 Javac Plugin。

## 结论

EF Core 的优雅来自 **C# 语言级的 Expression Tree 支持**。Java 没有这个特性，所以 ORM 框架需要各种 workaround。

但 Java 的方案也有自己的优势：
- **性能更好** — 字节码直接执行，不需要遍历 AST
- **灵活性更高** — 可以选择最适合的技术路线
- **生态更丰富** — MyBatis Plus、QueryDSL、MyBatis Flex 各有特色

## 下一步

- [09-未来 JX ORM 设计](09-未来JXORM设计.md) — 基于本项目的思考
