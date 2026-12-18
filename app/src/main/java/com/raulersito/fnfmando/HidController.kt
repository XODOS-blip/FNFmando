package com.raulersito.fnfmando

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.Context

/**
 * Hace que el telefono se anuncie como un GAMEPAD Bluetooth HID.
 * El host debe reconocerlo como controlador de juegos.
 */
@SuppressLint("MissingPermission")
class HidController(
    private val context: Context,
    private val adapter: BluetoothAdapter,
    private val onStatus: (String) -> Unit
) : Output {
    companion object {
        private const val PAD_ID = 1

        // Posicion de cada boton en el reporte del gamepad (orden tipo Xbox en Android)
        private val PAD_BITS = mapOf(
            "A" to 0, "B" to 1, "X" to 3, "Y" to 4, "L" to 6, "R" to 7,
            "ZL" to 8, "ZR" to 9, "SELECT" to 10, "START" to 11, "L3" to 13, "R3" to 14
        )
        private val DPAD_BITS = mapOf("UP" to 1, "RIGHT" to 2, "DOWN" to 4, "LEFT" to 8)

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
            0x09, 0x33, 0x09, 0x34, 0x15, 0x00, 0x26, 0xFF, 0x00,
            0x75, 0x08, 0x95, 0x02, 0x81, 0x02,
            0xC0
        ).map { it.toByte() }.toByteArray()

        // Solo descriptor de gamepad: no se anuncia una colección de teclado.
        private val DESCRIPTOR: ByteArray = PAD
    }

    private var hid: BluetoothHidDevice? = null
    private var host: BluetoothDevice? = null

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            if (registered) {
                onStatus("Listo. Pulsa VISIBLE y empareja este mando desde el Bluetooth del otro dispositivo.")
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
            onStatus("Este telefono no soporta el modo gamepad Bluetooth HID")
        } else {
            onStatus("Iniciando Bluetooth...")
        }
    }

    private fun register() {
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "Mando FNF",
            "Controlador de juegos Bluetooth",
            "Mando FNF",
            (BluetoothHidDevice.SUBCLASS1_NONE.toInt() or
                BluetoothHidDevice.SUBCLASS2_GAMEPAD.toInt()).toByte(),
            DESCRIPTOR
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

    // ---------------------------------------------------------- Gamepad

    private val padLock = Any()
    private var padButtons = 0
    private var dpad = 0
    private val padAxes = ByteArray(4)  // X Y Z Rz
    private val padTrig = ByteArray(2)  // Rx (LT), Ry (RT)

    // Este proyecto anuncia exclusivamente un gamepad HID. Las teclas de los
    // diseños de teclado antiguos se ignoran para no exponer un dispositivo teclado.
    override fun key(name: String, down: Boolean) = Unit

    private fun setBit(bit: Int, on: Boolean) {
        padButtons = if (on) padButtons or (1 shl bit) else padButtons and (1 shl bit).inv()
    }

    override fun btn(name: String, down: Boolean) {
        synchronized(padLock) {
            val bit = PAD_BITS[name]
            if (bit != null) {
                setBit(bit, down)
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
            resetPad()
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
