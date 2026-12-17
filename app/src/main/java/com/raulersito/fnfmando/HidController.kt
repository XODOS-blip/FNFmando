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
    private val onStatus: (String) -> Unit
) {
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

        // Descriptor de teclado estandar con Report ID 1
        private val DESCRIPTOR: ByteArray = intArrayOf(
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
            "Mando FNF",
            "Teclado Bluetooth para FNF",
            "Raulersito",
            BluetoothHidDevice.SUBCLASS1_KEYBOARD,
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

    fun setKey(usage: Int, down: Boolean) {
        synchronized(pressed) {
            if (down) pressed.add(usage) else pressed.remove(usage)
            send()
        }
    }

    private fun send() {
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
