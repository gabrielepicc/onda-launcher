// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {

    @Test fun precedence() = assertEquals("14", Calculator.evaluate("2+3*4"))
    @Test fun parentheses() = assertEquals("20", Calculator.evaluate("(2+3)*4"))
    @Test fun decimalComma() = assertEquals("3,75", Calculator.evaluate("1,5*2,5"))
    @Test fun percent() = assertEquals("12,5", Calculator.evaluate("50%*25"))
    @Test fun percentAtEnd() = assertEquals("200,1", Calculator.evaluate("200+10%"))
    @Test fun modulo() = assertEquals("1", Calculator.evaluate("10%3"))
    @Test fun power() = assertEquals("1024", Calculator.evaluate("2^10"))
    @Test fun powerIsRightAssociative() = assertEquals("512", Calculator.evaluate("2^3^2"))
    @Test fun unaryMinus() = assertEquals("-6", Calculator.evaluate("-2*3"))
    @Test fun xAsMultiply() = assertEquals("21", Calculator.evaluate("3x7"))
    @Test fun plainNumberIsNotAnExpression() = assertNull(Calculator.evaluate("42"))
    @Test fun textIsNotAnExpression() = assertNull(Calculator.evaluate("whatsapp"))
    @Test fun divisionByZeroIsNull() = assertNull(Calculator.evaluate("1/0"))
    @Test fun unbalancedIsNull() = assertNull(Calculator.evaluate("(1+2"))

    @Test fun implicitMultiplication() {
        assertEquals("8", Calculator.evaluate("2(1+3)"))
        assertEquals("21", Calculator.evaluate("(1+2)(3+4)"))
        assertEquals("6,28318530718", Calculator.evaluate("2pi", calcMode = true))
        assertEquals("6", Calculator.evaluate("3sqrt(4)"))
    }

    @Test fun functions() {
        assertEquals("5", Calculator.evaluate("abs(-5)"))
        assertEquals("120", Calculator.evaluate("fact(5)"))
        assertEquals("3,14", Calculator.evaluate("round(3,14159, 2)"))
        assertEquals("3", Calculator.evaluate("round(3,14159)"))
        assertEquals("2", Calculator.evaluate("floor(2,7)"))
        assertEquals("3", Calculator.evaluate("ceiling(2,1)"))
        assertEquals("1", Calculator.evaluate("min(3, 1, 2)"))
        assertEquals("9", Calculator.evaluate("max(3;9;2)"))
        assertEquals("2", Calculator.evaluate("log10(100)"))
        assertEquals("1", Calculator.evaluate("log(e)", calcMode = true))
        assertEquals("1,5", Calculator.evaluate("sqrt(2,25)"))
    }

    @Test fun trigonometry() {
        assertEquals("0", Calculator.evaluate("sin(0)"))
        assertEquals("1", Calculator.evaluate("cos(0)"))
        assertEquals("30", Calculator.evaluate("asin(0,5)"))
        assertEquals("90", Calculator.evaluate("deg(pi/2)"))
        assertEquals("3,14159265359", Calculator.evaluate("rad(180)"))
    }

    @Test fun comparisonsAndLogic() {
        assertEquals("1", Calculator.evaluate("3>2"))
        assertEquals("0", Calculator.evaluate("3<2"))
        assertEquals("1", Calculator.evaluate("2+2==4"))
        assertEquals("1", Calculator.evaluate("1!=2"))
        assertEquals("0", Calculator.evaluate("1>0&&0>1"))
        assertEquals("1", Calculator.evaluate("1>0||0>1"))
        assertEquals("0", Calculator.evaluate("!(1>0)"))
    }

    @Test fun random() {
        repeat(20) {
            val v = Calculator.evaluate("random(1, 6)")!!.toInt()
            assertTrue(v in 1..6)
        }
    }

    @Test fun constantsOnlyWithCalcPrefix() {
        assertNull(Calculator.evaluate("pi"))
        assertNull(Calculator.evaluate("e"))
        assertEquals("3,14159265359", Calculator.evaluate("pi", calcMode = true))
        assertEquals("3,14159265359", Calculator.evaluate("π", calcMode = true))
    }

    @Test fun appNamesAreNotCalculations() {
        listOf("Max", "covid-19", "3-in-1", "2048 (game)", "F1 TV", "4k video", "Excel").forEach {
            assertNull(it, Calculator.evaluate(it))
        }
    }

    @Test fun badCallsAreNull() {
        assertNull(Calculator.evaluate("fact(-1)"))
        assertNull(Calculator.evaluate("foo(2)"))
        assertNull(Calculator.evaluate("sqrt(-1)"))
        // Virgola ambigua: nessun risultato invece di uno sbagliato
        assertNull(Calculator.evaluate("max(3,9,2)"))
    }
}
