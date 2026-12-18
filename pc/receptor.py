#!/usr/bin/env python3
"""Receptor Wi-Fi de Mando FNF (corre en la PC).

Instalar:   pip install pynput vgamepad      (vgamepad solo Windows, para juegos con mando)
Usar:       python receptor.py   y poner en la app la IP que se muestra.
El telefono y la PC deben estar en la misma red Wi-Fi.
"""
import socket
from pynput.keyboard import Controller, Key

PORT = 5005
kb = Controller()
KEYS = {"left": Key.left, "right": Key.right, "up": Key.up, "down": Key.down,
        "enter": Key.enter, "esc": Key.esc, "space": Key.space}

try:
    import vgamepad as vg
    pad = vg.VX360Gamepad()
    B = vg.XUSB_BUTTON
    BUTTONS = {"A": B.XUSB_GAMEPAD_A, "B": B.XUSB_GAMEPAD_B, "X": B.XUSB_GAMEPAD_X,
               "Y": B.XUSB_GAMEPAD_Y, "L": B.XUSB_GAMEPAD_LEFT_SHOULDER,
               "R": B.XUSB_GAMEPAD_RIGHT_SHOULDER, "SELECT": B.XUSB_GAMEPAD_BACK,
               "START": B.XUSB_GAMEPAD_START, "L3": B.XUSB_GAMEPAD_LEFT_THUMB,
               "R3": B.XUSB_GAMEPAD_RIGHT_THUMB, "UP": B.XUSB_GAMEPAD_DPAD_UP,
               "DOWN": B.XUSB_GAMEPAD_DPAD_DOWN, "LEFT": B.XUSB_GAMEPAD_DPAD_LEFT,
               "RIGHT": B.XUSB_GAMEPAD_DPAD_RIGHT}
except Exception:
    pad = None
    print("Sin vgamepad: solo funcionan las teclas (FNF).")

axes = {"LX": 0.0, "LY": 0.0, "RX": 0.0, "RY": 0.0}

def handle(kind, name, val):
    if kind == "k":
        key = KEYS.get(name)
        if key is not None:
            (kb.press if val == "1" else kb.release)(key)
    elif pad is None:
        return
    elif kind == "b":
        down = val == "1"
        if name in ("ZL", "ZR"):
            (pad.left_trigger if name == "ZL" else pad.right_trigger)(255 if down else 0)
        elif name in BUTTONS:
            (pad.press_button if down else pad.release_button)(button=BUTTONS[name])
        pad.update()
    elif kind == "a":
        v = float(val)
        if name == "LT":
            pad.left_trigger_float(value_float=v)
        elif name == "RT":
            pad.right_trigger_float(value_float=v)
        elif name in axes:
            axes[name] = v
            pad.left_joystick_float(axes["LX"], -axes["LY"])    # en Android abajo es +
            pad.right_joystick_float(axes["RX"], -axes["RY"])
        pad.update()

def local_ip():
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except Exception:
        return "?"

sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
sock.bind(("0.0.0.0", PORT))
print(f"IP de esta PC: {local_ip()}   puerto: {PORT}\nEsperando al telefono... (Ctrl+C para salir)")
while True:
    data, _ = sock.recvfrom(256)
    try:
        handle(*data.decode().split())
    except Exception as e:
        print("Paquete ignorado:", data, e)
