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

## Disenos (boton "Diseno")
FNF, Carreras (volante), Carreras (flechitas), Monster Hunter 4 (3DS), Free Fire.

## Conexion (boton "Conexion") - Bluetooth y Wi-Fi funcionan a la vez
- **Bluetooth**: el telefono se ve como teclado + gamepad. Si ya estaba emparejado, "olvidar" y emparejar de nuevo.
- **Wi-Fi a la PC**: en la PC `pip install pynput vgamepad` y `python pc/receptor.py`; en el telefono, Conexion > Wi-Fi e IP.

## Mapa de botones (Free Fire / Monster Hunter)
Free Fire: FUEGO=ZR, Mirilla=L, Arma=R, Saltar=A, Agachar=B, Recargar=X, Granada=Y, Curar=SELECT, Correr=L3, mover=stick izq., apuntar=stick der.
Monster Hunter 4: igual que los botones del 3DS (A B X Y L R ZL ZR START SELECT), circulo=stick izq., C-stick=stick der.

## Personalizar
Boton "Editar": toca un boton y arrastralo para moverlo; "-" y "+" cambian su tamano; "Reiniciar" restaura el diseno; "Listo" sale. Se guarda por diseno.


## Perfiles Monster Hunter añadidos
- Monster Hunter 4 Ultimate (Nintendo 3DS)
- Monster Hunter Portable 3rd (PSP)
- Monster Hunter Freedom Unite (PSP)

Los dos perfiles PSP utilizan botones estándar de gamepad: stick izquierdo,
cruceta, cuatro botones frontales, L/R, START y SELECT. Ajusta la asignación
en PPSSPP según el mapeo que tengas configurado en el emulador.

## Licencia de creador
Consulta `LICENSE-CREADOR.txt`. La licencia identifica a XODOS-blip como
titular indicado por el creador. No implica afiliación con Capcom, PPSSPP,
Mandarine ni Nintendo.

## Nota de compatibilidad
Los perfiles y el código fuente están preparados, pero no se ha realizado una
prueba física de emparejamiento con tus dispositivos ni una validación de
entrada dentro de PPSSPP/Mandarine. La compilación de GitHub Actions y la
detección como gamepad deben comprobarse en tus equipos. El HID actual conserva
el descriptor combinado teclado/gamepad del proyecto base; si Android receptor
lo clasifica como teclado, será necesario depurar descriptor e informes HID.
