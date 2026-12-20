# XODOS-blip Controller

**Copyright © Raúlersito — proyecto independiente, versión Beta.**

Mando táctil Android que puede enviar controles a un PC Windows por Wi-Fi local (UDP). También conserva la salida Bluetooth HID opcional que ya existía en el proyecto base.

## Funciones

- Diseños táctiles: FNF, carreras, Monster Hunter 4 (3DS) y otros perfiles incluidos.
- Joysticks y botones táctiles; edición de posición y tamaño.
- Envío por Wi-Fi a Windows mediante UDP, puerto `5005`.
- Salida Bluetooth HID opcional en dispositivos Android compatibles.
- El receptor libera las teclas/botones si deja de recibir paquetes, para reducir el riesgo de controles atascados.

> Importante: el perfil visual de Monster Hunter no garantiza compatibilidad automática con todos los juegos o emuladores. El receptor Wi-Fi traduce controles a teclado y, si está instalado el controlador ViGEmBus, a un mando Xbox virtual. Los controles dentro del juego/emulador deben configurarse para coincidir.

## Requisitos

### Android
- Android 9 o superior.
- Wi-Fi para conexión con PC.
- Bluetooth solo si quieres utilizar también esa modalidad.

### Windows
- Windows 10/11.
- Python 3.10 o superior.
- PC y Android conectados a la misma red Wi-Fi (sin aislamiento entre clientes).
- Para mando Xbox virtual: instala ViGEmBus desde su fuente oficial/proyecto mantenido y luego instala `vgamepad`. Si no está disponible, el receptor seguirá aceptando las teclas de teclado.

## Conectar Android con Windows por Wi-Fi

1. En Windows instala Python desde <https://www.python.org/downloads/windows/> y activa **Add Python to PATH**.
2. Descarga/clona este repositorio y extrae la carpeta.
3. Entra en `pc` y ejecuta `INICIAR-WINDOWS.bat`. También puedes abrir CMD ahí y ejecutar:

   ```powershell
   py -m pip install -r ..\requirements.txt
   py receptor.py
   ```

4. El receptor muestra la IP local del PC y el puerto UDP `5005`.
5. Conecta la T50 a la misma red Wi-Fi.
6. Abre XODOS-blip → **Conexión** → **Wi-Fi: conectar a la PC (IP)** e introduce la IP que muestra Windows.
7. En el Firewall de Windows permite Python en redes privadas. No expongas el puerto a Internet ni configures reenvío de puertos en el router.
8. Abre el juego y configura las teclas o el mando Xbox virtual en sus opciones.

Si no conecta, comprueba que ambos equipos están en la misma red, que la IP no cambió y que el router no tiene activado el aislamiento AP/clientes. El receptor usa UDP, no TCP.

## Compilar el APK con GitHub Actions

1. Crea un repositorio nuevo en GitHub.
2. Sube **todo el contenido de esta carpeta**, incluida `.github/workflows/build.yml`.
3. Abre la pestaña **Actions**. El flujo `Compilar APK` se ejecuta al subir cambios a `main` o `master`; también puedes iniciarlo con **Run workflow**.
4. Cuando termine correctamente, abre la ejecución y descarga el artefacto `XODOS-blip-APK`.
5. El APK de depuración estará dentro del ZIP del artefacto como `app-debug.apk`.

El APK generado por esta configuración es de depuración, no una publicación firmada para Play Store.

## Compilación local (opcional)

Necesitas Android Studio/JDK 17 y Gradle 8.9. Desde la raíz del proyecto:

```bash
gradle assembleDebug
```

Salida: `app/build/outputs/apk/debug/app-debug.apk`.

## Créditos

**XODOS-blip**  
**COPYRIGHT © RAÚLERSITO**  
Proyecto personal en fase Beta. No está afiliado a los desarrolladores de los juegos mencionados.

## Gang Beasts
LB=L, RB=R, Y/X/B/A, stick izquierdo=mover, cuadro=SELECT, menu=START, "+"=R3, circulo central=ZR.

## Los Angeles Crimes (combate / manejo)
Tres disenos: "Los Angeles Crimes: combate", "...manejo (flechas)" y "...manejo (volante)". El boton Subir/Bajar manda Y al juego y cambia solo entre combate y manejo.
Combate: MIRA=ZR (solo dispara al tocarla), Recargar=X, Correr=L3, Arma=R, Cambiar=L, mover=stick izq., camara=stick der.
Manejo: Acel.=RT, Freno=LT, Claxon=B, Luces=X, F.mano=A, Puno=R. Chat=START, Mic=SELECT, Like=UP, Camara=DOWN, Salir=LEFT, Movil=RIGHT.

## Carreras y camiones: acelerar y girar (v1.1)

Cada juego de Android lee el mando de forma distinta. Por eso hay **Conexion > Modo de manejo**:

1. **Todo a la vez (recomendado)**: gatillos RT/LT + stick izquierdo + flechas/cruceta. Pruebalo primero.
2. **Mando estandar**: solo gatillos RT (acelerar) y LT (frenar), girar con el stick X.
3. **Stick izquierdo**: arriba acelera, abajo frena (muchos juegos hechos con Unity).
4. **Solo flechas de teclado**.
5. **Botones A / B**: A acelera, B frena.

Disenos nuevos: **Camion / rastra: volante** y **Camion / rastra: flechas** (acelerar, freno, claxon, luces, freno de mano, reversa, camara, pausa).

### Que se corrigio
- Los gatillos se enviaban como ejes Rx/Ry, que Android no reconoce como gatillos. Ahora se envian como Brake/Accelerator (lo que usan los mandos Xbox Bluetooth) y tambien como botones L2/R2.
- Girar manda el stick X y ademas la cruceta/flechas, para juegos que solo leen botones.
- Nuevo **Conexion > Tipo de mando**: "Solo mando" quita el teclado del dispositivo Bluetooth, util si el juego no reconoce el mando.

### Importante al actualizar
El telefono que juega guarda en cache como se ve el mando. Despues de instalar esta version: en el Bluetooth del otro telefono pulsa **Olvidar** en XODOS-blip y vuelve a emparejar. Si no, seguira viendo los gatillos viejos.

### Si el juego sigue sin responder
1. Cambia el Modo de manejo (2, 3, 4).
2. Prueba Tipo de mando > Solo mando y vuelve a emparejar.
3. En los ajustes del juego busca "Mando / Controller / Gamepad" y activalo o remapea.
4. Prueba el mando en una app como "Gamepad Tester" para ver que ejes se mueven.

## Subir a GitHub

```bash
git init
git add .
git commit -m "XODOS-blip v1.1: acelerar y girar en carreras y camiones"
git branch -M main
git remote add origin https://github.com/TU-USUARIO/XODOS-blip.git
git push -u origin main
```

Despues, en la pestana Actions descarga el artefacto `XODOS-blip-APK`.

## Monoposto (F1)
Diseno **Monoposto (F1)**: ERS=Y, DRS=B, vista trasera=X, camara=arriba, setup=abajo, menu=Start. Acelerar y frenar se envian como gatillos RT/LT **y** como stick derecho Y, que es el respaldo (Throttle/Brake Fallback) que usa el juego. Modo de manejo 6 hace lo mismo en cualquier diseno.
