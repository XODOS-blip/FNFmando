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
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

@SuppressLint("MissingPermission")
class MainActivity : Activity() {

    private var hid: HidController? = null
    private var wifi: WifiOutput? = null
    private var adapter: BluetoothAdapter? = null
    private var btStatus: String? = "Iniciando..."
    private var wifiStatus: String? = null
    private var layoutIndex = 0
    private var askedPermissions = false
    private var editing = false
    private lateinit var editBar: LinearLayout
    private lateinit var statusView: TextView
    private lateinit var content: FrameLayout
    private val layouts by lazy {
        Layouts(this) { out() }.also { l -> l.switchTo = { i -> runOnUiThread { showLayout(i) } } }
    }

    // Bluetooth y Wi-Fi a la vez: cada pulsacion se envia a los dos si estan activos
    private val both = object : Output {
        override fun key(name: String, down: Boolean) { hid?.key(name, down); wifi?.key(name, down) }
        override fun btn(name: String, down: Boolean) { hid?.btn(name, down); wifi?.btn(name, down) }
        override fun axis(name: String, v: Float) { hid?.axis(name, v); wifi?.axis(name, v) }
    }

    private fun out(): Output? = both

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prefs = getSharedPreferences("mando", MODE_PRIVATE)
        layoutIndex = prefs.getInt("layout", 0).coerceIn(0, Layouts.NAMES.size - 1)
        val ip = prefs.getString("ip", "") ?: ""
        if (prefs.getBoolean("wifi", false) && ip.isNotEmpty()) {
            wifi = WifiOutput(ip)
            wifiStatus = "Wi-Fi: enviando a $ip"
        }
        buildUi()
        showLayout(layoutIndex)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        startHidIfPossible()
    }

    override fun onDestroy() {
        hid?.stop()
        hid = null
        wifi?.close()
        wifi = null
        super.onDestroy()
    }

    // ---------------------------------------------------------------- UI

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
    }

    private fun setStatus(text: String) {
        btStatus = text
        refreshStatus()
    }

    private fun refreshStatus() {
        runOnUiThread {
            statusView.text = listOfNotNull(btStatus, wifiStatus).joinToString("\n")
        }
    }

    private fun topButton(label: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.setOnClickListener { onClick() }
        return b
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.parseColor("#14091F"))
        root.setPadding(dp(8), dp(8), dp(8), dp(8))

        val brand = TextView(this)
        brand.text = "XODOS-blip  •  COPYRIGHT © RAÚLERSITO"
        brand.setTextColor(Color.parseColor("#55D6FF"))
        brand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        brand.setTypeface(null, android.graphics.Typeface.BOLD)
        root.addView(brand, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(22)))

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL

        statusView = TextView(this)
        statusView.text = "Iniciando..."
        statusView.setTextColor(Color.WHITE)
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        top.addView(statusView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(topButton("Editar") { setEditing(true) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        top.addView(topButton("Diseno") { chooseLayout() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        top.addView(topButton("Conexion") { connectionMenu() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        root.addView(top, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        editBar = LinearLayout(this)
        editBar.orientation = LinearLayout.HORIZONTAL
        editBar.gravity = Gravity.CENTER_VERTICAL
        editBar.visibility = View.GONE
        val hint = TextView(this)
        hint.text = "Toca un boton y arrastralo. Usa - y + para el tamano."
        hint.setTextColor(Color.YELLOW)
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        editBar.addView(hint, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        editBar.addView(topButton("-") { resizeSelected(0.85f) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        editBar.addView(topButton("+") { resizeSelected(1.18f) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        editBar.addView(topButton("Reiniciar") { confirmReset() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        editBar.addView(topButton("Listo") { setEditing(false) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        root.addView(editBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun showLayout(i: Int) {
        layoutIndex = i
        getSharedPreferences("mando", MODE_PRIVATE).edit().putInt("layout", i).apply()
        content.removeAllViews()
        val view = layouts.build(i)
        view.editMode = editing
        content.addView(view, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    }

    private fun pos(): PosLayout? = content.getChildAt(0) as? PosLayout

    private fun setEditing(on: Boolean) {
        editing = on
        editBar.visibility = if (on) View.VISIBLE else View.GONE
        pos()?.editMode = on
    }

    private fun resizeSelected(f: Float) {
        val p = pos() ?: return
        if (p.hasSelection()) p.resize(f)
        else Toast.makeText(this, "Toca primero un boton", Toast.LENGTH_SHORT).show()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Reiniciar este diseno?")
            .setMessage("Los botones vuelven a su sitio y tamano originales.")
            .setPositiveButton("Reiniciar") { _, _ -> pos()?.reset() }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun chooseLayout() {
        AlertDialog.Builder(this)
            .setTitle("Diseno del mando")
            .setItems(Layouts.NAMES.toTypedArray()) { _, which -> showLayout(which) }
            .show()
    }

    private fun connectionMenu() {
        val items = arrayOf(
            "Bluetooth: hacerse visible",
            "Bluetooth: conectar a un dispositivo",
            "Bluetooth: tipo de mando",
            "Modo de manejo (acelerar / girar)",
            "Wi-Fi: conectar a la PC (IP)",
            "Wi-Fi: desactivar"
        )
        AlertDialog.Builder(this)
            .setTitle("Conexion XODOS-blip")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> makeDiscoverable()
                    1 -> chooseDevice()
                    2 -> chooseHidType()
                    3 -> chooseDriveMode()
                    4 -> askIp()
                    else -> stopWifi()
                }
            }
            .show()
    }

    private fun chooseDriveMode() {
        AlertDialog.Builder(this)
            .setTitle("Modo de manejo")
            .setSingleChoiceItems(Drive.MODES.toTypedArray(), layouts.drive.mode) { d, which ->
                layouts.drive.setMode(which)
                Toast.makeText(this, Drive.MODES[which], Toast.LENGTH_SHORT).show()
                d.dismiss()
            }
            .show()
    }

    private fun chooseHidType() {
        val prefs = getSharedPreferences("mando", MODE_PRIVATE)
        val items = arrayOf(
            "Mando + teclado (flechas para FNF)",
            "Solo mando (mejor para juegos de carreras)"
        )
        val current = if (prefs.getBoolean("padonly", false)) 1 else 0
        AlertDialog.Builder(this)
            .setTitle("Tipo de mando Bluetooth")
            .setSingleChoiceItems(items, current) { d, which ->
                prefs.edit().putBoolean("padonly", which == 1).apply()
                d.dismiss()
                hid?.stop()
                hid = null
                startHidIfPossible()
                AlertDialog.Builder(this)
                    .setTitle("Importante")
                    .setMessage("Para que el otro telefono vea el cambio, ve a su Bluetooth, " +
                        "pulsa Olvidar en este dispositivo y vuelve a emparejarlo.")
                    .setPositiveButton("Entendido", null)
                    .show()
            }
            .show()
    }

    private fun stopWifi() {
        wifi?.close()
        wifi = null
        wifiStatus = null
        getSharedPreferences("mando", MODE_PRIVATE).edit().putBoolean("wifi", false).apply()
        refreshStatus()
    }

    private fun askIp() {
        val prefs = getSharedPreferences("mando", MODE_PRIVATE)
        val input = EditText(this)
        input.hint = "Ej: 192.168.1.50"
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        input.setText(prefs.getString("ip", ""))
        AlertDialog.Builder(this)
            .setTitle("IP de la PC (la muestra receptor.py)")
            .setView(input)
            .setPositiveButton("Conectar") { _, _ ->
                val ip = input.text.toString().trim()
                if (ip.isNotEmpty()) {
                    prefs.edit().putString("ip", ip).putBoolean("wifi", true).apply()
                    wifi?.close()
                    wifi = WifiOutput(ip)
                    wifiStatus = "Wi-Fi: enviando a $ip"
                    refreshStatus()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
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
        val padOnly = getSharedPreferences("mando", MODE_PRIVATE).getBoolean("padonly", false)
        val controller = HidController(this, bt, padOnly) { msg -> setStatus(msg) }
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
