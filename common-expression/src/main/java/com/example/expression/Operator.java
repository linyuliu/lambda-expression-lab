package com.example.expression;

/**
 * 二元比较运算符。
 *
 * <p>覆盖 SQL 标准中的六种基本比较：</p>
 * <ul>
 *   <li>EQ  — 等于 (=)</li>
 *   <li>NE  — 不等于 (!= / &lt;&gt;)</li>
 *   <li>GT  — 大于 (&gt;)</li>
 *   <li>GE  — 大于等于 (&gt;=)</li>
 *   <li>LT  — 小于 (&lt;)</li>
 *   <li>LE  — 小于等于 (&lt;=)</li>
 * </ul>
 *
 * <p>每个运算符携带标准 SQL 符号，方便 SQL 生成器直接使用。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public enum Operator {

    /** 等于 (=) */
    EQ("="),

    /** 不等于 (!=) */
    NE("!="),

    /** 大于 (&gt;) */
    GT(">"),

    /** 大于等于 (&gt;=) */
    GE(">="),

    /** 小于 (&lt;) */
    LT("<"),

    /** 小于等于 (&lt;=) */
    LE("<=");

    private final String symbol;

    Operator(String symbol) {
        this.symbol = symbol;
    }

    /**
     * 返回标准 SQL 符号。
     *
     * @return SQL 比较运算符符号，如 "="、">"
     */
    public String getSymbol() {
        return symbol;
    }

    @Override
    public String toString() {
        return symbol;
    }
}
