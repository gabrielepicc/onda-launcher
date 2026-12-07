// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.util

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

/**
 * Calcolatrice della barra di ricerca.
 *
 * - Operatori: + − × ÷ ^, parentesi, "x" tra due numeri come moltiplicazione, ":" come divisione.
 * - `%`: resto se seguito da un numero (`10%3` = 1), altrimenti percentuale (`50%*25`, `200+10%`).
 * - Moltiplicazione implicita: `2(1+3)`, `2pi`, `(1+2)(3+4)`, `3sqrt(4)`.
 * - Funzioni: abs, sqrt, log (naturale), log10, fact, round(n; cifre), floor, ceiling/ceil, min, max,
 *   random() / random(a; b), sin/cos/tan (radianti), asin/acos (gradi), rad, deg. Costanti pi (π) ed e.
 * - Confronti (> < >= <= == !=) e logica (&& || !): vero = 1, falso = 0.
 * - Virgola decimale all'italiana: gli argomenti si separano con ";" o con virgola e spazio (`round(3,14159, 2)`).
 *   Una virgola ambigua (`max(3,9,2)`) non dà un numero sbagliato: semplicemente nessun risultato.
 */
object Calculator {

    /**
     * Risultato formattato, oppure null se il testo non è un'espressione.
     * Nella ricerca normale ([calcMode] falso) serve almeno una cifra e un operatore o una funzione,
     * così nomi di app come "Max" o "e" non diventano calcoli; con il prefisso "=" valgono anche `pi` o `e`.
     */
    fun evaluate(input: String, calcMode: Boolean = false): String? {
        val expr = normalize(input)
        if (expr.isEmpty()) return null
        if (!calcMode) {
            if (expr.none { it.isDigit() }) return null
            if (expr.none { it in OPERATORS } && '(' !in expr) return null
        } else if (expr.all { it.isDigit() || it == ',' || it == '.' }) {
            return null
        }
        val value = runCatching { Parser(expr).parse() }.getOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null
        return format(value)
    }

    private const val OPERATORS = "+-*/^%<>=!&|"

    private fun normalize(input: String): String = input
        .replace(ARG_SEPARATOR, ";")
        .replace(" ", "")
        .replace('×', '*').replace('÷', '/').replace(':', '/').replace("π", "pi")
        .let { TIMES_X.replace(it, "*") }
        .lowercase()

    /** Virgola seguita da spazi: separa gli argomenti, mentre "3,5" resta un decimale. */
    private val ARG_SEPARATOR = Regex(",\\s+")

    /** "x" come moltiplicazione solo tra un numero (o una parentesi) e un altro: "max" resta una funzione. */
    private val TIMES_X = Regex("(?<=[\\d)])[xX](?=[\\d(])")

