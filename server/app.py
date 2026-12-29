"""PY NFC Wallet — Teaching demo Flask + SQLite backend.

Mock data only. No real payments, transit cards, or official fares.
All money amounts are stored and transferred as integer sen (RM1.00 = 100 sen).
"""

from __future__ import annotations

import json
import os
import secrets
import sqlite3
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

from flask import Flask, jsonify, request

BASE_DIR = Path(__file__).resolve().parent
STATIONS_PATH = BASE_DIR / "stations.json"
DEFAULT_DB_PATH = BASE_DIR / "py_wallet.db"

# Demo fare rule (not official):
# RM1.20 base + RM0.15 per station travelled (by list position), capped at RM6.00.
BASE_FARE_SEN = 120
PER_STATION_SEN = 15
MAX_FARE_SEN = 600


def load_stations(path: Path = STATIONS_PATH) -> tuple[list[dict[str, str]], dict[str, int], dict[str, str]]:
    with path.open("r", encoding="utf-8") as f:
        stations: list[dict[str, str]] = json.load(f)
    index_by_code = {station["code"]: idx for idx, station in enumerate(stations)}
    name_by_code = {station["code"]: station["name"] for station in stations}
    return stations, index_by_code, name_by_code


def calculate_fare_sen(
    origin_code: str,
    destination_code: str,
    index_by_code: dict[str, int],
) -> tuple[int, int]:
    """Return (fare_sen, stations_travelled) counted by list position.

    Raises ValueError for unknown stations or identical origin/destination.
    """
    if origin_code not in index_by_code:
        raise ValueError(f"Unknown origin station: {origin_code}")
    if destination_code not in index_by_code:
        raise ValueError(f"Unknown destination station: {destination_code}")
    if origin_code == destination_code:
        raise ValueError("Origin and destination must be different stations.")

    stations_travelled = abs(index_by_code[origin_code] - index_by_code[destination_code])
    fare_sen = min(BASE_FARE_SEN + PER_STATION_SEN * stations_travelled, MAX_FARE_SEN)
    return fare_sen, stations_travelled


def _utc_now_iso() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def _normalize_uid(raw: Any) -> str:
    if not isinstance(raw, str):
        return ""
    return raw.strip().replace(":", "").replace(" ", "").upper()


def _normalize_station_code(raw: Any) -> str:
    if not isinstance(raw, str):
        return ""
    return raw.strip().upper()


def _is_valid_positive_int(value: Any) -> bool:
    return isinstance(value, int) and not isinstance(value, bool) and value > 0


def _generate_mock_card_number(conn: sqlite3.Connection) -> str:
    """Generate a unique mock transit card number like PY-4821-9034-1127."""
    for _ in range(20):
        part1 = secrets.randbelow(9000) + 1000
        part2 = secrets.randbelow(9000) + 1000
        part3 = secrets.randbelow(9000) + 1000
        candidate = f"PY-{part1}-{part2}-{part3}"
        row = conn.execute(
            "SELECT 1 FROM cards WHERE card_number = ?",
            (candidate,),
        ).fetchone()
        if row is None:
            return candidate
    raise RuntimeError("Unable to generate unique mock card number.")


def _connect(db_path: str) -> sqlite3.Connection:
    conn = sqlite3.connect(db_path, timeout=10.0, isolation_level=None)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    conn.execute("PRAGMA journal_mode = WAL")
    return conn


def init_db(db_path: str) -> None:
    conn = _connect(db_path)
    try:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS cards (
                tag_uid TEXT PRIMARY KEY,
                card_number TEXT UNIQUE NOT NULL,
                balance_sen INTEGER NOT NULL CHECK (balance_sen >= 0),
                created_at TEXT NOT NULL
            )
            """
        )
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS transactions (
                transaction_id TEXT PRIMARY KEY,
                tag_uid TEXT NOT NULL,
                type TEXT NOT NULL CHECK (type IN ('TOP_UP', 'FARE')),
                amount_sen INTEGER NOT NULL CHECK (amount_sen > 0),
                station_code TEXT,
                origin_code TEXT,
                destination_code TEXT,
                stations_travelled INTEGER,
                balance_after_sen INTEGER NOT NULL CHECK (balance_after_sen >= 0),
                created_at TEXT NOT NULL,
                FOREIGN KEY (tag_uid) REFERENCES cards (tag_uid)
            )
            """
        )
        conn.execute(
            """
            CREATE INDEX IF NOT EXISTS idx_transactions_tag_created
            ON transactions (tag_uid, rowid DESC)
            """
        )
    finally:
        conn.close()


