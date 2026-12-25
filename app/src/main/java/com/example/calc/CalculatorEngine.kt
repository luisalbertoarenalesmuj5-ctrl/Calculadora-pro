package com.example.calc

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

sealed class CalcEvalResult {
    data class Success(val formatted: String, val value: BigDecimal) : CalcEvalResult()
    data class Error(val message: String) : CalcEvalResult()
    data object Empty : CalcEvalResult()
}

object CalculatorEngine {
    private val MATH_CTX = MathContext(14, RoundingMode.HALF_UP)
    private val OPERATORS = setOf('+', '-', '*', '/')

    fun normalizeExpression(raw: String): String {
        return raw
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace(',', '.')
            .replace(" ", "")
    }

    fun isPureDigits(raw: String): Boolean {
        val cleaned = raw.trim()
        return cleaned.isNotEmpty() && cleaned.all { it.isDigit() }
    }

    fun evaluate(rawExpression: String): CalcEvalResult {
        val expr = normalizeExpression(rawExpression)
        if (expr.isEmpty()) return CalcEvalResult.Empty

        // Trim trailing operators for live evaluation friendliness
        var trimmed = expr
        while (trimmed.isNotEmpty() && trimmed.last() in OPERATORS) {
            trimmed = trimmed.dropLast(1)
        }
        if (trimmed.isEmpty()) return CalcEvalResult.Empty

        return try {
            val tokens = tokenize(trimmed)
            if (tokens.isEmpty()) return CalcEvalResult.Empty
            val value = parseTokens(tokens)
            CalcEvalResult.Success(formatBigDecimal(value), value)
        } catch (_: ArithmeticException) {
            CalcEvalResult.Error("No se puede dividir entre 0")
        } catch (_: Exception) {
            CalcEvalResult.Error("Expresión no válida")
        }
    }

    private sealed class Token {
        data class NumberToken(val value: BigDecimal, val isPercent: Boolean = false) : Token()
        data class OpToken(val op: Char) : Token()
    }

    private fun tokenize(expr: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            val expectUnaryMinus = c == '-' && (tokens.isEmpty() || tokens.last() is Token.OpToken)
            if (c.isDigit() || c == '.' || expectUnaryMinus) {
                val sb = StringBuilder()
                if (expectUnaryMinus) {
                    sb.append('-')
                    i++
                }
                var dotSeen = false
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                    if (expr[i] == '.') {
                        if (dotSeen) break
                        dotSeen = true
                    }
                    sb.append(expr[i])
                    i++
                }
                if (sb.toString() == "-" || sb.toString() == "." || sb.toString() == "-.") {
                    throw IllegalArgumentException("Invalid number")
                }
                val isPercent = if (i < expr.length && expr[i] == '%') {
                    i++
                    true
                } else {
                    false
                }
                tokens.add(Token.NumberToken(BigDecimal(sb.toString()), isPercent))
            } else if (c in OPERATORS) {
                tokens.add(Token.OpToken(c))
                i++
            } else if (c == '%') {
                // Trailing percent without preceding number
                i++
            } else {
                throw IllegalArgumentException("Unexpected char $c")
            }
        }
        return tokens
    }

    private fun parseTokens(tokens: List<Token>): BigDecimal {
        // Resolve multiplication and division first
        val values = mutableListOf<BigDecimal>()
        val ops = mutableListOf<Char>()
        val percentFlags = mutableListOf<Boolean>()

        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            when (token) {
                is Token.NumberToken -> {
                    values.add(token.value)
                    percentFlags.add(token.isPercent)
                }
                is Token.OpToken -> {
                    if (token.op == '*' || token.op == '/') {
                        val next = tokens.getOrNull(i + 1) as? Token.NumberToken
                            ?: throw IllegalArgumentException("Missing operand")
                        val left = values.removeAt(values.lastIndex)
                        val leftIsPercent = percentFlags.removeAt(percentFlags.lastIndex)
                        val effLeft = if (leftIsPercent) left.divide(BigDecimal(100), MATH_CTX) else left
                        val effRight = if (next.isPercent) next.value.divide(BigDecimal(100), MATH_CTX) else next.value
                        val result = if (token.op == '*') {
                            effLeft.multiply(effRight, MATH_CTX)
                        } else {
                            if (effRight.compareTo(BigDecimal.ZERO) == 0) {
                                throw ArithmeticException("Division by zero")
                            }
                            effLeft.divide(effRight, MATH_CTX)
                        }
                        values.add(result)
                        percentFlags.add(false)
                        i++
                    } else {
                        ops.add(token.op)
                    }
                }
            }
            i++
        }

        if (values.isEmpty()) return BigDecimal.ZERO
        var acc = if (percentFlags[0]) values[0].divide(BigDecimal(100), MATH_CTX) else values[0]

        for (j in ops.indices) {
            val op = ops[j]
            val rawRight = values.getOrNull(j + 1) ?: break
            val rightIsPercent = percentFlags.getOrNull(j + 1) ?: false
            val right = if (rightIsPercent) {
                // Contextual percentage for + and -: e.g., 200 + 10% = 220
                acc.multiply(rawRight, MATH_CTX).divide(BigDecimal(100), MATH_CTX)
            } else {
                rawRight
            }
            acc = if (op == '+') acc.add(right, MATH_CTX) else acc.subtract(right, MATH_CTX)
        }
        return acc
    }

    fun formatBigDecimal(value: BigDecimal): String {
        val stripped = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.stripTrailingZeros()
        }
        val plain = if (stripped.scale() < 0) {
            if (stripped.abs() >= BigDecimal("1E12")) {
                stripped.round(MathContext(8, RoundingMode.HALF_UP)).toString()
            } else {
                stripped.toPlainString()
            }
        } else if (stripped.abs() >= BigDecimal("1E12") ||
            (stripped.compareTo(BigDecimal.ZERO) != 0 && stripped.abs() < BigDecimal("1E-8"))
        ) {
            stripped.round(MathContext(8, RoundingMode.HALF_UP)).toString()
        } else {
            stripped.toPlainString()
        }
        return plain
    }

    fun formatClipboardNumber(raw: String): String? {
        val cleaned = raw.trim()
            .replace(",", ".")
            .filter { it.isDigit() || it == '.' || it == '-' }
        return cleaned.takeIf {
            it.isNotEmpty() && runCatching { BigDecimal(it) }.isSuccess
        }
    }

    fun toggleLastNumberSign(expression: String): String {
        if (expression.isEmpty()) return "-"
        var i = expression.length - 1
        while (i >= 0 && (expression[i].isDigit() || expression[i] == '.' || expression[i] == '%' || expression[i] == ',')) {
            i--
        }
        val splitIndex = i + 1
        if (splitIndex >= expression.length) {
            return if (expression.endsWith("−") || expression.endsWith("-")) {
                expression.dropLast(1)
            } else {
                "$expression−"
            }
        }
        val prefix = expression.substring(0, splitIndex)
        val numberPart = expression.substring(splitIndex)
        return if (prefix.endsWith("−") && (prefix.length == 1 || prefix[prefix.length - 2] in "×÷+−-")) {
            prefix.dropLast(1) + numberPart
        } else {
            "${prefix}−$numberPart"
        }
    }

    fun hasOperators(raw: String): Boolean {
        return raw.any { it in setOf('+', '−', '-', '×', '*', '÷', '/', '%') }
    }
}
