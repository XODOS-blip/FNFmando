# Mando FNF

App Android que convierte el telefono en un teclado Bluetooth para jugar Friday Night Funkin' (flechas + A, B, C).
Creado por Raulersito, ayudante Claude.

## Teclas
- Flechas izquierda, abajo, arriba, derecha -> flechas del teclado
- A -> Enter
- B -> Esc
- C -> Espacio

(Para cambiar teclas edita las constantes `KEY_*` en `HidController.kt` y su uso en `MainActivity.kt`.)

## Compilar en GitHub
1. Sube todo este contenido a un repositorio.
2. Ve a la pestana **Actions** y espera a que termine "Compilar APK" (o pulsa *Run workflow*).
3. Descarga el APK desde **Artifacts > Mando-FNF-APK**.

## Usar
1. Instala el APK en el telefono que sera el mando (Android 9 o superior).
2. Abre la app y acepta los permisos de Bluetooth.
3. Pulsa **Visible**.
4. En el otro dispositivo (donde juegas FNF) busca dispositivos Bluetooth y empareja con este telefono.
5. Cuando diga "Conectado", juega.

Si el otro dispositivo ya estaba emparejado, pulsa **Conectar** y elige su nombre.
