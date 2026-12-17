package com.raulersito.fnfmando

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

@SuppressLint("MissingPermission")
class MainActivity : Activity() {

    private var hid: HidController? = null
    private var adapter: BluetoothAdapter? = null
    private lateinit var statusView: TextView
    private var askedPermissions = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        startHidIfPossible()
    }

    override fun onDestroy() {
        hid?.stop()
        hid = null
        super.onDestroy()
    }

    // ---------------------------------------------------------------- UI

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
    }

    private fun setStatus(text: String) {
        runOnUiThread { statusView.text = text }
    }

    private fun makeButton(label: String, color: Int, textSp: Float, usage: Int?): Button {
        val b = Button(this)
        b.text = label
        b.isAllCaps = false
        b.minHeight = 0
        b.minWidth = 0
        b.setPadding(0, 0, 0, 0)
        b.setTextColor(Color.WHITE)
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)
        b.setTypeface(Typeface.DEFAULT_BOLD)
        val bg = GradientDrawable()
        bg.cornerRadius = dp(18).toFloat()
        bg.setColor((color and 0x00FFFFFF) or 0x55000000)
        bg.setStroke(dp(3), color)
        b.background = bg
        if (usage != null) {
            b.setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.alpha = 1f
                        bg.setColor((color and 0x00FFFFFF) or 0xAA000000.toInt())
                        hid?.setKey(usage, true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.alpha = 0.85f
                        bg.setColor((color and 0x00FFFFFF) or 0x55000000)
                        hid?.setKey(usage, false)
                    }
                }
                true
            }
            b.alpha = 0.85f
        }
        return b
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.parseColor("#14091F"))
        root.setPadding(dp(8), dp(8), dp(8), dp(8))

        // Barra superior: estado + botones de conexion
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL

        statusView = TextView(this)
        statusView.text = "Iniciando..."
        statusView.setTextColor(Color.WHITE)
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        top.addView(statusView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val visible = Button(this)
        visible.text = "Visible"
        visible.setOnClickListener { makeDiscoverable() }
        top.addView(visible, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))

        val connect = Button(this)
        connect.text = "Conectar"
        connect.setOnClickListener { chooseDevice() }
        top.addView(connect, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))

        root.addView(top, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Fila de flechas (hitbox)
        val arrows = LinearLayout(this)
        arrows.orientation = LinearLayout.HORIZONTAL
        val arrowDefs = listOf(
            Triple("\u25C4", Color.parseColor("#C24B99"), HidController.KEY_LEFT),
            Triple("\u25BC", Color.parseColor("#00FFFF"), HidController.KEY_DOWN),
            Triple("\u25B2", Color.parseColor("#12FA05"), HidController.KEY_UP),
            Triple("\u25BA", Color.parseColor("#F9393F"), HidController.KEY_RIGHT)
        )
        for (a in arrowDefs) {
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            lp.setMargins(dp(4), dp(4), dp(4), dp(4))
            arrows.addView(makeButton(a.first, a.second, 44f, a.third), lp)
        }
        root.addView(arrows, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Fila inferior: C, B, A
        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.HORIZONTAL
        val smallDefs = listOf(
            Triple("C", Color.parseColor("#9AA0A6"), HidController.KEY_SPACE),
            Triple("B", Color.parseColor("#F2B705"), HidController.KEY_ESC),
            Triple("A", Color.parseColor("#E53935"), HidController.KEY_ENTER)
        )
        for (s in smallDefs) {
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            lp.setMargins(dp(4), dp(4), dp(4), dp(4))
            bottom.addView(makeButton(s.first, s.second, 26f, s.third), lp)
        }
        root.addView(bottom, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(72)))

        setContentView(root)
    }

    // --------------------------------------------------------- Bluetooth

    private fun hasConnectPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    }

    private fun startHidIfPossible() {
        if (hid != null) return

        if (Build.VERSION.SDK_INT >= 31 && !askedPermissions) {
            askedPermissions = true
            val need = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            ).filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
            if (need.isNotEmpty()) {
                requestPermissions(need.toTypedArray(), 1)
                return
            }
        }

        if (!hasConnectPermission()) {
            setStatus("Falta el permiso de Bluetooth. Concedelo en Ajustes > Apps > Mando FNF.")
            return
        }

        val manager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        val bt = manager.adapter
        if (bt == null) {
            setStatus("Este dispositivo no tiene Bluetooth")
            return
        }
        if (!bt.isEnabled) {
            setStatus("Activa el Bluetooth y vuelve a esta app")
            return
        }
        adapter = bt
        val controller = HidController(this, bt) { msg -> setStatus(msg) }
        hid = controller
        controller.start()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        startHidIfPossible()
    }

    private fun makeDiscoverable() {
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
        intent.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo hacer visible el telefono", Toast.LENGTH_LONG).show()
        }
    }

    private fun chooseDevice() {
        val bt = adapter
        if (bt == null || hid == null) {
            Toast.makeText(this, "Bluetooth aun no esta listo", Toast.LENGTH_SHORT).show()
            return
        }
        val devices = bt.bondedDevices.toList()
        if (devices.isEmpty()) {
            Toast.makeText(this, "No hay dispositivos emparejados. Pulsa Visible y empareja desde el otro dispositivo.", Toast.LENGTH_LONG).show()
            return
        }
        val names = devices.map { it.name ?: it.address }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Conectar a...")
            .setItems(names) { _, which -> hid?.connect(devices[which]) }
            .show()
    }
}
