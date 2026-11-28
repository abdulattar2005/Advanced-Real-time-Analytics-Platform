import os

KAFKA_BOOTSTRAP = os.getenv("KAFKA_BOOTSTRAP", "localhost:9092")
POSTGRES_DSN = os.getenv("POSTGRES_DSN", "dbname=analytics user=analytics password=analytics host=localhost port=5432")
MONGODB_URI = os.getenv("MONGODB_URI", "mongodb://localhost:27017")
MONGODB_DB = os.getenv("MONGODB_DB", "analytics")
BACKEND_URL = os.getenv("BACKEND_URL", "http://localhost:8080")
SERVICE_USER = os.getenv("SERVICE_USER", "service")
SERVICE_PASSWORD = os.getenv("SERVICE_PASSWORD", "service123")
IOT_WINDOW_SECONDS = float(os.getenv("IOT_WINDOW_SECONDS", "5"))

TOPIC_TRANSACTIONS = "business.transactions"
TOPIC_USER_EVENTS = "user.events"
TOPIC_IOT = "iot.sensors"