    private fun format(v: Double): String {
        val bd = BigDecimal(v).round(MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros()
        val plain = if (bd.scale() < 0) bd.setScale(0).toPlainString() else bd.toPlainString()
        return plain.replace('.', ',')
    }

    private fun Boolean.num(): Double = if (this) 1.0 else 0.0

    private fun factorial(n: Double): Double {
        require(n >= 0 && n == floor(n) && n <= 170) { "fattoriale non valido" }
        var r = 1.0
        for (i in 2..n.toInt()) r *= i
        return r
    }

    private fun roundTo(n: Double, digits: Int): Double =
        BigDecimal(n).setScale(digits, RoundingMode.HALF_UP).toDouble()

    private class Parser(private val s: String) {
        private var pos = 0

        fun parse(): Double {
            val v = or()
            require(pos == s.length) { "token inatteso" }
            return v
        }

        private fun peek(offset: Int = 0): Char? = s.getOrNull(pos + offset)

        private fun eat(token: String): Boolean {
            if (!s.startsWith(token, pos)) return false
            pos += token.length
            return true
        }

        private fun or(): Double {
            var v = and()
            while (eat("||")) { val r = and(); v = (v != 0.0 || r != 0.0).num() }
            return v
        }

        private fun and(): Double {
            var v = comparison()
            while (eat("&&")) { val r = comparison(); v = (v != 0.0 && r != 0.0).num() }
            return v
        }

        private fun comparison(): Double {
            var v = expression()
            while (true) {
                v = when {
                    eat("==") -> (v == expression()).num()
                    eat("!=") -> (v != expression()).num()
                    eat(">=") -> (v >= expression()).num()
                    eat("<=") -> (v <= expression()).num()
                    eat(">") -> (v > expression()).num()
                    eat("<") -> (v < expression()).num()
                    else -> return v
                }
            }
        }

        private fun expression(): Double {
            var v = term()
            while (true) {
                v = when (peek()) {
                    '+' -> { pos++; v + term() }
                    '-' -> { pos++; v - term() }
                    else -> return v
                }
            }
        }

        private fun startsOperand(c: Char?): Boolean = c != null && (c.isDigit() || c == '(' || c.isLetter() || c == '.')

        private fun term(): Double {
            var v = power()
            while (true) {
                val c = peek()
                v = when {
                    c == '*' -> { pos++; v * power() }
                    c == '/' -> { pos++; v / power() }
                    // Resto se dopo % c'è un numero, altrimenti percentuale
                    c == '%' -> { pos++; if (startsOperand(peek())) v.rem(power()) else v / 100.0 }
                    // Moltiplicazione implicita: 2(1+3), 2pi, (1+2)(3+4)
                    c == '(' || c?.isLetter() == true -> v * power()
                    else -> return v
                }
            }
        }

        private fun power(): Double {
            val base = unary()
            // Associativa a destra: 2^3^2 = 2^9
            return if (peek() == '^') { pos++; base.pow(power()) } else base
        }

        private fun unary(): Double = when {
            peek() == '-' -> { pos++; -unary() }
            peek() == '+' -> { pos++; unary() }
            peek() == '!' && peek(1) != '=' -> { pos++; (unary() == 0.0).num() }
            else -> primary()
        }

        private fun primary(): Double {
            val c = peek() ?: error("fine inattesa")
            if (c == '(') {
                pos++
                val v = or()
                require(peek() == ')') { "manca )" }
                pos++
                return v
            }
            if (c.isLetter()) return word()
            return number()
        }

        private fun number(): Double {
            val start = pos
            val text = StringBuilder()
            var dot = false
            while (true) {
                val c = peek() ?: break
                when {
                    c.isDigit() -> text.append(c)
                    (c == '.' || c == ',') && !dot && peek(1)?.isDigit() == true -> { dot = true; text.append('.') }
                    else -> break
                }
                pos++
            }
            require(pos > start) { "numero atteso" }
            return text.toString().toDouble()
        }

        private fun word(): Double {
            val start = pos
            while (peek()?.let { it.isLetterOrDigit() } == true) pos++
            val name = s.substring(start, pos)
            when (name) {
                "pi" -> return Math.PI
                "e" -> return Math.E
            }
            require(peek() == '(') { "funzione sconosciuta" }
            pos++
            val args = mutableListOf<Double>()
            if (peek() != ')') {
                args += or()
                while (peek() == ';') { pos++; args += or() }
            }
            require(peek() == ')') { "manca )" }
            pos++
            return call(name, args)
        }

        private fun call(name: String, a: List<Double>): Double {
            fun one(): Double { require(a.size == 1) { "un argomento" }; return a[0] }
            return when (name) {
                "abs" -> abs(one())
                "sqrt" -> sqrt(one())
                "log", "ln" -> ln(one())
                "log10" -> log10(one())
                "fact" -> factorial(one())
                "floor" -> floor(one())
                "ceiling", "ceil" -> ceil(one())
                "round" -> when (a.size) {
                    1 -> roundTo(a[0], 0)
                    2 -> roundTo(a[0], a[1].toInt().coerceIn(0, 12))
                    else -> error("round(n; cifre)")
                }
                "min" -> { require(a.isNotEmpty()); a.min() }
                "max" -> { require(a.isNotEmpty()); a.max() }
                "random" -> when (a.size) {
                    0 -> Random.nextDouble()
                    2 -> { val lo = ceil(minOf(a[0], a[1])).toLong(); val hi = floor(maxOf(a[0], a[1])).toLong(); Random.nextLong(lo, hi + 1).toDouble() }
                    else -> error("random() o random(a; b)")
                }
                "sin" -> sin(one())
                "cos" -> cos(one())
                "tan" -> tan(one())
                "asin" -> Math.toDegrees(asin(one()))
                "acos" -> Math.toDegrees(acos(one()))
                "rad" -> Math.toRadians(one())
                "deg" -> Math.toDegrees(one())
                else -> error("funzione sconosciuta")
            }
        }
    }
}
