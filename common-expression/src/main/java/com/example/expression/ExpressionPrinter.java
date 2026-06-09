package com.example.expression;

/**
 * 表达式树形打印器 — 将 Expression 树格式化为人类可读的缩进文本。
 *
 * <p>输出示例（{@code age > 18 AND name = "Tom"}）：</p>
 * <pre>
 * AND
 *   ├── GT
 *   │   ├── Property(age)
 *   │   └── Constant(18)
 *   └── EQ
 *       ├── Property(name)
 *       └── Constant("Tom")
 * </pre>
 *
 * <p>用于调试和文档输出，帮助开发者直观理解表达式树结构。</p>
 *
 * @author lambda-expression-lab
 * @since 1.0
 */
public final class ExpressionPrinter implements ExpressionVisitor<String> {

    /** 当前缩进层级 */
    private int indent = 0;

    /** 缩进单元（每层 2 个空格） */
    private static final String INDENT_UNIT = "  ";

    /**
     * 打印整个表达式树。
     *
     * @param expression 根表达式
     * @return 树形格式的字符串
     */
    public String print(Expression expression) {
        indent = 0;
        return expression.accept(this);
    }

    /**
     * 静态便捷方法 — 一行代码打印表达式。
     *
     * @param expression 要打印的表达式
     * @return 树形格式的字符串
     */
    public static String format(Expression expression) {
        return new ExpressionPrinter().print(expression);
    }

    @Override
    public String visitProperty(PropertyExpression expr) {
        return "Property(" + expr.getFullPath() + ")";
    }

    @Override
    public String visitConstant(ConstantExpression expr) {
        return "Constant(" + expr + ")";
    }

    @Override
    public String visitBinary(BinaryExpression expr) {
        String op = expr.getOperator().getSymbol();
        indent++;
        String left = expr.getLeft().accept(this);
        String right = expr.getRight().accept(this);
        indent--;
        return op + "\n" + pad() + "├── " + left + "\n" + pad() + "└── " + right;
    }

    @Override
    public String visitLogical(LogicalExpression expr) {
        String op = expr.getOperator().toString();
        indent++;
        StringBuilder sb = new StringBuilder();
        sb.append(op).append("\n");
        java.util.List<Expression> operands = expr.getOperands();
        for (int i = 0; i < operands.size(); i++) {
            boolean isLast = (i == operands.size() - 1);
            String branch = isLast ? "└── " : "├── ";
            sb.append(pad()).append(branch).append(operands.get(i).accept(this));
            if (!isLast) sb.append("\n");
        }
        indent--;
        return sb.toString();
    }

    @Override
    public String visitMethodCall(MethodCallExpression expr) {
        String args = expr.getArguments().stream()
            .map(a -> a.accept(this))
            .reduce((a, b) -> a + ", " + b)
            .orElse("");
        return expr.getMethodName() + "(" + expr.getTarget().accept(this) + ", " + args + ")";
    }

    @Override
    public String visitIn(InExpression expr) {
        indent++;
        String prop = expr.getProperty().accept(this);
        String vals = expr.getValues().stream()
            .map(v -> v.accept(this))
            .reduce((a, b) -> a + ", " + b)
            .orElse("");
        indent--;
        return "IN\n" + pad() + "├── " + prop + "\n" + pad() + "└── [" + vals + "]";
    }

    @Override
    public String visitLike(LikeExpression expr) {
        indent++;
        String prop = expr.getProperty().accept(this);
        indent--;
        return "LIKE\n" + pad() + "├── " + prop + "\n" + pad() + "└── \"" + expr.getPattern() + "\"";
    }

    @Override
    public String visitNot(NotExpression expr) {
        indent++;
        String operand = expr.getOperand().accept(this);
        indent--;
        return "NOT\n" + pad() + "└── " + operand;
    }

    /**
     * 生成当前层级的缩进前缀。
     */
    private String pad() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < indent; i++) {
            sb.append(INDENT_UNIT);
        }
        return sb.toString();
    }
}
