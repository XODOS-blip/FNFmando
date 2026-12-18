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

    private fun hold(label: String, color: Int, sp: Float, round: Boolean = false, f: (Output, Boolean) -> Unit): View =
        padButton(ctx, label, color, sp, { out()?.let { f(it, true) } }, { out()?.let { f(it, false) } }, round)

    private fun key(label: String, color: Int, sp: Float, name: String) =
        hold(label, color, sp) { o, d -> o.key(name, d) }

    private fun btn(label: String, color: Int, sp: Float, name: String, round: Boolean = false) =
        hold(label, color, sp, round) { o, d -> o.btn(name, d) }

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

    private fun dpad(): View {
        val p = PosLayout(ctx)
        p.circle(btn("\u25B2", GRAY, 18f, "UP", true), 0.5f, 0.17f, 0.32f)
        p.circle(btn("\u25C4", GRAY, 18f, "LEFT", true), 0.17f, 0.5f, 0.32f)
        p.circle(btn("\u25BA", GRAY, 18f, "RIGHT", true), 0.83f, 0.5f, 0.32f)
        p.circle(btn("\u25BC", GRAY, 18f, "DOWN", true), 0.5f, 0.83f, 0.32f)
        return p
    }

    /** Monster Hunter 4: como el control del emulador de 3DS (A y X grandes a la derecha). */
    private fun mh4u(): View {
        val p = PosLayout(ctx)
        p.rect(btn("START", GRAY, 11f, "START"), 0.06f, 0.14f, 0.09f, 0.14f)
        p.rect(btn("SELECT", GRAY, 10f, "SELECT"), 0.06f, 0.32f, 0.09f, 0.14f)
        p.circle(stick(CYAN, "LX", "LY"), 0.15f, 0.68f, 0.52f)
        p.circle(dpad(), 0.39f, 0.68f, 0.50f)
        p.circle(stick(PINK, "RX", "RY"), 0.61f, 0.68f, 0.44f)
        p.circle(btn("L", GRAY, 14f, "L", true), 0.74f, 0.10f, 0.16f)
        p.circle(btn("ZL", GRAY, 13f, "ZL", true), 0.82f, 0.10f, 0.16f)
        p.circle(btn("ZR", GRAY, 13f, "ZR", true), 0.90f, 0.10f, 0.16f)
        p.circle(btn("Y", GREEN, 20f, "Y", true), 0.80f, 0.30f, 0.17f)
        p.circle(btn("A", RED, 26f, "A", true), 0.92f, 0.32f, 0.26f)
        p.circle(btn("X", BLUE, 26f, "X", true), 0.835f, 0.54f, 0.26f)
        p.circle(btn("B", YELLOW, 20f, "B", true), 0.955f, 0.66f, 0.17f)
        p.circle(btn("R", GRAY, 16f, "R", true), 0.76f, 0.70f, 0.17f)
        return p
    }

    /** Free Fire: como el control de BlueStacks (mover a la izquierda, FUEGO grande a la derecha). */
    private fun freeFire(): View {
        val p = PosLayout(ctx)
        p.circle(btn("Correr", GRAY, 10f, "L3", true), 0.19f, 0.22f, 0.17f)
        p.circle(stick(CYAN, "LX", "LY"), 0.19f, 0.66f, 0.50f)
        p.circle(btn("Curar", GREEN, 10f, "SELECT", true), 0.05f, 0.86f, 0.17f)
        p.circle(btn("Granada", YELLOW, 9f, "Y", true), 0.33f, 0.90f, 0.17f)
        p.circle(stick(PINK, "RX", "RY"), 0.52f, 0.66f, 0.48f)
        p.circle(btn("FUEGO", RED, 16f, "ZR", true), 0.80f, 0.62f, 0.32f)
        p.circle(btn("Mirilla", GRAY, 10f, "L", true), 0.70f, 0.82f, 0.17f)
        p.circle(btn("Saltar", BLUE, 11f, "A", true), 0.94f, 0.60f, 0.20f)
        p.circle(btn("Agachar", YELLOW, 9f, "B", true), 0.93f, 0.84f, 0.18f)
        p.circle(btn("Recargar", GREEN, 9f, "X", true), 0.93f, 0.38f, 0.17f)
        p.circle(btn("Arma", GRAY, 10f, "R", true), 0.83f, 0.90f, 0.17f)
        return p
    }
}
