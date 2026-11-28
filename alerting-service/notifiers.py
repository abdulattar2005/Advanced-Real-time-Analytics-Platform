"""Notification channels. Each channel is optional and enabled through environment variables."""
from __future__ import annotations

import logging
import os
import smtplib
from email.message import EmailMessage

import requests

log = logging.getLogger(__name__)


def log_channel(alert: dict) -> None:
    log.warning("ALERT [%s] %s", alert["severity"].upper(), alert["message"])


def webhook_channel(alert: dict) -> None:
    """Slack / Teams / Discord compatible incoming webhook."""
    url = os.getenv("ALERT_WEBHOOK_URL")
    if not url:
        return
    requests.post(url, json={"text": f"[{alert['severity'].upper()}] {alert['message']}"}, timeout=5)


def email_channel(alert: dict) -> None:
    host, to = os.getenv("SMTP_HOST"), os.getenv("ALERT_EMAIL_TO")
    if not host or not to:
        return
    msg = EmailMessage()
    msg["Subject"] = f"[{alert['severity'].upper()}] {alert['ruleId']}"
    msg["From"] = os.getenv("SMTP_FROM", "alerts@analytics.local")
    msg["To"] = to
    msg.set_content(alert["message"])
    with smtplib.SMTP(host, int(os.getenv("SMTP_PORT", "587")), timeout=10) as smtp:
        if os.getenv("SMTP_USER"):
            smtp.starttls()
            smtp.login(os.environ["SMTP_USER"], os.environ.get("SMTP_PASSWORD", ""))
        smtp.send_message(msg)


def expo_push_channel(alert: dict) -> None:
    """Push notification to the React Native app through Expo's push service."""
    tokens = [t for t in os.getenv("EXPO_PUSH_TOKENS", "").split(",") if t.strip()]
    if not tokens:
        return
    requests.post("https://exp.host/--/api/v2/push/send", timeout=5, json=[
        {"to": t.strip(), "title": f"{alert['severity'].upper()}: {alert['metricName']}", "body": alert["message"]}
        for t in tokens])


CHANNELS = [log_channel, webhook_channel, email_channel, expo_push_channel]


def notify(alert: dict) -> None:
    for channel in CHANNELS:
        try:
            channel(alert)
        except Exception as exc:  # one failing channel must never block the others
            log.error("channel %s failed: %s", channel.__name__, exc)
