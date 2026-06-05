#!/usr/bin/env python3
"""
Mock do Simulador Estapar — porta 8085

Simula o sistema externo que:
  1. Expoe GET /garage          → configuracao da garage (setores + vagas)
  2. Envia POST /api/webhook    → eventos ENTRY / PARKED / EXIT ao backend

Uso local:
  python3 simulator-mock.py

Uso via Docker (a URL do backend e configurada pela variavel de ambiente):
  BACKEND_URL=http://host.docker.internal:8080/api/webhook python3 simulator-mock.py

Endpoints:
  GET  http://localhost:8085/garage           → configuracao da garage
  GET  http://localhost:8085/health           → health check
  POST http://localhost:8085/simulate/entry   → dispara ENTRY  ao backend
  POST http://localhost:8085/simulate/parked  → dispara PARKED ao backend
  POST http://localhost:8085/simulate/exit    → dispara EXIT   ao backend
  POST http://localhost:8085/simulate/flow    → executa fluxo completo (ENTRY+PARKED+EXIT)
"""

import json
import os
import urllib.request
import urllib.error
from http.server import HTTPServer, BaseHTTPRequestHandler
from datetime import datetime

# URL do backend — configuravel via variavel de ambiente
# Dentro do Docker use: http://host.docker.internal:8080/api/webhook
BACKEND_URL = os.environ.get("BACKEND_URL", "http://localhost:8080/api/webhook")
PORT        = int(os.environ.get("PORT", "8085"))

GARAGE_CONFIG = {
    "sectors": [
        {
            "name": "A",
            "base_price": 10.00,
            "max_capacity": 10,
            "open_hour": "08:00",
            "close_hour": "22:00",
            "duration_limit_minutes": 480,
            "spots": [
                {"id": i + 1,  "sector": "A", "lat": round(-23.561684 - i * 0.0001, 6), "lng": -46.655981}
                for i in range(10)
            ]
        },
        {
            "name": "B",
            "base_price": 15.00,
            "max_capacity": 8,
            "open_hour": "08:00",
            "close_hour": "22:00",
            "duration_limit_minutes": 480,
            "spots": [
                {"id": i + 11, "sector": "B", "lat": round(-23.561684 - i * 0.0001, 6), "lng": -46.657981}
                for i in range(8)
            ]
        },
        {
            "name": "C",
            "base_price": 20.00,
            "max_capacity": 5,
            "open_hour": "08:00",
            "close_hour": "22:00",
            "duration_limit_minutes": 480,
            "spots": [
                {"id": i + 19, "sector": "C", "lat": round(-23.561684 - i * 0.0001, 6), "lng": -46.659981}
                for i in range(5)
            ]
        }
    ]
}


def send_to_backend(payload: dict) -> dict:
    data = json.dumps(payload).encode("utf-8")
    req  = urllib.request.Request(
        BACKEND_URL, data=data,
        headers={"Content-Type": "application/json"},
        method="POST"
    )
    try:
        with urllib.request.urlopen(req, timeout=5) as resp:
            return json.loads(resp.read())
    except urllib.error.HTTPError as e:
        return {"error": e.read().decode("utf-8"), "http_status": e.code}
    except Exception as e:
        return {"error": str(e)}


def now_iso() -> str:
    return datetime.now().strftime("%Y-%m-%dT%H:%M:%S")


class SimulatorHandler(BaseHTTPRequestHandler):

    def send_json(self, status: int, body: dict):
        payload = json.dumps(body, ensure_ascii=False, indent=2).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)

    def read_body(self) -> dict:
        length = int(self.headers.get("Content-Length", 0))
        return json.loads(self.rfile.read(length)) if length else {}

    # ── GET ──────────────────────────────────────────────────────────────────

    def do_GET(self):
        if self.path == "/garage":
            self.send_json(200, GARAGE_CONFIG)
        elif self.path == "/health":
            self.send_json(200, {"status": "UP", "backend_url": BACKEND_URL})
        else:
            self.send_json(404, {"error": "Not found"})

    # ── POST ─────────────────────────────────────────────────────────────────

    def do_POST(self):
        body = self.read_body()

        if self.path == "/simulate/entry":
            payload = {
                "event_type":    "ENTRY",
                "license_plate": body.get("license_plate", "SIM0001"),
                "entry_time":    body.get("entry_time", now_iso()),
                "sector":        body.get("sector", "A")
            }
            self.send_json(200, {"sent": payload, "backend_response": send_to_backend(payload)})

        elif self.path == "/simulate/parked":
            sector_name = body.get("sector", "A")
            sector = next((s for s in GARAGE_CONFIG["sectors"] if s["name"] == sector_name),
                          GARAGE_CONFIG["sectors"][0])
            spot = sector["spots"][0]
            payload = {
                "event_type":    "PARKED",
                "license_plate": body.get("license_plate", "SIM0001"),
                "lat":           body.get("lat", spot["lat"]),
                "lng":           body.get("lng", spot["lng"])
            }
            self.send_json(200, {"sent": payload, "backend_response": send_to_backend(payload)})

        elif self.path == "/simulate/exit":
            payload = {
                "event_type":    "EXIT",
                "license_plate": body.get("license_plate", "SIM0001"),
                "exit_time":     body.get("exit_time", now_iso())
            }
            self.send_json(200, {"sent": payload, "backend_response": send_to_backend(payload)})

        elif self.path == "/simulate/flow":
            plate       = body.get("license_plate", "SIM0001")
            sector_name = body.get("sector", "A")
            sector      = next((s for s in GARAGE_CONFIG["sectors"] if s["name"] == sector_name),
                               GARAGE_CONFIG["sectors"][0])
            spot        = sector["spots"][0]
            entry       = body.get("entry_time", now_iso())
            exit_t      = body.get("exit_time",  now_iso())

            steps = []
            for p in [
                {"event_type": "ENTRY",  "license_plate": plate, "entry_time": entry, "sector": sector_name},
                {"event_type": "PARKED", "license_plate": plate, "lat": spot["lat"],  "lng": spot["lng"]},
                {"event_type": "EXIT",   "license_plate": plate, "exit_time": exit_t},
            ]:
                steps.append({"sent": p, "backend_response": send_to_backend(p)})

            self.send_json(200, {"flow": steps})

        else:
            self.send_json(404, {"error": "Unknown endpoint"})

    def log_message(self, fmt, *args):
        print(f"[{datetime.now().strftime('%H:%M:%S')}] {fmt % args}")


if __name__ == "__main__":
    server = HTTPServer(("0.0.0.0", PORT), SimulatorHandler)
    print("=" * 55)
    print(f"  Mock Simulator Estapar — http://0.0.0.0:{PORT}")
    print("=" * 55)
    print("  GET  /garage                → config da garage")
    print("  GET  /health                → health check")
    print("  POST /simulate/entry        → dispara ENTRY")
    print("  POST /simulate/parked       → dispara PARKED")
    print("  POST /simulate/exit         → dispara EXIT")
    print("  POST /simulate/flow         → fluxo completo")
    print("=" * 55)
    print(f"  Backend alvo: {BACKEND_URL}")
    print("  Ctrl+C para encerrar")
    print()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nSimulador encerrado.")
