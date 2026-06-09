package com.example.apt.field;

/**
 * String 类型字段路径。
 *
 * <p>额外支持 LIKE / STARTS_WITH / ENDS_WITH / CONTAINS 等字符串操作。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class StringField extends FieldPath<String> {

    public StringField(String propertyName) {
        super(propertyName);
    }

    @Override
    protected Class<String> getType() {
        return String.class;
    }
}