def _serialize_transaction(row: sqlite3.Row, name_by_code: dict[str, str]) -> dict[str, Any]:
    station_code = row["station_code"]
    origin_code = row["origin_code"]
    destination_code = row["destination_code"]
    return {
        "transaction_id": row["transaction_id"],
        "tag_uid": row["tag_uid"],
        "type": row["type"],
        "amount_sen": row["amount_sen"],
        "station_code": station_code,
        "station_name": name_by_code.get(station_code) if station_code else None,
        "origin_code": origin_code,
        "origin_name": name_by_code.get(origin_code) if origin_code else None,
        "destination_code": destination_code,
        "destination_name": name_by_code.get(destination_code) if destination_code else None,
        "stations_travelled": row["stations_travelled"],
        "balance_after_sen": row["balance_after_sen"],
        "created_at": row["created_at"],
    }


def create_app(db_path: str | Path | None = None, stations_path: Path = STATIONS_PATH) -> Flask:
    app = Flask(__name__)
    resolved_db_path = str(db_path or os.environ.get("PY_WALLET_DB", DEFAULT_DB_PATH))
    stations, index_by_code, name_by_code = load_stations(stations_path)

    app.config["DB_PATH"] = resolved_db_path
    app.config["STATIONS"] = stations
    app.config["INDEX_BY_CODE"] = index_by_code
    app.config["NAME_BY_CODE"] = name_by_code

    init_db(resolved_db_path)

    @app.get("/health")
    def health() -> tuple[Any, int]:
        return jsonify({
            "ok": True,
            "stations": len(stations),
            "demo": True,
        }), 200

    @app.get("/stations")
    def get_stations() -> tuple[Any, int]:
        return jsonify({"stations": stations}), 200

    @app.post("/cards/register")
    def register_card() -> tuple[Any, int]:
        body = request.get_json(silent=True) or {}
        tag_uid = _normalize_uid(body.get("tag_uid"))
        if not tag_uid or len(tag_uid) < 4 or len(tag_uid) > 32:
            return jsonify({"error": "Invalid or missing tag_uid."}), 400
        if not all(ch in "0123456789ABCDEF" for ch in tag_uid):
            return jsonify({"error": "tag_uid must contain only hexadecimal characters."}), 400

        conn = _connect(resolved_db_path)
        try:
            conn.execute("BEGIN IMMEDIATE")
            existing = conn.execute(
                "SELECT tag_uid, card_number, balance_sen, created_at FROM cards WHERE tag_uid = ?",
                (tag_uid,),
            ).fetchone()
            if existing is not None:
                conn.execute("ROLLBACK")
                return jsonify({
                    "error": "Card is already registered.",
                    "card_number": existing["card_number"],
                }), 409

            card_number = _generate_mock_card_number(conn)
            created_at = _utc_now_iso()
            conn.execute(
                "INSERT INTO cards (tag_uid, card_number, balance_sen, created_at) VALUES (?, ?, ?, ?)",
                (tag_uid, card_number, 0, created_at),
            )
            conn.execute("COMMIT")
            return jsonify({
                "tag_uid": tag_uid,
                "card_number": card_number,
                "balance_sen": 0,
                "created_at": created_at,
            }), 201
        except Exception:
            if conn.in_transaction:
                conn.execute("ROLLBACK")
            raise
        finally:
            conn.close()

    @app.get("/cards/<tag_uid>/balance")
    def get_balance(tag_uid: str) -> tuple[Any, int]:
        normalized = _normalize_uid(tag_uid)
        conn = _connect(resolved_db_path)
        try:
            row = conn.execute(
                "SELECT tag_uid, card_number, balance_sen, created_at FROM cards WHERE tag_uid = ?",
                (normalized,),
            ).fetchone()
            if row is None:
                return jsonify({"error": "Unknown card. Please register this tag first."}), 404
            return jsonify({
                "tag_uid": row["tag_uid"],
                "card_number": row["card_number"],
                "balance_sen": row["balance_sen"],
                "created_at": row["created_at"],
            }), 200
        finally:
            conn.close()

    @app.post("/cards/topup")
    def top_up() -> tuple[Any, int]:
        body = request.get_json(silent=True) or {}
        tag_uid = _normalize_uid(body.get("tag_uid"))
        station_code = _normalize_station_code(body.get("station_code"))
        amount_sen = body.get("amount_sen")
        transaction_id = body.get("transaction_id")
        if isinstance(transaction_id, str):
            transaction_id = transaction_id.strip()

        if not tag_uid:
            return jsonify({"error": "Missing tag_uid."}), 400
        if not transaction_id or not isinstance(transaction_id, str):
            return jsonify({"error": "Missing transaction_id."}), 400
        if not _is_valid_positive_int(amount_sen):
            return jsonify({"error": "amount_sen must be a positive integer in sen."}), 400
        if station_code not in index_by_code:
            return jsonify({"error": f"Unknown station code: {station_code}"}), 400

        conn = _connect(resolved_db_path)
        try:
            conn.execute("BEGIN IMMEDIATE")

            existing_tx = conn.execute(
                "SELECT * FROM transactions WHERE transaction_id = ?",
                (transaction_id,),
            ).fetchone()
            if existing_tx is not None:
                if existing_tx["tag_uid"] != tag_uid or existing_tx["type"] != "TOP_UP":
                    conn.execute("ROLLBACK")
                    return jsonify({"error": "transaction_id already used for a different operation."}), 409
                card = conn.execute(
                    "SELECT tag_uid, card_number, balance_sen FROM cards WHERE tag_uid = ?",
                    (tag_uid,),
                ).fetchone()
                conn.execute("COMMIT")
                return jsonify({
                    "duplicate": True,
                    "tag_uid": card["tag_uid"],
                    "card_number": card["card_number"],
                    "balance_sen": card["balance_sen"],
                    "transaction": _serialize_transaction(existing_tx, name_by_code),
                }), 200

            card = conn.execute(
                "SELECT tag_uid, card_number, balance_sen FROM cards WHERE tag_uid = ?",
                (tag_uid,),
            ).fetchone()
            if card is None:
                conn.execute("ROLLBACK")
                return jsonify({"error": "Unknown card. Please register this tag first."}), 404

            new_balance_sen = int(card["balance_sen"]) + amount_sen
            created_at = _utc_now_iso()
            conn.execute(
                "UPDATE cards SET balance_sen = ? WHERE tag_uid = ?",
                (new_balance_sen, tag_uid),
            )
            conn.execute(
                """
                INSERT INTO transactions (
                    transaction_id, tag_uid, type, amount_sen,
                    station_code, origin_code, destination_code,
                    stations_travelled, balance_after_sen, created_at
                ) VALUES (?, ?, 'TOP_UP', ?, ?, NULL, NULL, NULL, ?, ?)
                """,
                (transaction_id, tag_uid, amount_sen, station_code, new_balance_sen, created_at),
            )
            tx_row = conn.execute(
                "SELECT * FROM transactions WHERE transaction_id = ?",
                (transaction_id,),
            ).fetchone()
            conn.execute("COMMIT")
            return jsonify({
                "duplicate": False,
                "tag_uid": card["tag_uid"],
                "card_number": card["card_number"],
                "balance_sen": new_balance_sen,
                "transaction": _serialize_transaction(tx_row, name_by_code),
            }), 200
        except Exception:
            if conn.in_transaction:
                conn.execute("ROLLBACK")
            raise
        finally:
            conn.close()

    @app.post("/cards/deduct")
    def deduct_fare() -> tuple[Any, int]:
        body = request.get_json(silent=True) or {}
        tag_uid = _normalize_uid(body.get("tag_uid"))
        origin_code = _normalize_station_code(body.get("origin_code"))
        destination_code = _normalize_station_code(body.get("destination_code"))
        transaction_id = body.get("transaction_id")
        if isinstance(transaction_id, str):
            transaction_id = transaction_id.strip()

        if not tag_uid:
            return jsonify({"error": "Missing tag_uid."}), 400
        if not transaction_id or not isinstance(transaction_id, str):
            return jsonify({"error": "Missing transaction_id."}), 400

        try:
            fare_sen, stations_travelled = calculate_fare_sen(
                origin_code, destination_code, index_by_code
            )
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400

        conn = _connect(resolved_db_path)
        try:
            conn.execute("BEGIN IMMEDIATE")

            existing_tx = conn.execute(
                "SELECT * FROM transactions WHERE transaction_id = ?",
                (transaction_id,),
            ).fetchone()
            if existing_tx is not None:
                if existing_tx["tag_uid"] != tag_uid or existing_tx["type"] != "FARE":
                    conn.execute("ROLLBACK")
                    return jsonify({"error": "transaction_id already used for a different operation."}), 409
                card = conn.execute(
                    "SELECT tag_uid, card_number, balance_sen FROM cards WHERE tag_uid = ?",
                    (tag_uid,),
                ).fetchone()
                conn.execute("COMMIT")
                return jsonify({
                    "duplicate": True,
                    "tag_uid": card["tag_uid"],
                    "card_number": card["card_number"],
                    "balance_sen": card["balance_sen"],
                    "demo_fare_note": "demo fare, not official",
                    "transaction": _serialize_transaction(existing_tx, name_by_code),
                }), 200

            card = conn.execute(
                "SELECT tag_uid, card_number, balance_sen FROM cards WHERE tag_uid = ?",
                (tag_uid,),
            ).fetchone()
            if card is None:
                conn.execute("ROLLBACK")
                return jsonify({"error": "Unknown card. Please register this tag first."}), 404

            current_balance = int(card["balance_sen"])
            if current_balance < fare_sen:
                conn.execute("ROLLBACK")
                return jsonify({
                    "error": "Insufficient balance.",
                    "required_sen": fare_sen,
                    "balance_sen": current_balance,
                }), 409

            new_balance_sen = current_balance - fare_sen
            created_at = _utc_now_iso()
            conn.execute(
                "UPDATE cards SET balance_sen = ? WHERE tag_uid = ?",
                (new_balance_sen, tag_uid),
            )
            conn.execute(
                """
                INSERT INTO transactions (
                    transaction_id, tag_uid, type, amount_sen,
                    station_code, origin_code, destination_code,
                    stations_travelled, balance_after_sen, created_at
                ) VALUES (?, ?, 'FARE', ?, NULL, ?, ?, ?, ?, ?)
                """,
                (
                    transaction_id,
                    tag_uid,
                    fare_sen,
                    origin_code,
                    destination_code,
                    stations_travelled,
                    new_balance_sen,
                    created_at,
                ),
            )
            tx_row = conn.execute(
                "SELECT * FROM transactions WHERE transaction_id = ?",
                (transaction_id,),
            ).fetchone()
            conn.execute("COMMIT")
            return jsonify({
                "duplicate": False,
                "tag_uid": card["tag_uid"],
                "card_number": card["card_number"],
                "balance_sen": new_balance_sen,
                "demo_fare_note": "demo fare, not official",
                "transaction": _serialize_transaction(tx_row, name_by_code),
            }), 200
        except Exception:
            if conn.in_transaction:
                conn.execute("ROLLBACK")
            raise
        finally:
            conn.close()

    @app.get("/cards/<tag_uid>/history")
    def get_history(tag_uid: str) -> tuple[Any, int]:
        normalized = _normalize_uid(tag_uid)
        conn = _connect(resolved_db_path)
        try:
            card = conn.execute(
                "SELECT tag_uid, card_number, balance_sen FROM cards WHERE tag_uid = ?",
                (normalized,),
            ).fetchone()
            if card is None:
                return jsonify({"error": "Unknown card. Please register this tag first."}), 404

            rows = conn.execute(
                "SELECT * FROM transactions WHERE tag_uid = ? ORDER BY rowid DESC",
                (normalized,),
            ).fetchall()
            return jsonify({
                "tag_uid": card["tag_uid"],
                "card_number": card["card_number"],
                "balance_sen": card["balance_sen"],
                "transactions": [_serialize_transaction(r, name_by_code) for r in rows],
            }), 200
        finally:
            conn.close()

    return app


if __name__ == "__main__":
    host = os.environ.get("PY_WALLET_HOST", "0.0.0.0")
    port = int(os.environ.get("PY_WALLET_PORT", "5000"))
    flask_app = create_app()
    flask_app.run(host=host, port=port, debug=True)
