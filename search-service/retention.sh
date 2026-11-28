#!/bin/sh
# Deletes metrics older than RETENTION (default 7d). Run daily from cron / a Kubernetes CronJob.
# (The MongoDB history already expires by itself through a TTL index.)
ES_URL="${ES_URL:-http://localhost:9200}"
RETENTION="${RETENTION:-7d}"
curl -s -X POST "$ES_URL/metrics/_delete_by_query?conflicts=proceed" -H 'Content-Type: application/json' \
  -d "{\"query\":{\"range\":{\"timestamp\":{\"lt\":\"now-$RETENTION\"}}}}"; echo
