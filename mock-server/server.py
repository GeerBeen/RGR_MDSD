#!/usr/bin/env python3
"""
Локальний REST API сервер-симулятор промислової електроустановки (Варіант 12).
Запуск: python mock-server/server.py
Доступ з Android-емулятора: http://10.0.2.2:8080/
"""

import json
import math
import random
import re
import time
from datetime import datetime, timedelta
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

HOST = "0.0.0.0"
PORT = 8080

STATIONS = {
    1: {
        "id": 1,
        "name": "Головний ввід КТП-1",
        "nominalPowerKw": 400.0,
        "mode": "NORMAL",
    },
    2: {
        "id": 2,
        "name": "Компресорна станція №1",
        "nominalPowerKw": 180.0,
        "mode": "NORMAL",
    },
    3: {
        "id": 3,
        "name": "Індукційна піч Ц-2",
        "nominalPowerKw": 320.0,
        "mode": "ECO",
    },
    4: {
        "id": 4,
        "name": "Насосна установка НС-4",
        "nominalPowerKw": 110.0,
        "mode": "NORMAL",
    },
}


def generate_telemetry(station: dict) -> dict:
    mode = station["mode"]
    nominal = station["nominalPowerKw"]
    t = time.time()

    if mode == "OFF":
        return {
            "stationId": station["id"],
            "timestamp": int(t * 1000),
            "voltage": round(random.uniform(219.0, 221.0), 1),
            "current": 0.0,
            "powerKw": 0.0,
            "frequency": 50.0,
            "powerFactor": 1.0,
            "mode": "OFF",
        }

    # Плавна синусоїда + випадковий шум для реалістичності
    wave = 0.05 * math.sin(t / 12.0)
    if mode == "ECO":
        load_ratio = 0.42 + wave + random.uniform(-0.03, 0.03)
        voltage = 222.0 + random.uniform(-2.5, 2.5)
        cos_phi = 0.93 + random.uniform(-0.02, 0.02)
    elif mode == "OVERLOAD":
        load_ratio = 1.12 + wave + random.uniform(-0.03, 0.05)
        voltage = 204.0 + random.uniform(-8.0, 4.0)
        cos_phi = 0.81 + random.uniform(-0.04, 0.03)
    else:  # NORMAL
        load_ratio = 0.72 + wave + random.uniform(-0.04, 0.04)
        voltage = 220.0 + random.uniform(-4.5, 4.5)
        cos_phi = 0.91 + random.uniform(-0.03, 0.03)

    cos_phi = max(0.65, min(0.99, cos_phi))
    power_kw = max(0.0, nominal * load_ratio)
    # P = sqrt(3) * U_l * I * cos_phi / 1000 -> для фазної 220В: I = P*1000 / (3 * U * cos_phi)
    current = (power_kw * 1000.0) / max(1.0, 3.0 * voltage * cos_phi)
    frequency = 50.0 + random.uniform(-0.18, 0.18)

    effective_mode = "OVERLOAD" if power_kw > nominal else ("IDLE" if power_kw < 1.0 else mode)

    return {
        "stationId": station["id"],
        "timestamp": int(t * 1000),
        "voltage": round(voltage, 1),
        "current": round(current, 1),
        "powerKw": round(power_kw, 2),
        "frequency": round(frequency, 2),
        "powerFactor": round(cos_phi, 2),
        "mode": effective_mode,
    }


def generate_forecast(station: dict) -> list:
    nominal = station["nominalPowerKw"]
    now = datetime.now()
    points = []
    for hour_offset in range(1, 7):
        dt = now + timedelta(hours=hour_offset)
        hour = dt.hour
        # Типовий промисловий профіль навантаження (пік у робочу зміну)
        if 8 <= hour <= 17:
            factor = 0.78 + 0.12 * math.sin((hour - 8) * math.pi / 9.0)
        elif 18 <= hour <= 22:
            factor = 0.62
        else:
            factor = 0.38
        factor += random.uniform(-0.04, 0.04)
        points.append(
            {
                "timeLabel": dt.strftime("%H:00"),
                "expectedPowerKw": round(max(5.0, nominal * factor), 1),
            }
        )
    return points


class TelemetryHandler(BaseHTTPRequestHandler):
    def _send_json(self, status: int, payload):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        path = self.path.split("?")[0]

        if path == "/health":
            self._send_json(200, {"status": "ok", "stations": len(STATIONS)})
            return

        if path == "/api/stations":
            self._send_json(200, list(STATIONS.values()))
            return

        m_tel = re.match(r"^/api/stations/(\d+)/telemetry$", path)
        if m_tel:
            sid = int(m_tel.group(1))
            station = STATIONS.get(sid)
            if not station:
                station = {"id": sid, "name": f"Установка #{sid}", "nominalPowerKw": 200.0, "mode": "NORMAL"}
                STATIONS[sid] = station
            self._send_json(200, generate_telemetry(station))
            return

        m_fc = re.match(r"^/api/stations/(\d+)/forecast$", path)
        if m_fc:
            sid = int(m_fc.group(1))
            station = STATIONS.get(sid, {"id": sid, "nominalPowerKw": 200.0, "mode": "NORMAL"})
            self._send_json(200, generate_forecast(station))
            return

        self._send_json(404, {"error": "Not found"})

    def do_POST(self):
        path = self.path.split("?")[0]
        m_mode = re.match(r"^/api/stations/(\d+)/mode$", path)
        if m_mode:
            sid = int(m_mode.group(1))
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(length).decode("utf-8") if length > 0 else "{}"
            try:
                data = json.loads(raw)
            except json.JSONDecodeError:
                self._send_json(400, {"error": "Invalid JSON"})
                return

            new_mode = str(data.get("mode", "NORMAL")).upper()
            if new_mode not in {"NORMAL", "ECO", "OVERLOAD", "OFF"}:
                self._send_json(400, {"error": f"Unsupported mode: {new_mode}"})
                return

            station = STATIONS.get(sid)
            if not station:
                station = {"id": sid, "name": f"Установка #{sid}", "nominalPowerKw": 200.0, "mode": new_mode}
                STATIONS[sid] = station
            else:
                station["mode"] = new_mode

            self._send_json(200, station)
            return

        self._send_json(404, {"error": "Not found"})

    def log_message(self, format, *args):
        print(f"[{datetime.now().strftime('%H:%M:%S')}] {self.address_string()} - {format % args}")


if __name__ == "__main__":
    server = ThreadingHTTPServer((HOST, PORT), TelemetryHandler)
    print(f"Industrial Telemetry Mock Server running on http://localhost:{PORT}")
    print("Emulator URL: http://10.0.2.2:8080/")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nServer stopped.")
        server.server_close()
