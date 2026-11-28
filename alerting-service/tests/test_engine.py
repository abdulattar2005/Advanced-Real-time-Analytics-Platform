import os

from engine import Engine, Rule, load_rules


class Clock:
    def __init__(self):
        self.t = 1000.0

    def __call__(self):
        return self.t


def make(rule, clock):
    return Engine([rule], clock=clock)


def test_fires_immediately_when_no_hold_time():
    clock = Clock()
    e = make(Rule("r", "cpu", "gt", 80), clock)
    assert e.evaluate("cpu", 70) == []
    alerts = e.evaluate("cpu", 90)
    assert len(alerts) == 1 and alerts[0]["ruleId"] == "r" and alerts[0]["value"] == 90


def test_ignores_other_metrics():
    e = make(Rule("r", "cpu", "gt", 80), Clock())
    assert e.evaluate("memory", 99) == []


def test_requires_condition_to_hold_for_duration():
    clock = Clock()
    e = make(Rule("r", "cpu", "gt", 80, for_seconds=5), clock)
    assert e.evaluate("cpu", 90) == []
    clock.t += 3
    assert e.evaluate("cpu", 91) == []
    clock.t += 3
    assert len(e.evaluate("cpu", 92)) == 1


def test_recovery_resets_hold_timer():
    clock = Clock()
    e = make(Rule("r", "cpu", "gt", 80, for_seconds=5), clock)
    e.evaluate("cpu", 90)
    clock.t += 4
    e.evaluate("cpu", 50)  # recovered
    clock.t += 4
    assert e.evaluate("cpu", 90) == []  # timer restarted


def test_cooldown_suppresses_repeats():
    clock = Clock()
    e = make(Rule("r", "cpu", "gt", 80, cooldown_seconds=60), clock)
    assert len(e.evaluate("cpu", 90)) == 1
    clock.t += 30
    assert e.evaluate("cpu", 95) == []
    clock.t += 31
    assert len(e.evaluate("cpu", 95)) == 1


def test_less_than_operator():
    e = make(Rule("r", "rps", "lt", 100), Clock())
    assert len(e.evaluate("rps", 20)) == 1


def test_bundled_rules_file_loads():
    rules = load_rules(os.path.join(os.path.dirname(__file__), "..", "rules.yml"))
    assert len(rules) >= 4 and all(r.operator in ("gt", "lt") for r in rules)
