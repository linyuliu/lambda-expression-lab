package com.example.apt.field;

/**
 * Integer 类型字段路径。
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public class IntegerField extends FieldPath<Integer> {

    public IntegerField(String propertyName) {
        super(propertyName);
    }

    @Override
    protected Class<Integer> getType() {
        return Integer.class;
    }
}
