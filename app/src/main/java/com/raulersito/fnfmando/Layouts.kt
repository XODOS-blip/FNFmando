package com.raulersito.fnfmando

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.LinearLayout

/** Los 5 disenos de mando. Cada uno devuelve una vista lista para mostrar. */
class Layouts(private val ctx: Context, private val out: () -> Output?) {

    companion object {
        val NAMES = listOf(
            "FNF (flechas)",
            "Carreras: volante",
            "Carreras: flechitas",
            "Monster Hunter 4 (3DS)",
            "Free Fire (tiros)"
        )
        private val PINK = Color.parseColor("#C24B99")
        private val CYAN = Color.parseColor("#00FFFF")
        private val GREEN = Color.parseColor("#12FA05")
        private val RED = Color.parseColor("#F9393F")
        private val YELLOW = Color.parseColor("#F2B705")
        private val BLUE = Color.parseColor("#2979FF")
        private val GRAY = Color.parseColor("#9AA0A6")
    }

    fun build(i: Int): View = when (i) {
        0 -> fnf()
        1 -> volante()
        2 -> flechas()
        3 -> mh4u()
        else -> freeFire()
    }

    // ------------------------------------------------------------ ayudas

    private fun hold(label: String, color: Int, sp: Float, f: (Output, Boolean) -> Unit): View =
        padButton(ctx, label, color, sp, { out()?.let { f(it, true) } }, { out()?.let { f(it, false) } })

    private fun key(label: String, color: Int, sp: Float, name: String) =
        hold(label, color, sp) { o, d -> o.key(name, d) }

    private fun btn(label: String, color: Int, sp: Float, name: String) =
        hold(label, color, sp) { o, d -> o.btn(name, d) }

    private fun axisBtn(label: String, color: Int, sp: Float, axis: String, value: Float) =
        hold(label, color, sp) { o, d -> o.axis(axis, if (d) value else 0f) }

    private fun stick(color: Int, ax: String, ay: String): View =
        StickView(ctx, color) { x, y ->
            out()?.axis(ax, x)
            out()?.axis(ay, y)
        }

    private fun sp(): View = View(ctx)

    private fun box(horizontal: Boolean, vararg items: Pair<View, Float>): LinearLayout {
        val l = LinearLayout(ctx)
        l.orientation = if (horizontal) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        val m = ctx.dp(4)
        for ((v, w) in items) {
            val lp = if (horizontal) LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, w)
            else LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, w)
            lp.setMargins(m, m, m, m)
            l.addView(v, lp)
        }
        return l
    }

    /** Rombo de 4 botones: arriba, izquierda, derecha, abajo. */
    private fun diamond(n: View, w: View, e: View, s: View): LinearLayout =
        box(false,
            box(true, sp() to 1f, n to 1f, sp() to 1f) to 1f,
            box(true, w to 1f, sp() to 1f, e to 1f) to 1f,
            box(true, sp() to 1f, s to 1f, sp() to 1f) to 1f)

    // ----------------------------------------------------------- disenos

    private fun fnf(): View = box(false,
        box(true,
            key("\u25C4", PINK, 44f, "left") to 1f,
            key("\u25BC", CYAN, 44f, "down") to 1f,
            key("\u25B2", GREEN, 44f, "up") to 1f,
            key("\u25BA", RED, 44f, "right") to 1f) to 1f,
        box(true,
            key("C", GRAY, 26f, "space") to 1f,
            key("B", YELLOW, 26f, "esc") to 1f,
            key("A", RED, 26f, "enter") to 1f) to 0.35f)

    private fun pedales(): View = box(true,
        axisBtn("FRENO", RED, 20f, "LT", 1f) to 1f,
        axisBtn("ACELERAR", GREEN, 20f, "RT", 1f) to 1.1f)

    private fun extras(): View = box(false,
        btn("NITRO", YELLOW, 16f, "A") to 1f,
        btn("ITEM", BLUE, 16f, "X") to 1f)

    private fun volante(): View = box(true,
        WheelView(ctx) { out()?.axis("LX", it) } to 1.5f,
        extras() to 0.6f,
        pedales() to 1.3f)

    private fun flechas(): View = box(true,
        box(true,
            axisBtn("\u25C4", PINK, 44f, "LX", -1f) to 1f,
            axisBtn("\u25BA", RED, 44f, "LX", 1f) to 1f) to 1.5f,
        extras() to 0.6f,
        pedales() to 1.3f)

    private fun mh4u(): View = box(false,
        box(true,
            btn("ZL", GRAY, 16f, "ZL") to 1f,
            btn("L", GRAY, 16f, "L") to 1f,
            btn("SELECT", GRAY, 12f, "SELECT") to 1f,
            btn("START", GRAY, 12f, "START") to 1f,
            btn("R", GRAY, 16f, "R") to 1f,
            btn("ZR", GRAY, 16f, "ZR") to 1f) to 0.4f,
        box(true,
            stick(CYAN, "LX", "LY") to 1f,
            diamond(
                btn("\u25B2", GRAY, 22f, "UP"), btn("\u25C4", GRAY, 22f, "LEFT"),
                btn("\u25BA", GRAY, 22f, "RIGHT"), btn("\u25BC", GRAY, 22f, "DOWN")) to 0.9f,
            diamond(
                btn("X", BLUE, 24f, "X"), btn("Y", GREEN, 24f, "Y"),
                btn("A", RED, 24f, "A"), btn("B", YELLOW, 24f, "B")) to 0.9f,
            stick(PINK, "RX", "RY") to 1f) to 1.6f)

    private fun freeFire(): View = box(true,
        stick(CYAN, "LX", "LY") to 1.1f,
        box(false,
            box(true, btn("Recargar", BLUE, 13f, "X") to 1f, btn("Granada", GREEN, 13f, "Y") to 1f) to 1f,
            box(true, btn("Agachar", YELLOW, 13f, "B") to 1f, btn("Saltar", RED, 13f, "A") to 1f) to 1f,
            box(true, btn("Mirilla", GRAY, 13f, "L") to 1f, btn("Arma", GRAY, 13f, "R") to 1f) to 1f) to 0.9f,
        box(true,
            stick(PINK, "RX", "RY") to 1f,
            btn("FUEGO", RED, 20f, "ZR") to 0.9f) to 1.9f)
}
