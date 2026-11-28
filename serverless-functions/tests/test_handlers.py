import json

import handlers


def test_aggregate_computes_stats():
    metrics = [{"name": "cpu", "value": v} for v in range(1, 101)] + [{"name": "bad"}, {"value": 1}]
    agg = handlers.aggregate(metrics)
    assert set(agg) == {"cpu"}
    assert agg["cpu"] == {"count": 100, "min": 1.0, "max": 100.0, "avg": 50.5, "p95": 95.0}


def test_http_handler_ok_and_bad_request():
    ok = handlers.aggregate_metrics({"body": json.dumps({"metrics": [{"name": "a", "value": 2}]})})
    assert ok["statusCode"] == 200 and json.loads(ok["body"])["aggregates"]["a"]["avg"] == 2.0
    assert handlers.aggregate_metrics({"body": "not json"})["statusCode"] == 400
    assert handlers.aggregate_metrics({"body": json.dumps({"metrics": "x"})})["statusCode"] == 400


def test_stream_event_normalises_and_drops_invalid():
    event = {"Records": [
        {"body": json.dumps({"name": "CPU Usage", "value": "42.5", "unit": "%"})},
        {"body": json.dumps({"name": "x", "value": "NaN"})},
        {"body": "garbage"},
    ]}
    out = handlers.process_stream_event(event)
    assert out["processed"] == 1 and out["dropped"] == 2
    assert out["records"][0]["name"] == "cpu_usage" and out["records"][0]["value"] == 42.5


def test_daily_report_without_bucket():
    report = handlers.daily_report({"metrics": [{"name": "a", "value": 1}, {"name": "a", "value": 3}]})
    assert report["aggregates"]["a"]["avg"] == 2.0
