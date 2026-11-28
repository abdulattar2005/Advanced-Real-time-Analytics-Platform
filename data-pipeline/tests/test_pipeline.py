import json
import threading
import urllib.request
from http.server import HTTPServer

from external_api.server import Handler
from generators import make_iot_reading, make_transaction, make_user_event
from transforms import aggregate_iot, validate_transaction, validate_user_event


def test_generated_transactions_pass_validation():
    for _ in range(200):
        assert validate_transaction(make_transaction()) is not None


def test_invalid_transactions_are_dropped():
    good = make_transaction()
    assert validate_transaction({**good, "amount": -5}) is None
    assert validate_transaction({**good, "status": "WEIRD"}) is None
    assert validate_transaction({"amount": 3}) is None
    assert validate_transaction({**good, "amount": "abc"}) is None


def test_user_event_validation():
    assert validate_user_event(make_user_event()) is not None
    assert validate_user_event({"type": "click"}) is None


def test_iot_aggregation():
    readings = [make_iot_reading() for _ in range(50)] + [{"device_id": "x", "temperature": None, "vibration": 1}]
    metrics = {m["name"]: m for m in aggregate_iot(readings)}
    assert set(metrics) == {"iot_temperature_avg", "iot_vibration_max", "iot_active_devices"}
    assert 0 < metrics["iot_active_devices"]["value"] <= 8
    assert aggregate_iot([]) == []


def test_external_api_contract():
    server = HTTPServer(("127.0.0.1", 0), Handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    port = server.server_address[1]
    data = json.load(urllib.request.urlopen(f"http://127.0.0.1:{port}/external/metrics"))
    server.shutdown()
    assert {"name", "description", "value", "unit", "tags"} <= set(data[0])
