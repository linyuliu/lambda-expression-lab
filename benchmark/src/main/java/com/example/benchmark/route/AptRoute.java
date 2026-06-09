package com.example.benchmark.route;

import com.example.benchmark.expr.Expr;
import com.example.benchmark.model.User;

/**
 * 路线 2: APT（QueryDSL / MyBatis Flex 路线）。
 *
 * <p>输入: QUser.user.age（编译期生成的元模型字段引用）
 * 输出: Expr.property("age", Integer.class)</p>
 *
 * <p>原理: 编译期注解处理器扫描实体字段，生成 Q 类。
 * Q 类的字段是预生成的 FieldPath 对象，持有属性名和类型。</p>
 *
 * <p>本类模拟 Q 类的行为：直接用字段存储属性元信息，
 * 衡量的是「从预生成元模型构建 Expr」的开销。</p>
 */
public final class AptRoute {

    // ============================================================
    // 模拟 Q 类（编译期自动生成，这里手写等价物）
    // ============================================================

    /** 模拟 FieldPath —— Q 类中每个字段的类型 */
    public static final class Field {
        private final String name;
        private final Class<?> type;

        public Field(String name, Class<?> type) {
            this.name = name;
            this.type = type;
        }

        public Expr gt(Object value) {
            return Expr.compare("GT", Expr.property(name, type), Expr.constant(value));
        }

        public Expr eq(Object value) {
            return Expr.compare("EQ", Expr.property(name, type), Expr.constant(value));
        }

        public Expr lt(Object value) {
            return Expr.compare("LT", Expr.property(name, type), Expr.constant(value));
        }

        public Expr ge(Object value) {
            return Expr.compare("GE", Expr.property(name, type), Expr.constant(value));
        }

        public Expr le(Object value) {
            return Expr.compare("LE", Expr.property(name, type), Expr.constant(value));
        }
    }

    // ============================================================
    // 模拟 QUser（编译期自动生成的元模型）
    // ============================================================

    public static final class QUser {
        public static final QUser user = new QUser();
        public final Field id = new Field("id", Long.class);
        public final Field name = new Field("name", String.class);
        public final Field age = new Field("age", Integer.class);
        public final Field email = new Field("email", String.class);
        public final Field deleted = new Field("deleted", Boolean.class);
        private QUser() {}
    }

    // ============================================================
    // 解析方法
    // ============================================================

    /**
     * 从 Q 类字段引用解析属性，产出 Expr。
     * 直接读取 Field 对象的 name 和 type，几乎零开销。
     */
    public static Expr parseProperty(Field field) {
        return Expr.property(field.name, field.type);
    }

    /**
     * 完整场景: age > 18
     */
    public static Expr parseAgeGt18() {
        return QUser.user.age.gt(18);
    }

    /**
     * 完整场景: age > 18 AND name = "Tom"
     */
    public static Expr parseAgeGt18AndNameEq() {
        return Expr.and(
            QUser.user.age.gt(18),
            QUser.user.name.eq("Tom")
        );
    }
}
