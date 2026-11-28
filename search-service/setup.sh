#!/bin/sh
# Installs the index template (synonym analyzer + mappings). Run once after Elasticsearch is up:
#   ES_URL=http://localhost:9200 ./setup.sh
set -e
ES_URL="${ES_URL:-http://localhost:9200}"
DIR="$(cd "$(dirname "$0")" && pwd)"

echo "Waiting for Elasticsearch at $ES_URL ..."
until curl -s "$ES_URL/_cluster/health" >/dev/null; do sleep 2; done

curl -s -X PUT "$ES_URL/_index_template/metrics-template" -H 'Content-Type: application/json' -d @"$DIR/index-template.json"; echo
echo "Template installed. The backend creates the 'metrics' index on startup using it."
