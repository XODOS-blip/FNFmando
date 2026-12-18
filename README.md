# Mando FNF – Gamepad Bluetooth HID

Proyecto Android nativo (Kotlin) para anunciar el teléfono como **gamepad Bluetooth HID**, no como teclado. Incluye controles táctiles para dos sticks, cruceta, botones y gatillos, y flujo de compilación mediante GitHub Actions.

## Uso
1. Compila `app` con Android Studio o mediante el workflow de GitHub Actions.
2. Instala la APK en el dispositivo que hará de mando.
3. En el T50, elimina el emparejamiento Bluetooth anterior con “Mando FNF”.
4. Abre la app, activa la visibilidad y empareja desde el T50.
5. En Mandarine, abre la configuración de controles y asigna los botones/ejes detectados.

## Importante
- El dispositivo emisor debe admitir el perfil Bluetooth HID Device (`BluetoothHidDevice`). No todos los teléfonos/tablets Android lo soportan; el soporte depende del fabricante y la versión del sistema.
- La aplicación usa un descriptor HID de gamepad únicamente. Los diseños antiguos de teclado FNF no envían teclas en esta variante; los diseños de gamepad (incluido Monster Hunter 4) sí envían controles.
- La compatibilidad final depende también de cómo Android del T50 y Mandarine interpreten el descriptor HID. Si no aparece como gamepad, revisa el registro de entrada Bluetooth del sistema antes de atribuirlo al emulador.
- Después de instalar esta versión, borra el emparejamiento antiguo en ambos dispositivos y vuelve a emparejar para que el host lea el descriptor nuevo.
