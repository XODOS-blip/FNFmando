package com.raulersito.fnfmando

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.Locale
import java.util.concurrent.Executors

/** Destino de las pulsaciones: Bluetooth (HidController) o Wi-Fi (UDP a la PC). */
interface Output {
    /** Teclas: left, down, up, right, enter, esc, space */
    fun key(name: String, down: Boolean)

    /** Botones: A B X Y L R ZL ZR SELECT START UP DOWN LEFT RIGHT */
    fun btn(name: String, down: Boolean)

    /** Ejes: LX LY RX RY (-1..1, abajo = positivo) y gatillos LT RT (0..1) */
    fun axis(name: String, v: Float)
}

class WifiOutput(private val ip: String, private val port: Int = 5005) : Output {
    private val ex = Executors.newSingleThreadScheduledExecutor()
    private var sock: DatagramSocket? = null
    private var addr: InetAddress? = null

    init {
        // Latido: sin esto el receptor suelta los botones tras 2 s si no llegan paquetes
        ex.scheduleWithFixedDelay({ send("h") }, 500, 500, java.util.concurrent.TimeUnit.MILLISECONDS)
    }

    private fun send(msg: String) {
        ex.execute {
            try {
                if (sock == null) {
                    sock = DatagramSocket()
                    addr = InetAddress.getByName(ip)
                }
                val data = msg.toByteArray()
                sock?.send(DatagramPacket(data, data.size, addr, port))
            } catch (e: Exception) {
                // sin red: se ignora
            }
        }
    }

    override fun key(name: String, down: Boolean) = send("k $name ${if (down) 1 else 0}")
    override fun btn(name: String, down: Boolean) = send("b $name ${if (down) 1 else 0}")
    override fun axis(name: String, v: Float) = send("a $name " + String.format(Locale.US, "%.2f", v))

    fun close() {
        ex.execute { sock?.close(); sock = null }
        ex.shutdown()
    }
}
