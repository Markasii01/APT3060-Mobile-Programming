package com.example.scientificcalculator;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Recursive-descent expression evaluator for the Scientific Calculator.
 *
 * Order of operations (BODMAS), lowest to highest precedence:
 *   expression := term ( ('+' | '−') term )*
 *   term       := unary ( ('×' | '÷' | '%') unary | <implicit ×> unary )*
 *   unary      := ('−' | '+') unary | power
 *   power      := postfix ( '^' unary )?          (right-associative)
 *   postfix    := primary ( '²' )*
 *   primary    := number | 'π' | 'e' | '(' expression ')'
 *               | ('sin'|'cos'|'tan'|'log'|'ln') '(' expression ')'
 *               | '√' postfix
 *
 * Implicit multiplication is supported, e.g. 2π, 3(4+1), (2)(3), 2sin(30).
 * Missing closing brackets at the end are closed automatically, e.g. "sin(30".
 */
public class ExpressionEvaluator {

    /** Thrown for any invalid input or undefined mathematical operation. */
    public static class CalculatorException extends Exception {
        public CalculatorException(String message) {
            super(message);
        }
    }

    private static final double EPSILON = 1e-12;

    private String input;
    private int pos;
    private boolean degrees = true;

    public void setDegreeMode(boolean degrees) {
        this.degrees = degrees;
    }

    public boolean isDegreeMode() {
        return degrees;
    }

    /** Evaluates the expression and returns the numeric result. */
    public double evaluate(String expression) throws CalculatorException {
        if (expression == null || expression.trim().isEmpty()) {
            throw new CalculatorException("Please enter an expression");
        }
        input = autoCloseBrackets(expression.replace(" ", ""));
        pos = 0;

        double result = parseExpression();
        if (pos < input.length()) {
            throw new CalculatorException("Invalid expression");
        }
        if (Double.isNaN(result) || Double.isInfinite(result)) {
            throw new CalculatorException("Math error");
        }
        return result;
    }

    /** Formats a result: up to 12 significant digits, no trailing zeros. */
    public static String format(double value) {
        if (Math.abs(value) < EPSILON) {
            return "0";
        }
        BigDecimal bd = new BigDecimal(value).round(new MathContext(12)).stripTrailingZeros();
        double abs = Math.abs(value);
        if (abs >= 1e15 || abs < 1e-9) {
            return bd.toString().replace("E+", "E");   // scientific notation for extremes
        }
        return bd.toPlainString();
    }

    // ---------------------------------------------------------------- grammar

