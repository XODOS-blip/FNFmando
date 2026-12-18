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
            "Monster Hunter Portable 3rd (PSP)",
            "Monster Hunter Freedom Unite (PSP)",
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

    private val prefs = ctx.getSharedPreferences("mando_pos", Context.MODE_PRIVATE)
    private var cur = 0

    private fun top() = PosLayout(ctx, prefs, "L$cur")

    fun build(i: Int): PosLayout {
        cur = i
        return when (i) {
            0 -> fnf()
            1 -> volante()
            2 -> flechas()
            3 -> mh4u()
            4 -> mhp3rd()
            5 -> freedomUnite()
            else -> freeFire()
        }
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

    private fun fnf(): PosLayout {
        val p = top()
        p.rect(key("\u25C4", PINK, 44f, "left"), 0.125f, 0.36f, 0.23f, 0.58f)
        p.rect(key("\u25BC", CYAN, 44f, "down"), 0.375f, 0.36f, 0.23f, 0.58f)
        p.rect(key("\u25B2", GREEN, 44f, "up"), 0.625f, 0.36f, 0.23f, 0.58f)
        p.rect(key("\u25BA", RED, 44f, "right"), 0.875f, 0.36f, 0.23f, 0.58f)
        p.rect(key("C", GRAY, 26f, "space"), 0.17f, 0.85f, 0.30f, 0.26f)
        p.rect(key("B", YELLOW, 26f, "esc"), 0.50f, 0.85f, 0.30f, 0.26f)
        p.rect(key("A", RED, 26f, "enter"), 0.83f, 0.85f, 0.30f, 0.26f)
        return p
    }

    private fun racingCommon(p: PosLayout) {
        p.circle(btn("NITRO", YELLOW, 11f, "A", true), 0.52f, 0.30f, 0.30f)
        p.circle(btn("ITEM", BLUE, 11f, "X", true), 0.52f, 0.70f, 0.30f)
        p.rect(axisBtn("FRENO", RED, 18f, "LT", 1f), 0.70f, 0.52f, 0.17f, 0.78f)
        p.rect(axisBtn("ACELERAR", GREEN, 18f, "RT", 1f), 0.88f, 0.52f, 0.17f, 0.85f)
    }

    private fun volante(): PosLayout {
        val p = top()
        p.circle(WheelView(ctx) { out()?.axis("LX", it) }, 0.22f, 0.52f, 0.86f)
        racingCommon(p)
        return p
    }

    private fun flechas(): PosLayout {
        val p = top()
        p.rect(axisBtn("\u25C4", PINK, 44f, "LX", -1f), 0.12f, 0.52f, 0.17f, 0.70f)
        p.rect(axisBtn("\u25BA", RED, 44f, "LX", 1f), 0.31f, 0.52f, 0.17f, 0.70f)
        racingCommon(p)
        return p
    }

    private fun dpad(): View {
        val p = PosLayout(ctx)
        p.circle(btn("\u25B2", GRAY, 18f, "UP", true), 0.5f, 0.17f, 0.32f)
        p.circle(btn("\u25C4", GRAY, 18f, "LEFT", true), 0.17f, 0.5f, 0.32f)
        p.circle(btn("\u25BA", GRAY, 18f, "RIGHT", true), 0.83f, 0.5f, 0.32f)
        p.circle(btn("\u25BC", GRAY, 18f, "DOWN", true), 0.5f, 0.83f, 0.32f)
        return p
    }

    /** Monster Hunter 4: como el control del emulador de 3DS (A y X grandes a la derecha). */
    private fun mh4u(): PosLayout {
        val p = top()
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


    /** Perfil PSP: Portable 3rd. Los nombres corresponden a entradas estándar de gamepad. */
    private fun mhp3rd(): PosLayout {
        val p = top()
        p.circle(stick(CYAN, "LX", "LY"), 0.16f, 0.68f, 0.50f)
        p.circle(dpad(), 0.40f, 0.68f, 0.46f)
        p.circle(btn("△", GREEN, 22f, "Y", true), 0.82f, 0.29f, 0.19f)
        p.circle(btn("○", RED, 25f, "B", true), 0.93f, 0.48f, 0.21f)
        p.circle(btn("×", BLUE, 22f, "A", true), 0.82f, 0.67f, 0.19f)
        p.circle(btn("□", YELLOW, 22f, "X", true), 0.71f, 0.48f, 0.19f)
        p.circle(btn("L", GRAY, 15f, "L", true), 0.13f, 0.12f, 0.17f)
        p.circle(btn("R", GRAY, 15f, "R", true), 0.88f, 0.12f, 0.17f)
        p.rect(btn("SELECT", GRAY, 10f, "SELECT"), 0.39f, 0.12f, 0.15f, 0.12f)
        p.rect(btn("START", GRAY, 10f, "START"), 0.60f, 0.12f, 0.15f, 0.12f)
        return p
    }

    /** Perfil PSP: Freedom Unite. Distribución similar, con accesos para cámara en cruceta. */
    private fun freedomUnite(): PosLayout {
        val p = top()
        p.circle(stick(CYAN, "LX", "LY"), 0.16f, 0.68f, 0.50f)
        p.circle(dpad(), 0.40f, 0.68f, 0.46f)
        p.circle(btn("△", GREEN, 22f, "Y", true), 0.82f, 0.29f, 0.19f)
        p.circle(btn("○", RED, 25f, "B", true), 0.93f, 0.48f, 0.21f)
        p.circle(btn("×", BLUE, 22f, "A", true), 0.82f, 0.67f, 0.19f)
        p.circle(btn("□", YELLOW, 22f, "X", true), 0.71f, 0.48f, 0.19f)
        p.circle(btn("L", GRAY, 15f, "L", true), 0.13f, 0.12f, 0.17f)
        p.circle(btn("R", GRAY, 15f, "R", true), 0.88f, 0.12f, 0.17f)
        p.rect(btn("SELECT", GRAY, 10f, "SELECT"), 0.39f, 0.12f, 0.15f, 0.12f)
        p.rect(btn("START", GRAY, 10f, "START"), 0.60f, 0.12f, 0.15f, 0.12f)
        return p
    }

    /** Free Fire: como el control de BlueStacks (mover a la izquierda, FUEGO grande a la derecha). */
    private fun freeFire(): PosLayout {
        val p = top()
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
