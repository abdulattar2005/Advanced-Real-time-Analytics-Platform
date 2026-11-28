"""Rule engine: threshold rules with a hold duration ('for') and a cooldown, no I/O."""
from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime, timezone
from typing import Callable

import yaml


@dataclass
class Rule:
    id: str
    metric: str
    operator: str
    threshold: float
    severity: str = "warning"
    for_seconds: float = 0
    cooldown_seconds: float = 60


@dataclass
class _State:
    breach_since: float | None = None
    last_fired: float = field(default=-1e18)


def load_rules(path: str) -> list[Rule]:
    with open(path, encoding="utf-8") as fh:
        data = yaml.safe_load(fh)
    rules = [Rule(**r) for r in data["rules"]]
    for r in rules:
        if r.operator not in ("gt", "lt"):
            raise ValueError(f"rule {r.id}: operator must be gt or lt")
    return rules


class Engine:
    def __init__(self, rules: list[Rule], clock: Callable[[], float] | None = None) -> None:
        self.rules = rules
        self.state: dict[str, _State] = {r.id: _State() for r in rules}
        self.clock = clock or (lambda: datetime.now(timezone.utc).timestamp())

    @staticmethod
    def _breached(rule: Rule, value: float) -> bool:
        return value > rule.threshold if rule.operator == "gt" else value < rule.threshold

    def evaluate(self, name: str, value: float) -> list[dict]:
        """Feed one metric; returns the alerts (backend Alert format) that fire because of it."""
        now = self.clock()
        fired = []
        for rule in self.rules:
            if rule.metric != name:
                continue
            st = self.state[rule.id]
            if not self._breached(rule, value):
                st.breach_since = None
                continue
            if st.breach_since is None:
                st.breach_since = now
            held = now - st.breach_since
            if held >= rule.for_seconds and now - st.last_fired >= rule.cooldown_seconds:
                st.last_fired = now
                comparator = "above" if rule.operator == "gt" else "below"
                fired.append({
                    "ruleId": rule.id,
                    "metricName": name,
                    "severity": rule.severity,
                    "message": f"{name} is {value} ({comparator} threshold {rule.threshold})",
                    "value": value,
                    "threshold": rule.threshold,
                })
        return fired
