package com.example.expression;

/**
 * 逻辑运算符。
 *
 * <p>用于组合多个条件表达式：</p>
 * <ul>
 *   <li>AND — 逻辑与，所有子表达式都为真时结果为真</li>
 *   <li>OR  — 逻辑或，任一子表达式为真时结果为真</li>
 *   <li>NOT — 逻辑非，取反（单目运算符，仅作用于一个子表达式）</li>
 * </ul>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public enum LogicalOperator {

    /** 逻辑与 */
    AND,

    /** 逻辑或 */
    OR,

    /** 逻辑非（单目） */
    NOT
}
