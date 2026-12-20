package com.raulersito.fnfmando

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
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
            "Free Fire (tiros)",
            "Gang Beasts",
            "Los Angeles Crimes: combate",
            "Los Angeles Crimes: manejo (flechas)",
            "Los Angeles Crimes: manejo (volante)",
            "Camion / rastra: volante",
            "Camion / rastra: flechas",
            "Monoposto (F1)"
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

    /** Acelerar / frenar / girar con el modo elegido en Conexion > Modo de manejo. */
    val drive = Drive(ctx.getSharedPreferences("mando", Context.MODE_PRIVATE), out)
    private var cur = 0
    private var lastDriving = prefs.getInt("drive", 7)

    /** La activity lo usa para cambiar de diseno (bajar/subir de un vehiculo). */
    var switchTo: (Int) -> Unit = {}

    private fun top() = PosLayout(ctx, prefs, "L$cur")

    fun build(i: Int): PosLayout {
        cur = i
        drive.reset()
        drive.useHat = i != 7 && i != 8 && i != 11
        drive.useRight = i == 11
        return when (i) {
            0 -> fnf()
            1 -> volante()
            2 -> flechas()
            3 -> mh4u()
            4 -> freeFire()
            5 -> gangBeasts()
            6 -> combate()
            7 -> manejo(7)
            9 -> camion(true)
            10 -> camion(false)
            11 -> monoposto()
            else -> manejo(8)
        }
    }

    // ------------------------------------------------------------ ayudas

    private fun hold(label: String, color: Int, sp: Float, round: Boolean = false, f: (Output, Boolean) -> Unit): View =
        padButton(ctx, label, color, sp, { out()?.let { f(it, true) } }, { out()?.let { f(it, false) } }, round)

    private fun key(label: String, color: Int, sp: Float, name: String) =
        hold(label, color, sp) { o, d -> o.key(name, d) }

    private fun btn(label: String, color: Int, sp: Float, name: String, round: Boolean = false) =
        hold(label, color, sp, round) { o, d -> o.btn(name, d) }

    private fun axisBtn(label: String, color: Int, sp: Float, axis: String, value: Float, round: Boolean = false) =
        hold(label, color, sp, round) { o, d -> o.axis(axis, if (d) value else 0f) }

    private fun gasBtn(label: String, color: Int, sp: Float, round: Boolean = false) =
        hold(label, color, sp, round) { _, d -> drive.gas(d) }

    private fun brakeBtn(label: String, color: Int, sp: Float, round: Boolean = false) =
        hold(label, color, sp, round) { _, d -> drive.brake(d) }

    private fun steerBtn(label: String, color: Int, sp: Float, dir: Int, round: Boolean = false) =
        hold(label, color, sp, round) { _, d -> if (dir < 0) drive.left(d) else drive.right(d) }

    private fun wheelView(): View = WheelView(ctx) { drive.wheel(it) }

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
        p.circle(hold("NITRO", YELLOW, 11f, true) { o, d -> o.btn(if (drive.mode == 4) "Y" else "A", d) }, 0.52f, 0.30f, 0.30f)
        p.circle(btn("ITEM", BLUE, 11f, "X", true), 0.52f, 0.70f, 0.30f)
        p.rect(brakeBtn("FRENO", RED, 18f), 0.70f, 0.52f, 0.17f, 0.78f)
        p.rect(gasBtn("ACELERAR", GREEN, 18f), 0.88f, 0.52f, 0.17f, 0.85f)
    }

    private fun volante(): PosLayout {
        val p = top()
        p.circle(wheelView(), 0.22f, 0.52f, 0.86f)
        racingCommon(p)
        return p
    }

    private fun flechas(): PosLayout {
        val p = top()
        p.rect(steerBtn("\u25C4", PINK, 44f, -1), 0.12f, 0.52f, 0.17f, 0.70f)
        p.rect(steerBtn("\u25BA", RED, 44f, 1), 0.31f, 0.52f, 0.17f, 0.70f)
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

    /** Gang Beasts: como la captura (LB/RB arriba, stick izquierdo, A B X Y a la derecha). */
    private fun gangBeasts(): PosLayout {
        val p = top()
        p.rect(btn("LB", YELLOW, 22f, "L"), 0.13f, 0.09f, 0.17f, 0.15f)
        p.rect(btn("RB", YELLOW, 22f, "R"), 0.87f, 0.09f, 0.17f, 0.15f)
        p.circle(btn("\u25A3", YELLOW, 16f, "SELECT", true), 0.43f, 0.08f, 0.11f)
        p.circle(btn("\u2261", YELLOW, 18f, "START", true), 0.50f, 0.08f, 0.11f)
        p.circle(btn("+", YELLOW, 18f, "R3", true), 0.57f, 0.08f, 0.11f)
        p.circle(stick(YELLOW, "LX", "LY"), 0.18f, 0.70f, 0.50f)
        p.circle(btn("Y", YELLOW, 22f, "Y", true), 0.80f, 0.47f, 0.17f)
        p.circle(btn("X", YELLOW, 22f, "X", true), 0.665f, 0.68f, 0.17f)
        p.circle(btn("B", YELLOW, 22f, "B", true), 0.94f, 0.68f, 0.17f)
        p.circle(btn("A", YELLOW, 22f, "A", true), 0.80f, 0.90f, 0.17f)
        p.circle(btn("", YELLOW, 12f, "ZR", true), 0.80f, 0.68f, 0.14f)
        return p
    }

    // ------------------------------------------------ juego online (combate / manejo)

    /** Subir o bajar del vehiculo: manda Y al juego y cambia de diseno solo. */
    private fun swap(label: String, color: Int, to: () -> Int): View =
        padButton(ctx, label, color, 10f, {
            out()?.btn("Y", true)
            Handler(Looper.getMainLooper()).postDelayed({
                out()?.btn("Y", false)
                switchTo(to())
            }, 90)
        }, {}, true)

    private fun filaSuperior(p: PosLayout) {
        p.circle(btn("Salir", GRAY, 9f, "LEFT", true), 0.05f, 0.07f, 0.12f)
        p.circle(btn("Chat", GRAY, 10f, "START", true), 0.50f, 0.07f, 0.13f)
        p.circle(btn("Mic", GRAY, 10f, "SELECT", true), 0.58f, 0.07f, 0.13f)
        p.circle(btn("Camara", GRAY, 8f, "DOWN", true), 0.75f, 0.07f, 0.13f)
        p.circle(btn("Movil", GRAY, 9f, "RIGHT", true), 0.96f, 0.95f, 0.11f)
    }

    /** A pie: solo dispara si tocas MIRA (como en el juego). */
    private fun combate(): PosLayout {
        val p = top()
        filaSuperior(p)
        p.circle(btn("Like", GRAY, 10f, "UP", true), 0.665f, 0.07f, 0.13f)
        p.circle(btn("Arma", YELLOW, 10f, "R", true), 0.91f, 0.10f, 0.15f)
        p.circle(btn("Cambiar", GREEN, 9f, "L", true), 0.07f, 0.46f, 0.16f)
        p.circle(stick(CYAN, "LX", "LY"), 0.14f, 0.76f, 0.44f)
        p.circle(stick(PINK, "RX", "RY"), 0.46f, 0.72f, 0.40f)
        p.circle(swap("Subir", BLUE) { lastDriving }, 0.68f, 0.66f, 0.16f)
        p.circle(btn("Recargar", GREEN, 9f, "X", true), 0.81f, 0.64f, 0.18f)
        p.circle(btn("MIRA", RED, 12f, "ZR", true), 0.92f, 0.64f, 0.20f)
        p.circle(btn("Correr", YELLOW, 10f, "L3", true), 0.86f, 0.87f, 0.18f)
        return p
    }

    /** Coche o moto: flechas (7) o volante (8). */
    private fun manejo(i: Int): PosLayout {
        lastDriving = i
        prefs.edit().putInt("drive", i).apply()
        val p = top()
        filaSuperior(p)
        p.circle(btn("Puno", GRAY, 9f, "R", true), 0.91f, 0.10f, 0.15f)
        if (i == 8) {
            p.circle(wheelView(), 0.17f, 0.66f, 0.66f)
        } else {
            p.circle(steerBtn("\u25C4", GRAY, 30f, -1, true), 0.125f, 0.84f, 0.21f)
            p.circle(steerBtn("\u25BA", GRAY, 30f, 1, true), 0.26f, 0.85f, 0.21f)
        }
        p.circle(btn("Claxon", YELLOW, 9f, "B", true), 0.83f, 0.48f, 0.17f)
        p.circle(swap("Bajar", BLUE) { 6 }, 0.93f, 0.48f, 0.17f)
        p.circle(btn("Luces", GREEN, 9f, "X", true), 0.825f, 0.64f, 0.17f)
        p.circle(btn("F.mano", RED, 9f, "A", true), 0.93f, 0.64f, 0.17f)
        p.circle(brakeBtn("Freno", RED, 10f, true), 0.74f, 0.84f, 0.19f)
        p.circle(gasBtn("Acel.", GREEN, 11f, true), 0.875f, 0.83f, 0.22f)
        return p
    }

    /** Monoposto: botones segun su pantalla de controles (E.R.=Y, D.R.=B, vista trasera=X, camara=arriba, setup=abajo). */
    private fun monoposto(): PosLayout {
        val p = top()
        p.circle(wheelView(), 0.22f, 0.52f, 0.86f)
        p.circle(btn("DRS", YELLOW, 12f, "B", true), 0.46f, 0.27f, 0.26f)
        p.circle(btn("ERS", GREEN, 12f, "Y", true), 0.46f, 0.56f, 0.26f)
        p.circle(btn("Atras", GRAY, 10f, "X", true), 0.46f, 0.85f, 0.22f)
        p.circle(btn("Camara", GRAY, 9f, "UP", true), 0.54f, 0.09f, 0.15f)
        p.circle(btn("Setup", GRAY, 9f, "DOWN", true), 0.64f, 0.09f, 0.15f)
        p.circle(btn("Menu", GRAY, 9f, "START", true), 0.74f, 0.09f, 0.15f)
        p.rect(brakeBtn("FRENO", RED, 18f), 0.70f, 0.60f, 0.17f, 0.60f)
        p.rect(gasBtn("ACELERAR", GREEN, 18f), 0.89f, 0.55f, 0.17f, 0.85f)
        return p
    }

    /** Camion de rastra: volante o flechas, acelerar, freno, claxon, luces, freno de mano, reversa. */
    private fun camion(wheel: Boolean): PosLayout {
        val p = top()
        p.circle(btn("Pausa", GRAY, 9f, "START", true), 0.45f, 0.08f, 0.12f)
        p.circle(btn("Camara", GRAY, 8f, "R3", true), 0.58f, 0.08f, 0.12f)
        if (wheel) {
            p.circle(wheelView(), 0.20f, 0.56f, 0.82f)
        } else {
            p.circle(steerBtn("\u25C4", PINK, 36f, -1, true), 0.12f, 0.68f, 0.30f)
            p.circle(steerBtn("\u25BA", RED, 36f, 1, true), 0.34f, 0.68f, 0.30f)
        }
        p.circle(btn("Claxon", YELLOW, 10f, "X", true), 0.50f, 0.28f, 0.20f)
        p.circle(btn("Luces", GREEN, 10f, "Y", true), 0.50f, 0.49f, 0.20f)
        p.circle(btn("Reversa", GRAY, 9f, "R", true), 0.50f, 0.70f, 0.20f)
        p.circle(btn("F.mano", BLUE, 9f, "L", true), 0.50f, 0.91f, 0.18f)
        p.rect(brakeBtn("FRENO", RED, 18f), 0.70f, 0.62f, 0.17f, 0.70f)
        p.rect(gasBtn("ACELERAR", GREEN, 18f), 0.89f, 0.55f, 0.17f, 0.85f)
        return p
    }
}
