"""Pytest tests for PY NFC Wallet Flask + SQLite backend."""

from __future__ import annotations

import pytest

from app import calculate_fare_sen, create_app, load_stations


@pytest.fixture()
def client(tmp_path):
    db_file = tmp_path / "test_wallet.db"
    app = create_app(db_path=db_file)
    app.config["TESTING"] = True
    return app.test_client()


def test_stations_count_and_gaps_excluded(client):
    stations, _, _ = load_stations()
    assert len(stations) == 36
    codes = [s["code"] for s in stations]
    for gap_code in ("PY02", "PY25", "PY26", "PY30", "PY35"):
        assert gap_code not in codes
    assert codes[0] == "PY01"
    assert codes[-1] == "PY41"

    resp = client.get("/stations")
    assert resp.status_code == 200
    assert len(resp.get_json()["stations"]) == 36


def test_fare_formula_uses_list_position_and_caps_at_600_sen():
    _, index_by_code, _ = load_stations()

    # Across code gap PY01 (idx 0) -> PY03 (idx 1) is 1 station, not 2.
    fare, count = calculate_fare_sen("PY01", "PY03", index_by_code)
    assert count == 1
    assert fare == 135  # 120 + 15 * 1

    # Across code gap PY24 -> PY27 is also 1 station.
    fare_gap, count_gap = calculate_fare_sen("PY24", "PY27", index_by_code)
    assert count_gap == 1
    assert fare_gap == 135

    # Full line PY01 -> PY41 = 35 stations, capped at RM6.00 (600 sen).
    fare_full, count_full = calculate_fare_sen("PY01", "PY41", index_by_code)
    assert count_full == 35
    assert fare_full == 600

    # Symmetric reverse direction.
    fare_rev, _ = calculate_fare_sen("PY41", "PY01", index_by_code)
    assert fare_rev == 600

    with pytest.raises(ValueError):
        calculate_fare_sen("PY17", "PY17", index_by_code)

    with pytest.raises(ValueError):
        calculate_fare_sen("PY02", "PY03", index_by_code)


def test_register_and_reject_duplicate(client):
    resp = client.post("/cards/register", json={"tag_uid": "04a1b2c3d4e5f6"})
    assert resp.status_code == 201
    data = resp.get_json()
    assert data["tag_uid"] == "04A1B2C3D4E5F6"
    assert data["balance_sen"] == 0
    assert data["card_number"].startswith("PY-")

    dup = client.post("/cards/register", json={"tag_uid": "04:A1:B2:C3:D4:E5:F6"})
    assert dup.status_code == 409


def test_topup_idempotency_and_validation(client):
    client.post("/cards/register", json={"tag_uid": "11223344"})

    # Negative or zero amounts rejected.
    assert client.post("/cards/topup", json={
        "tag_uid": "11223344",
        "station_code": "PY01",
        "amount_sen": -1000,
        "transaction_id": "tx-neg",
    }).status_code == 400
    assert client.post("/cards/topup", json={
        "tag_uid": "11223344",
        "station_code": "PY01",
        "amount_sen": 0,
        "transaction_id": "tx-zero",
    }).status_code == 400

    # Unknown station rejected.
    assert client.post("/cards/topup", json={
        "tag_uid": "11223344",
        "station_code": "PY02",
        "amount_sen": 1000,
        "transaction_id": "tx-gap",
    }).status_code == 400

    # Valid top up.
    first = client.post("/cards/topup", json={
        "tag_uid": "11223344",
        "station_code": "PY17",
        "amount_sen": 1000,
        "transaction_id": "tx-topup-1",
    })
    assert first.status_code == 200
    assert first.get_json()["duplicate"] is False
    assert first.get_json()["balance_sen"] == 1000

    # Safe retry with same transaction_id MUST NOT apply twice.
    retry = client.post("/cards/topup", json={
        "tag_uid": "11223344",
        "station_code": "PY17",
        "amount_sen": 1000,
        "transaction_id": "tx-topup-1",
    })
    assert retry.status_code == 200
    assert retry.get_json()["duplicate"] is True
    assert retry.get_json()["balance_sen"] == 1000

    # Confirm actual balance is still 1000 sen.
    bal = client.get("/cards/11223344/balance").get_json()
    assert bal["balance_sen"] == 1000


def test_deduct_server_side_fare_idempotency_and_insufficient_balance(client):
    client.post("/cards/register", json={"tag_uid": "AABBCCDD"})

    # Insufficient balance when card has 0 sen.
    insuff = client.post("/cards/deduct", json={
        "tag_uid": "AABBCCDD",
        "origin_code": "PY01",
        "destination_code": "PY03",
        "transaction_id": "tx-fare-insuff",
    })
    assert insuff.status_code == 409
    assert insuff.get_json()["required_sen"] == 135

    # Top up RM2.00 (200 sen) for testing.
    client.post("/cards/topup", json={
        "tag_uid": "AABBCCDD",
        "station_code": "PY01",
        "amount_sen": 200,
        "transaction_id": "tx-topup-small",
    })

    # Even if a client tries to send amount_sen=1, server computes 135 sen itself.
    first = client.post("/cards/deduct", json={
        "tag_uid": "AABBCCDD",
        "origin_code": "PY01",
        "destination_code": "PY03",
        "amount_sen": 1,
        "transaction_id": "tx-fare-1",
    })
    assert first.status_code == 200
    payload = first.get_json()
    assert payload["duplicate"] is False
    assert payload["transaction"]["amount_sen"] == 135
    assert payload["balance_sen"] == 65

    # Repeat the exact same request (simulating lost-connection retry).
    retry = client.post("/cards/deduct", json={
        "tag_uid": "AABBCCDD",
        "origin_code": "PY01",
        "destination_code": "PY03",
        "transaction_id": "tx-fare-1",
    })
    assert retry.status_code == 200
    assert retry.get_json()["duplicate"] is True
    assert retry.get_json()["balance_sen"] == 65

    # History has exactly 2 transactions (newest first).
    hist = client.get("/cards/AABBCCDD/history").get_json()
    assert len(hist["transactions"]) == 2
    assert hist["transactions"][0]["type"] == "FARE"
    assert hist["transactions"][1]["type"] == "TOP_UP"


def test_unknown_card_rejected(client):
    assert client.get("/cards/DEADBEEF/balance").status_code == 404
    assert client.get("/cards/DEADBEEF/history").status_code == 404
    assert client.post("/cards/topup", json={
        "tag_uid": "DEADBEEF",
        "station_code": "PY01",
        "amount_sen": 1000,
        "transaction_id": "tx-unknown",
    }).status_code == 404
    assert client.post("/cards/deduct", json={
        "tag_uid": "DEADBEEF",
        "origin_code": "PY01",
        "destination_code": "PY03",
        "transaction_id": "tx-unknown-fare",
    }).status_code == 404
