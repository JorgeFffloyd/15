package com.example.tspandroid

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Locale
import kotlin.math.max

class MainActivity : Activity() {
    private val ink = Color.rgb(25, 35, 55)
    private val muted = Color.rgb(105, 117, 139)
    private val blue = Color.rgb(37, 99, 235)
    private val fields = mutableListOf<MutableList<EditText>>()
    private lateinit var sizeSpinner: Spinner
    private lateinit var matrixHost: LinearLayout
    private lateinit var resultBox: LinearLayout
    private lateinit var solveButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(245, 247, 251)
        window.navigationBarColor = Color.rgb(245, 247, 251)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        buildScreen()
        rebuildMatrix(5)
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(245, 247, 251)) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }
        scroll.addView(page)

        page.addView(label("ОПЕРАЦИОННЫЕ ИССЛЕДОВАНИЯ", 11, muted, true).apply {
            letterSpacing = 0.12f
            setPadding(0, dp(4), 0, dp(8))
        })
        page.addView(label("Задача коммивояжёра", 27, ink, true))
        page.addView(label("Поиск кратчайшего замкнутого маршрута методом ветвей и границ.", 14, muted).apply {
            setPadding(0, dp(6), 0, dp(18))
        })

        val setup = card()
        page.addView(setup, marginBottom(14))
        setup.addView(label("1. Размерность задачи", 17, ink, true))
        setup.addView(label("Количество городов (от 2 до 12)", 13, muted).apply { setPadding(0, dp(10), 0, dp(6)) })
        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        sizeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, (2..12).map { "$it городов" })
            setSelection(3)
        }
        topRow.addView(sizeSpinner, LinearLayout.LayoutParams(0, dp(48), 1f))
        val apply = actionButton("Применить", false)
        topRow.addView(apply, LinearLayout.LayoutParams(dp(124), dp(46)).apply { leftMargin = dp(10) })
        setup.addView(topRow)
        apply.setOnClickListener { rebuildMatrix(sizeSpinner.selectedItemPosition + 2) }

        val matrixCard = card()
        page.addView(matrixCard, marginBottom(14))
        matrixCard.addView(label("2. Матрица расстояний", 17, ink, true))
        matrixCard.addView(label("Строка — город отправления, столбец — город прибытия. Диагональ не используется. Допускаются целые и дробные значения.", 13, muted).apply {
            setPadding(0, dp(6), 0, dp(12))
        })
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sample = actionButton("Заполнить пример", false)
        val clear = actionButton("Очистить", true)
        buttons.addView(sample, LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = dp(6) })
        buttons.addView(clear, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = dp(6) })
        matrixCard.addView(buttons)
        sample.setOnClickListener { loadSample() }
        clear.setOnClickListener { clearMatrix() }
        val horizontal = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = true
            setPadding(0, dp(12), 0, dp(2))
        }
        matrixHost = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        horizontal.addView(matrixHost)
        matrixCard.addView(horizontal)

        val resultCard = card()
        page.addView(resultCard)
        resultCard.addView(label("3. Результат", 17, ink, true))
        solveButton = actionButton("Найти кратчайший маршрут", true).apply {
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(blue))
            setTextColor(Color.WHITE)
            textSize = 15f
        }
        resultCard.addView(solveButton, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(12) })
        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, 0) }
        resultCard.addView(resultBox)
        solveButton.setOnClickListener { solve() }

        page.addView(label("Метод", 14, ink, true).apply { setPadding(dp(2), dp(18), 0, dp(4)) })
        page.addView(label("Алгоритм строит дерево вариантов, оценивает нижнюю границу оставшейся части маршрута и отсекает ветви, которые не могут улучшить найденное решение. Начальный город фиксирован: город 1.", 12, muted))
        setContentView(scroll)
    }

    private fun rebuildMatrix(n: Int) {
        fields.clear()
        matrixHost.removeAllViews()
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(cellLabel("Из / в", 66, true))
        for (j in 0 until n) header.addView(cellLabel("${j + 1}", 68, true))
        matrixHost.addView(header)
        for (i in 0 until n) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(cellLabel("${i + 1}", 66, true))
            val rowFields = mutableListOf<EditText>()
            for (j in 0 until n) {
                val edit = EditText(this).apply {
                    textSize = 14f
                    gravity = Gravity.CENTER
                    setSingleLine(true)
                    setPadding(dp(3), 0, dp(3), 0)
                    inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                    background = rounded(if (i == j) Color.rgb(235, 239, 246) else Color.WHITE, Color.rgb(218, 225, 236), 9)
                    if (i == j) {
                        setText("—")
                        isEnabled = false
                    } else setText("0")
                }
                row.addView(edit, LinearLayout.LayoutParams(dp(62), dp(46)).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
                rowFields.add(edit)
            }
            fields.add(rowFields)
            matrixHost.addView(row)
        }
        resultBox.removeAllViews()
        resultBox.addView(label("Введите расстояния и нажмите кнопку поиска.", 13, muted))
    }

    private fun loadSample() {
        val sample = arrayOf(
            doubleArrayOf(0.0, 12.0, 10.0, 19.0, 8.0),
            doubleArrayOf(12.0, 0.0, 3.0, 7.0, 6.0),
            doubleArrayOf(10.0, 3.0, 0.0, 6.0, 20.0),
            doubleArrayOf(19.0, 7.0, 6.0, 0.0, 4.0),
            doubleArrayOf(8.0, 6.0, 20.0, 4.0, 0.0)
        )
        if (fields.size != sample.size) {
            sizeSpinner.setSelection(3)
            rebuildMatrix(5)
        }
        for (i in sample.indices) for (j in sample.indices) if (i != j) fields[i][j].setText(sample[i][j].toInt().toString())
        resultBox.removeAllViews()
        resultBox.addView(label("Тестовая матрица на 5 городов загружена.", 13, muted))
    }

    private fun clearMatrix() {
        for (i in fields.indices) for (j in fields.indices) if (i != j) fields[i][j].setText("")
        resultBox.removeAllViews()
        resultBox.addView(label("Матрица очищена.", 13, muted))
    }

    private fun solve() {
        val n = fields.size
        val costs = Array(n) { DoubleArray(n) }
        for (i in 0 until n) for (j in 0 until n) {
            if (i == j) continue
            val raw = fields[i][j].text.toString().trim().replace(',', '.')
            val value = raw.toDoubleOrNull()
            if (value == null || !value.isFinite() || value < 0.0) {
                fields[i][j].requestFocus()
                fields[i][j].error = "Введите число ≥ 0"
                Toast.makeText(this, "Проверьте ячейку: из города ${i + 1} в город ${j + 1}", Toast.LENGTH_LONG).show()
                return
            }
            costs[i][j] = value
        }
        solveButton.isEnabled = false
        solveButton.text = "Выполняется поиск…"
        resultBox.removeAllViews()
        resultBox.addView(label("Вычисление точного решения…", 13, muted))
        Thread {
            val answer = BranchBoundSolver(costs).run()
            runOnUiThread {
                solveButton.isEnabled = true
                solveButton.text = "Найти кратчайший маршрут"
                showAnswer(answer)
            }
        }.start()
    }

    private fun showAnswer(answer: SolveResult) {
        resultBox.removeAllViews()
        if (answer.route.isEmpty()) {
            resultBox.addView(label("Маршрут не найден.", 15, Color.rgb(185, 55, 55), true))
            return
        }
        resultBox.addView(label("Кратчайший маршрут", 13, muted, true))
        resultBox.addView(label(answer.route.joinToString("  →  ") { (it + 1).toString() } + "  →  1", 19, blue, true).apply {
            setPadding(0, dp(5), 0, dp(10))
        })
        val distance = if (answer.distance % 1.0 == 0.0) answer.distance.toLong().toString() else String.format(Locale.getDefault(), "%.3f", answer.distance)
        resultBox.addView(label("Общая длина: $distance", 18, ink, true))
        resultBox.addView(label("Проверено узлов дерева: ${answer.visitedNodes}", 12, muted).apply { setPadding(0, dp(6), 0, 0) })
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(Color.WHITE, Color.rgb(232, 236, 244), 16)
        elevation = dp(1).toFloat()
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun cellLabel(text: String, width: Int, bold: Boolean) = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(if (bold) ink else muted)
        gravity = Gravity.CENTER
        if (bold) setTypeface(typeface, Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(dp(width), dp(46))
    }

    private fun actionButton(text: String, primary: Boolean): Button = Button(this).apply {
        this.text = text
        textSize = 13f
        isAllCaps = false
        setPadding(dp(8), 0, dp(8), 0)
        setTextColor(if (primary) Color.WHITE else ink)
        background = rounded(if (primary) blue else Color.rgb(239, 243, 250), Color.TRANSPARENT, 11)
        stateListAnimator = null
    }

    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
    }

    private fun marginBottom(value: Int) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(value) }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}

