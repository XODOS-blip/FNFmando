package com.raulersito.fnfmando

import android.content.SharedPreferences
import kotlin.math.abs

/**
 * Acelerar, frenar y girar para juegos de carreras / camiones.
 * Cada juego Android lee los controles de forma distinta, por eso hay varios modos.
 * El modo 0 manda todo a la vez (gatillos + stick + flechas) para que funcione en casi todos.
 */
class Drive(private val prefs: SharedPreferences, private val out: () -> Output?) {

    companion object {
        val MODES = listOf(
            "Todo a la vez (recomendado)",
            "Mando estandar: gatillos RT / LT",
            "Stick izquierdo: arriba acelera, abajo frena",
            "Solo flechas de teclado",
            "Botones: A acelera, B frena",
            "Gatillos + stick derecho Y (Monoposto, F1)"
        )
        private const val PREF = "drive_mode"
        private const val ON = 0.5f
        private const val OFF = 0.3f
    }

    var mode: Int = prefs.getInt(PREF, 0).coerceIn(0, MODES.size - 1)
        private set

    /** Cruceta digital al girar. Se apaga en diseños donde LEFT/RIGHT significan otra cosa. */
    var useHat: Boolean = true

    /** Fuerza acelerar/frenar tambien en el stick derecho Y (diseno Monoposto). */
    var useRight: Boolean = false

    private var gasOn = false
    private var brakeOn = false
    private var leftOn = false
    private var rightOn = false
    private var wheelValue = 0f
    private var dirLeft = false
    private var dirRight = false

    private val sentAxis = HashMap<String, Float>()
    private val sentBtn = HashMap<String, Boolean>()
    private val sentKey = HashMap<String, Boolean>()

    fun setMode(m: Int) {
        reset()
        mode = m.coerceIn(0, MODES.size - 1)
        prefs.edit().putInt(PREF, mode).apply()
    }

    fun gas(down: Boolean) { gasOn = down; apply() }
    fun brake(down: Boolean) { brakeOn = down; apply() }
    fun left(down: Boolean) { leftOn = down; apply() }
    fun right(down: Boolean) { rightOn = down; apply() }
    fun wheel(v: Float) { wheelValue = v; apply() }

    /** Suelta todo (al cambiar de diseno o de modo). */
    fun reset() {
        gasOn = false
        brakeOn = false
        leftOn = false
        rightOn = false
        wheelValue = 0f
        apply()
        sentAxis.clear()
        sentBtn.clear()
        sentKey.clear()
    }

    private fun apply() {
        val trig = mode == 0 || mode == 1 || mode == 5
        val rs = mode == 5 || useRight
        val stick = mode == 0 || mode == 2
        val keys = mode == 0 || mode == 3
        val hat = (mode == 0 || mode == 2) && useHat
        val ab = mode == 4

        val steer = when {
            leftOn && rightOn -> 0f
            leftOn -> -1f
            rightOn -> 1f
            else -> wheelValue
        }
        val mag = abs(steer)
        if (steer < 0f) {
            dirLeft = mag > (if (dirLeft) OFF else ON)
            dirRight = false
        } else if (steer > 0f) {
            dirRight = mag > (if (dirRight) OFF else ON)
            dirLeft = false
        } else {
            dirLeft = false
            dirRight = false
        }

        // Girar
        setAxis("LX", if (mode == 3) 0f else steer)
        setBtn("LEFT", hat && dirLeft)
        setBtn("RIGHT", hat && dirRight)
        setKey("left", keys && dirLeft)
        setKey("right", keys && dirRight)

        // Acelerar y frenar
        setAxis("RT", if (trig && gasOn) 1f else 0f)
        setAxis("LT", if (trig && brakeOn) 1f else 0f)
        val ly = when {
            !stick -> 0f
            gasOn && !brakeOn -> -1f
            brakeOn && !gasOn -> 1f
            else -> 0f
        }
        setAxis("LY", ly)
        val ry = when {
            !rs -> 0f
            gasOn && !brakeOn -> -1f
            brakeOn && !gasOn -> 1f
            else -> 0f
        }
        setAxis("RY", ry)
        setKey("up", keys && gasOn)
        setKey("down", keys && brakeOn)
        setBtn("A", ab && gasOn)
        setBtn("B", ab && brakeOn)
    }

    private fun setAxis(name: String, v: Float) {
        if ((sentAxis[name] ?: 0f) == v) return
        sentAxis[name] = v
        out()?.axis(name, v)
    }

    private fun setBtn(name: String, down: Boolean) {
        if ((sentBtn[name] ?: false) == down) return
        sentBtn[name] = down
        out()?.btn(name, down)
    }

    private fun setKey(name: String, down: Boolean) {
        if ((sentKey[name] ?: false) == down) return
        sentKey[name] = down
        out()?.key(name, down)
    }
}