    private double parseExpression() throws CalculatorException {
        double value = parseTerm();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '+') {
                pos++;
                value += parseTerm();
            } else if (c == '−' || c == '-') {
                pos++;
                value -= parseTerm();
            } else {
                break;
            }
        }
        return value;
    }

    private double parseTerm() throws CalculatorException {
        double value = parseUnary();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '×' || c == '*') {
                pos++;
                value *= parseUnary();
            } else if (c == '÷' || c == '/') {
                pos++;
                double divisor = parseUnary();
                if (Math.abs(divisor) < EPSILON) {
                    throw new CalculatorException("Cannot divide by zero");
                }
                value /= divisor;
            } else if (c == '%') {
                pos++;
                double divisor = parseUnary();
                if (Math.abs(divisor) < EPSILON) {
                    throw new CalculatorException("Cannot take modulus by zero");
                }
                value %= divisor;
            } else if (startsOperand(c)) {
                // implicit multiplication: 2π, 3(4), 2sin(30)
                value *= parseUnary();
            } else {
                break;
            }
        }
        return value;
    }

    private double parseUnary() throws CalculatorException {
        if (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '−' || c == '-') {
                pos++;
                return -parseUnary();
            }
            if (c == '+') {
                pos++;
                return parseUnary();
            }
        }
        return parsePower();
    }

    private double parsePower() throws CalculatorException {
        double base = parsePostfix();
        if (pos < input.length() && input.charAt(pos) == '^') {
            pos++;
            double exponent = parseUnary();          // right-associative
            double result = Math.pow(base, exponent);
            if (Double.isNaN(result)) {
                throw new CalculatorException("Invalid power (negative base with fractional exponent)");
            }
            if (Double.isInfinite(result)) {
                throw new CalculatorException(base == 0 ? "Cannot divide by zero" : "Result too large");
            }
            return result;
        }
        return base;
    }

    private double parsePostfix() throws CalculatorException {
        double value = parsePrimary();
        while (pos < input.length() && input.charAt(pos) == '²') {
            pos++;
            value = value * value;
        }
        return value;
    }

    private double parsePrimary() throws CalculatorException {
        if (pos >= input.length()) {
            throw new CalculatorException("Incomplete expression");
        }
        char c = input.charAt(pos);

        if (Character.isDigit(c) || c == '.') {
            return parseNumber();
        }
        if (c == 'π') {
            pos++;
            return Math.PI;
        }
        if (c == '(') {
            pos++;
            if (pos < input.length() && input.charAt(pos) == ')') {
                throw new CalculatorException("Empty brackets");
            }
            double value = parseExpression();
            expect(')');
            return value;
        }
        if (c == '√') {
            pos++;
            double operand = parsePostfix();
            if (operand < 0) {
                throw new CalculatorException("Cannot take square root of a negative number");
            }
            return Math.sqrt(operand);
        }
        if (matchWord("sin")) return trig("sin", parseFunctionArgument());
        if (matchWord("cos")) return trig("cos", parseFunctionArgument());
        if (matchWord("tan")) return trig("tan", parseFunctionArgument());
        if (matchWord("log")) return log10(parseFunctionArgument());
        if (matchWord("ln"))  return ln(parseFunctionArgument());
        if (c == 'e') {                               // checked after the words above
            pos++;
            return Math.E;
        }
        throw new CalculatorException("Invalid expression");
    }

    // ---------------------------------------------------------------- helpers

    private double parseNumber() throws CalculatorException {
        int start = pos;
        boolean seenDot = false;
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (Character.isDigit(c)) {
                pos++;
            } else if (c == '.') {
                if (seenDot) throw new CalculatorException("Invalid number");
                seenDot = true;
                pos++;
            } else {
                break;
            }
        }
        String number = input.substring(start, pos);
        if (number.equals(".")) {
            throw new CalculatorException("Invalid number");
        }
        return Double.parseDouble(number);
    }

    /** Function argument: "(expr)" or, without brackets, a single operand like sin30. */
    private double parseFunctionArgument() throws CalculatorException {
        if (pos < input.length() && input.charAt(pos) == '(') {
            return parsePrimary();
        }
        return parseUnary();
    }

    private double trig(String fn, double x) throws CalculatorException {
        double angle = degrees ? Math.toRadians(x) : x;
        switch (fn) {
            case "sin":
                return Math.sin(angle);
            case "cos":
                return Math.cos(angle);
            default:
                if (Math.abs(Math.cos(angle)) < 1e-10) {
                    throw new CalculatorException("tan is undefined for this angle");
                }
                return Math.tan(angle);
        }
    }

    private double log10(double x) throws CalculatorException {
        if (x <= 0) {
            throw new CalculatorException("log is undefined for zero or negative numbers");
        }
        return Math.log10(x);
    }

    private double ln(double x) throws CalculatorException {
        if (x <= 0) {
            throw new CalculatorException("ln is undefined for zero or negative numbers");
        }
        return Math.log(x);
    }

    private boolean matchWord(String word) {
        if (input.startsWith(word, pos)) {
            pos += word.length();
            return true;
        }
        return false;
    }

    private void expect(char c) throws CalculatorException {
        if (pos < input.length() && input.charAt(pos) == c) {
            pos++;
        } else {
            throw new CalculatorException("Mismatched brackets");
        }
    }

    private boolean startsOperand(char c) {
        return Character.isDigit(c) || c == '.' || c == '(' || c == 'π' || c == 'e'
                || c == '√' || c == 's' || c == 'c' || c == 't' || c == 'l';
    }

    /** Appends any missing ')' so "sin(30" works; rejects extra ')'. */
    private static String autoCloseBrackets(String s) throws CalculatorException {
        int open = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') open++;
            else if (c == ')') {
                open--;
                if (open < 0) throw new CalculatorException("Mismatched brackets");
            }
        }
        StringBuilder sb = new StringBuilder(s);
        for (int i = 0; i < open; i++) sb.append(')');
        return sb.toString();
    }
}
