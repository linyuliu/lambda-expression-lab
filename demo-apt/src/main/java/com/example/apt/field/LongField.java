package com.example.apt.field;

/**
 * Long 类型字段路径。
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class LongField extends FieldPath<Long> {

    public LongField(String propertyName) {
        super(propertyName);
    }

    @Override
    protected Class<Long> getType() {
        return Long.class;
    }
}