private data class SolveResult(val route: List<Int>, val distance: Double, val visitedNodes: Long)

/** Exact depth-first branch-and-bound for a complete directed TSP with non-negative costs. */
private class BranchBoundSolver(private val cost: Array<DoubleArray>) {
    private val n = cost.size
    private var best = Double.POSITIVE_INFINITY
    private var bestRoute = emptyList<Int>()
    private var visited = 0L
    private val path = IntArray(n)
    private val used = BooleanArray(n)

    fun run(): SolveResult {
        path[0] = 0
        used[0] = true
        search(0, 1, 0.0)
        return SolveResult(bestRoute, best, visited)
    }

    private fun search(current: Int, depth: Int, currentCost: Double) {
        visited++
        if (depth == n) {
            val total = currentCost + cost[current][0]
            if (total < best) {
                best = total
                bestRoute = path.take(n).toList()
            }
            return
        }
        val bound = lowerBound(current, currentCost)
        if (bound >= best) return

        val candidates = (1 until n).filter { !used[it] }.sortedBy { cost[current][it] }
        for (next in candidates) {
            val nextCost = currentCost + cost[current][next]
            if (nextCost >= best) continue
            used[next] = true
            path[depth] = next
            search(next, depth + 1, nextCost)
            used[next] = false
        }
    }

    // Outgoing- and incoming-minimum relaxations are both admissible lower bounds.
    private fun lowerBound(current: Int, currentCost: Double): Double {
        val remaining = ArrayList<Int>()
        remaining.add(current)
        for (city in 1 until n) if (!used[city]) remaining.add(city)
        if (remaining.size == 1) return currentCost + cost[current][0]
        var outgoing = 0.0
        var incoming = 0.0
        // Every remaining city needs one outgoing edge; returning to city 1 is allowed
        // in this relaxation, so the estimate can only be lower than the true completion.
        for (from in remaining) {
            var minEdge = cost[from][0]
            for (to in remaining) if (to != from) minEdge = kotlin.math.min(minEdge, cost[from][to])
            outgoing += minEdge
        }
        // Each not-yet-visited city needs an incoming edge from the remaining path.
        for (to in remaining) if (to != current) {
            var minEdge = Double.POSITIVE_INFINITY
            for (from in remaining) if (from != to) minEdge = kotlin.math.min(minEdge, cost[from][to])
            incoming += minEdge
        }
        return currentCost + max(outgoing, incoming)
    }
}
