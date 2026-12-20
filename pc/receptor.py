#!/usr/bin/env python3
"""Receptor Wi-Fi de XODOS-blip para Windows. Protocolo UDP local, puerto 5005."""
import socket
import time

PORT = 5005
BUFFER = 256
IDLE_RELEASE_SECONDS = 2.0

from pynput.keyboard import Controller, Key, KeyCode

kb = Controller()
KEYS = {
    "left": Key.left, "right": Key.right, "up": Key.up, "down": Key.down,
    "enter": Key.enter, "esc": Key.esc, "space": Key.space,
    "w": KeyCode.from_char("w"), "a": KeyCode.from_char("a"),
    "s": KeyCode.from_char("s"), "d": KeyCode.from_char("d"),
}
held_keys = set()
held_buttons = set()
axes = {"LX": 0.0, "LY": 0.0, "RX": 0.0, "RY": 0.0}

try:
    import vgamepad as vg
    pad = vg.VX360Gamepad()
    B = vg.XUSB_BUTTON
    BUTTONS = {
        "A": B.XUSB_GAMEPAD_A, "B": B.XUSB_GAMEPAD_B,
        "X": B.XUSB_GAMEPAD_X, "Y": B.XUSB_GAMEPAD_Y,
        "L": B.XUSB_GAMEPAD_LEFT_SHOULDER,
        "R": B.XUSB_GAMEPAD_RIGHT_SHOULDER,
        "SELECT": B.XUSB_GAMEPAD_BACK, "START": B.XUSB_GAMEPAD_START,
        "L3": B.XUSB_GAMEPAD_LEFT_THUMB, "R3": B.XUSB_GAMEPAD_RIGHT_THUMB,
        "UP": B.XUSB_GAMEPAD_DPAD_UP, "DOWN": B.XUSB_GAMEPAD_DPAD_DOWN,
        "LEFT": B.XUSB_GAMEPAD_DPAD_LEFT, "RIGHT": B.XUSB_GAMEPAD_DPAD_RIGHT,
    }
except Exception as exc:
    pad = None
    BUTTONS = {}
    print(f"Aviso: mando Xbox virtual no disponible ({exc}). Se usaran las teclas compatibles.")


def set_key(name, down):
    """Pulsa o suelta una tecla solo si cambia su estado."""
    key = KEYS.get(name)
    if key is None:
        return
    if down and name not in held_keys:
        kb.press(key)
        held_keys.add(name)
    elif not down and name in held_keys:
        kb.release(key)
        held_keys.discard(name)


def axes_to_keys(name, v):
    """Sin mando Xbox virtual: volante y pedales se convierten en flechas."""
    if name == "LX":
        set_key("left", v < -0.4)
        set_key("right", v > 0.4)
    elif name == "LY":
        set_key("up", v < -0.4)
        set_key("down", v > 0.4)
    elif name == "RT":
        set_key("up", v > 0.5)
    elif name == "LT":
        set_key("down", v > 0.5)


def update_pad():
    if pad is not None:
        pad.update()


def release_all():
    for name in tuple(held_keys):
        key = KEYS.get(name)
        if key is not None:
            try:
                kb.release(key)
            except Exception:
                pass
        held_keys.discard(name)
    if pad is not None:
        for name in tuple(held_buttons):
            button = BUTTONS.get(name)
            if button is not None:
                try:
                    pad.release_button(button=button)
                except Exception:
                    pass
        held_buttons.clear()
        for name in axes:
            axes[name] = 0.0
        try:
            pad.left_joystick_float(0.0, 0.0)
            pad.right_joystick_float(0.0, 0.0)
            pad.left_trigger(value=0)
            pad.right_trigger(value=0)
            update_pad()
        except Exception:
            pass


def handle(message):
    parts = message.decode("ascii").strip().split()
    if len(parts) != 3:
        return
    kind, name, value = parts
    if kind == "k" and name in KEYS and value in ("0", "1"):
        key = KEYS[name]
        (kb.press if value == "1" else kb.release)(key)
        (held_keys.add if value == "1" else held_keys.discard)(name)
        return
    if pad is None:
        if kind == "a":
            try:
                axes_to_keys(name, float(value))
            except ValueError:
                pass
        return
    if kind == "b" and value in ("0", "1"):
        down = value == "1"
        if name in ("ZL", "ZR"):
            (pad.left_trigger if name == "ZL" else pad.right_trigger)(255 if down else 0)
        elif name in BUTTONS:
            (pad.press_button if down else pad.release_button)(button=BUTTONS[name])
            (held_buttons.add if down else held_buttons.discard)(name)
        update_pad()
        return
    if kind == "a":
        v = max(-1.0, min(1.0, float(value)))
        if name == "LT":
            pad.left_trigger_float(value_float=max(0.0, min(1.0, v)))
        elif name == "RT":
            pad.right_trigger_float(value_float=max(0.0, min(1.0, v)))
        elif name in axes:
            axes[name] = v
            pad.left_joystick_float(axes["LX"], -axes["LY"])
            pad.right_joystick_float(axes["RX"], -axes["RY"])
        update_pad()


def local_ip():
    probe = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        probe.connect(("192.0.2.1", 9))
        return probe.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        probe.close()


def main():
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        sock.bind(("0.0.0.0", PORT))
    except OSError as exc:
        print(f"No se pudo abrir el puerto UDP {PORT}: {exc}")
        print("Cierra otra instancia de receptor.py y vuelve a intentarlo.")
        return 1
    sock.settimeout(0.25)
    print("XODOS-blip | Receptor Wi-Fi para Windows")
    print(f"IP de esta PC: {local_ip()} | Puerto UDP: {PORT}")
    print("Conecta la T50 a la misma red Wi-Fi. Ctrl+C para salir.")
    last_packet = time.monotonic()
    try:
        while True:
            try:
                data, _address = sock.recvfrom(BUFFER)
                handle(data)
                last_packet = time.monotonic()
            except socket.timeout:
                if time.monotonic() - last_packet > IDLE_RELEASE_SECONDS:
                    release_all()
                    last_packet = time.monotonic()
            except (ValueError, UnicodeDecodeError) as exc:
                print(f"Paquete ignorado: {exc}")
    except KeyboardInterrupt:
        print("\nCerrando receptor...")
    finally:
        release_all()
        sock.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
