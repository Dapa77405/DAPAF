package com.horizon.workdeck.window

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import com.horizon.workdeck.R
import java.text.DecimalFormat

class CalculatorFloatingWindow(
    context: Context,
    windowManager: WindowManager,
    onWindowClosed: (String) -> Unit
) : BaseFloatingWindow(
    context = context,
    windowManager = windowManager,
    title = "Calculator",
    bubbleIconRes = R.drawable.ic_calc,
    startAsBubble = false,
    onWindowClosed = onWindowClosed
) {
    private val expressionBuilder = StringBuilder()
    private val formatter = DecimalFormat("#.########")

    override fun onCreateContentView(container: FrameLayout): View {
        val view =
            LayoutInflater.from(context).inflate(R.layout.view_window_calculator, container, false)

        val tvExpression = view.findViewById<TextView>(R.id.tvCalcExpression)
        val tvResult = view.findViewById<TextView>(R.id.tvCalcResult)

        val digitAndOpButtons = listOf(
            R.id.btn0 to "0", R.id.btn1 to "1", R.id.btn2 to "2",
            R.id.btn3 to "3", R.id.btn4 to "4", R.id.btn5 to "5",
            R.id.btn6 to "6", R.id.btn7 to "7", R.id.btn8 to "8",
            R.id.btn9 to "9", R.id.btnDot to ".",
            R.id.btnAdd to "+", R.id.btnSub to "-",
            R.id.btnMul to "×", R.id.btnDiv to "÷", R.id.btnPercent to "%"
        )

        digitAndOpButtons.forEach { (id, token) ->
            view.findViewById<Button>(id).setOnClickListener {
                expressionBuilder.append(token)
                tvExpression.text = expressionBuilder.toString()
            }
        }

        view.findViewById<Button>(R.id.btnClear).setOnClickListener {
            expressionBuilder.clear()
            tvExpression.text = ""
            tvResult.text = "0"
        }

        view.findViewById<Button>(R.id.btnBackspace).setOnClickListener {
            if (expressionBuilder.isNotEmpty()) {
                expressionBuilder.deleteCharAt(expressionBuilder.length - 1)
                tvExpression.text = expressionBuilder.toString()
            }
        }

        view.findViewById<Button>(R.id.btnEquals).setOnClickListener {
            val expr = expressionBuilder.toString()
            if (expr.isNotEmpty()) {
                try {
                    val value = evaluateMathExpression(expr)
                    val formatted = formatter.format(value)
                    tvResult.text = formatted
                    expressionBuilder.clear()
                    expressionBuilder.append(formatted)
                } catch (_: Exception) {
                    tvResult.text = "Error"
                }
            }
        }

        return view
    }

    private fun evaluateMathExpression(raw: String): Double {
        val clean = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("%", "/100.0")
            .replace("\\s+".toRegex(), "")

        return object {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < clean.length) clean[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < clean.length) throw RuntimeException("Unexpected character")
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    when {
                        eat('+'.code) -> x += parseTerm()
                        eat('-'.code) -> x -= parseTerm()
                        else -> return x
                    }
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    when {
                        eat('*'.code) -> x *= parseFactor()
                        eat('/'.code) -> {
                            val divisor = parseFactor()
                            if (divisor == 0.0) throw ArithmeticException("Division by zero")
                            x /= divisor
                        }
                        else -> return x
                    }
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()

                val startPos = pos
                if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                    while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                    return clean.substring(startPos, pos).toDouble()
                }
                throw RuntimeException("Invalid number")
            }
        }.parse()
    }
}
