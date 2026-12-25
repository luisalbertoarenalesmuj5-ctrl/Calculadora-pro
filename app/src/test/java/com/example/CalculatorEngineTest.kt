package com.example

import com.example.calc.CalcEvalResult
import com.example.calc.CalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {
    @Test
    fun additionAndPrecedenceWork() {
        val result = CalculatorEngine.evaluate("2+3×4")
        assertTrue(result is CalcEvalResult.Success)
        assertEquals("14", (result as CalcEvalResult.Success).formatted)
    }

    @Test
    fun decimalAdditionHasNoFloatingPointError() {
        val result = CalculatorEngine.evaluate("0.1+0.2")
        assertTrue(result is CalcEvalResult.Success)
        assertEquals("0.3", (result as CalcEvalResult.Success).formatted)
    }

    @Test
    fun contextualPercentageWorks() {
        val addPct = CalculatorEngine.evaluate("200+10%") as CalcEvalResult.Success
        assertEquals("220", addPct.formatted)

        val mulPct = CalculatorEngine.evaluate("50×20%") as CalcEvalResult.Success
        assertEquals("10", mulPct.formatted)

        val standalonePct = CalculatorEngine.evaluate("25%") as CalcEvalResult.Success
        assertEquals("0.25", standalonePct.formatted)
    }

    @Test
    fun divisionByZeroReturnsSpanishError() {
        val result = CalculatorEngine.evaluate("9÷0")
        assertTrue(result is CalcEvalResult.Error)
        assertEquals("No se puede dividir entre 0", (result as CalcEvalResult.Error).message)
    }

    @Test
    fun clipboardSanitizationExtractsValidNumber() {
        assertEquals("123.45", CalculatorEngine.formatClipboardNumber("  $ 123,45  "))
        assertNull(CalculatorEngine.formatClipboardNumber("sin números"))
    }
}
