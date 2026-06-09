package com.example.apt.field;

/**
 * Boolean 类型字段路径。
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class BooleanField extends FieldPath<Boolean> {

    public BooleanField(String propertyName) {
        super(propertyName);
    }

    @Override
    protected Class<Boolean> getType() {
        return Boolean.class;
    }
}
