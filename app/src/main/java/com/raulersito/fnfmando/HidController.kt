package com.raulersito.fnfmando

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.Context

/**
 * Hace que el telefono se comporte como un TECLADO Bluetooth (perfil HID).
 * El otro dispositivo (PC o telefono con FNF) lo ve como un teclado normal.
 */
@SuppressLint("MissingPermission")
class HidController(
    private val context: Context,
    private val adapter: BluetoothAdapter,
    private val padOnly: Boolean,
    private val onStatus: (String) -> Unit
) : Output {
    companion object {
        // Codigos de tecla USB HID
        const val KEY_RIGHT = 0x4F
        const val KEY_LEFT = 0x50
        const val KEY_DOWN = 0x51
        const val KEY_UP = 0x52
        const val KEY_ENTER = 0x28
        const val KEY_ESC = 0x29
        const val KEY_SPACE = 0x2C

        private const val REPORT_ID = 1
        private const val PAD_ID = 2

        private val KEYS = mapOf(
            "right" to KEY_RIGHT, "left" to KEY_LEFT, "down" to KEY_DOWN,
            "up" to KEY_UP, "enter" to KEY_ENTER, "esc" to KEY_ESC, "space" to KEY_SPACE,
            "a" to 0x04, "d" to 0x07, "s" to 0x16, "w" to 0x1A
        )

        // Posicion de cada boton en el reporte del gamepad (orden tipo Xbox en Android)
        private val PAD_BITS = mapOf(
            "A" to 0, "B" to 1, "X" to 3, "Y" to 4, "L" to 6, "R" to 7,
            "ZL" to 8, "ZR" to 9, "SELECT" to 10, "START" to 11, "L3" to 13, "R3" to 14
        )
        private val DPAD_BITS = mapOf("UP" to 1, "RIGHT" to 2, "DOWN" to 4, "LEFT" to 8)

        // Descriptor de teclado estandar con Report ID 1
        private val KEYBOARD: ByteArray = intArrayOf(
            0x05, 0x01,       // Usage Page (Generic Desktop)
            0x09, 0x06,       // Usage (Keyboard)
            0xA1, 0x01,       // Collection (Application)
            0x85, REPORT_ID,  //   Report ID
            0x05, 0x07,       //   Usage Page (Key Codes)
            0x19, 0xE0,       //   Usage Minimum (224)
            0x29, 0xE7,       //   Usage Maximum (231)
            0x15, 0x00,       //   Logical Minimum (0)
            0x25, 0x01,       //   Logical Maximum (1)
            0x75, 0x01,       //   Report Size (1)
            0x95, 0x08,       //   Report Count (8)
            0x81, 0x02,       //   Input (Data, Variable, Absolute) - modificadores
            0x95, 0x01,       //   Report Count (1)
            0x75, 0x08,       //   Report Size (8)
            0x81, 0x01,       //   Input (Constant) - reservado
            0x95, 0x05,       //   Report Count (5)
            0x75, 0x01,       //   Report Size (1)
            0x05, 0x08,       //   Usage Page (LEDs)
            0x19, 0x01,       //   Usage Minimum (1)
            0x29, 0x05,       //   Usage Maximum (5)
            0x91, 0x02,       //   Output (Data, Variable, Absolute) - LEDs
            0x95, 0x01,       //   Report Count (1)
            0x75, 0x03,       //   Report Size (3)
            0x91, 0x01,       //   Output (Constant) - relleno
            0x95, 0x06,       //   Report Count (6)
            0x75, 0x08,       //   Report Size (8)
            0x15, 0x00,       //   Logical Minimum (0)
            0x25, 0x65,       //   Logical Maximum (101)
            0x05, 0x07,       //   Usage Page (Key Codes)
            0x19, 0x00,       //   Usage Minimum (0)
            0x29, 0x65,       //   Usage Maximum (101)
            0x81, 0x00,       //   Input (Data, Array) - teclas
            0xC0              // End Collection
        ).map { it.toByte() }.toByteArray()

        // Gamepad con Report ID 2: 16 botones, cruceta (hat), 4 ejes y 2 gatillos
        private val PAD: ByteArray = intArrayOf(
            0x05, 0x01, 0x09, 0x05, 0xA1, 0x01, 0x85, PAD_ID,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x10, 0x15, 0x00, 0x25, 0x01,
            0x75, 0x01, 0x95, 0x10, 0x81, 0x02,
            0x05, 0x01, 0x09, 0x39, 0x15, 0x01, 0x25, 0x08, 0x35, 0x00,
            0x46, 0x3B, 0x01, 0x65, 0x14, 0x75, 0x04, 0x95, 0x01, 0x81, 0x42,
            0x35, 0x00, 0x45, 0x00, 0x65, 0x00,
            0x75, 0x04, 0x95, 0x01, 0x81, 0x03,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x32, 0x09, 0x35,
            0x15, 0x81, 0x25, 0x7F, 0x75, 0x08, 0x95, 0x04, 0x81, 0x02,
            0x05, 0x02, 0x09, 0xC5, 0x09, 0xC4, 0x15, 0x00, 0x26, 0xFF, 0x00,
            0x75, 0x08, 0x95, 0x02, 0x81, 0x02,
            0xC0
        ).map { it.toByte() }.toByteArray()

        private val DESCRIPTOR: ByteArray = KEYBOARD + PAD
    }

    private var hid: BluetoothHidDevice? = null
    private var host: BluetoothDevice? = null
    private val pressed = LinkedHashSet<Int>()

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            if (registered) {
                onStatus("Listo. Pulsa VISIBLE y empareja este telefono desde el Bluetooth del otro dispositivo.")
            } else {
                onStatus("Mando no registrado")
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    host = device
                    onStatus("Conectado a " + (device?.name ?: device?.address ?: "dispositivo"))
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    onStatus("Conectando...")
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    host = null
                    synchronized(pressed) { pressed.clear() }
                    resetPad()
                    onStatus("Desconectado. Pulsa CONECTAR o VISIBLE.")
                }
                else -> {}
            }
        }
    }

    private val listener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hid = proxy as BluetoothHidDevice
                register()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hid = null
                host = null
            }
        }
    }

    fun start() {
        val ok = adapter.getProfileProxy(context, listener, BluetoothProfile.HID_DEVICE)
        if (!ok) {
            onStatus("Este telefono no soporta el modo mando/teclado Bluetooth (HID)")
        } else {
            onStatus("Iniciando Bluetooth...")
        }
    }

    private fun register() {
        val sdp = BluetoothHidDeviceAppSdpSettings(
            if (padOnly) "XODOS-blip Gamepad" else "XODOS-blip",
            "Mando Bluetooth XODOS-blip",
            "Raulersito",
            if (padOnly) BluetoothHidDevice.SUBCLASS2_GAMEPAD else BluetoothHidDevice.SUBCLASS1_COMBO,
            if (padOnly) PAD else DESCRIPTOR
        )
        val ok = hid?.registerApp(sdp, null, null, context.mainExecutor, callback) ?: false
        if (!ok) {
            onStatus("No se pudo registrar el mando. Tu telefono puede tener el HID desactivado.")
        }
    }

    fun connect(device: BluetoothDevice) {
        val ok = hid?.connect(device) ?: false
        if (!ok) onStatus("No se pudo conectar. Empareja primero desde el otro dispositivo.")
    }

    fun setKey(usage: Int, down: Boolean) {
        synchronized(pressed) {
            if (down) pressed.add(usage) else pressed.remove(usage)
            send()
        }
    }

    private fun send() {
        if (padOnly) return
        val target = host ?: return
        val device = hid ?: return
        val report = ByteArray(8)
        var i = 2
        for (k in pressed) {
            if (i >= 8) break
            report[i] = k.toByte()
            i++
        }
        device.sendReport(target, REPORT_ID, report)
    }

    // ---------------------------------------------------------- Gamepad

    private val padLock = Any()
    private var padButtons = 0
    private var dpad = 0
    private val padAxes = ByteArray(4)  // X Y Z Rz
    private val padTrig = ByteArray(2)  // Rx (LT), Ry (RT)

    override fun key(name: String, down: Boolean) {
        KEYS[name]?.let { setKey(it, down) }
    }

    private fun setBit(bit: Int, on: Boolean) {
        padButtons = if (on) padButtons or (1 shl bit) else padButtons and (1 shl bit).inv()
    }

    override fun btn(name: String, down: Boolean) {
        synchronized(padLock) {
            val bit = PAD_BITS[name]
            if (bit != null) {
                setBit(bit, down)
                if (name == "ZL") padTrig[0] = if (down) 255.toByte() else 0.toByte()
                if (name == "ZR") padTrig[1] = if (down) 255.toByte() else 0.toByte()
            } else {
                val d = DPAD_BITS[name] ?: return
                dpad = if (down) dpad or d else dpad and d.inv()
            }
            sendPad()
        }
    }

    override fun axis(name: String, v: Float) {
        synchronized(padLock) {
            val s = (v.coerceIn(-1f, 1f) * 127).toInt().toByte()
            val t = (v.coerceIn(0f, 1f) * 255).toInt().toByte()
            when (name) {
                "LX" -> padAxes[0] = s
                "LY" -> padAxes[1] = s
                "RX" -> padAxes[2] = s
                "RY" -> padAxes[3] = s
                "LT" -> { padTrig[0] = t; setBit(8, v > 0.5f) }
                "RT" -> { padTrig[1] = t; setBit(9, v > 0.5f) }
            }
            sendPad()
        }
    }

    private fun resetPad() {
        synchronized(padLock) {
            padButtons = 0
            dpad = 0
            padAxes.fill(0)
            padTrig.fill(0)
        }
    }

    private fun sendPad() {
        val target = host ?: return
        val device = hid ?: return
        val hat = when (dpad) {
            1 -> 1
            3 -> 2
            2 -> 3
            6 -> 4
            4 -> 5
            12 -> 6
            8 -> 7
            9 -> 8
            else -> 0
        }
        val r = ByteArray(9)
        r[0] = padButtons.toByte()
        r[1] = (padButtons shr 8).toByte()
        r[2] = hat.toByte()
        for (i in 0..3) r[3 + i] = padAxes[i]
        r[7] = padTrig[0]
        r[8] = padTrig[1]
        device.sendReport(target, PAD_ID, r)
    }

    fun stop() {
        try {
            synchronized(pressed) {
                pressed.clear()
                send()
            }
            hid?.unregisterApp()
            if (hid != null) {
                adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid)
            }
        } catch (e: Exception) {
            // ignorar al cerrar
        }
        hid = null
        host = null
    }
}
