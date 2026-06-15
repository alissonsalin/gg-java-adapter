#!/bin/sh
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/replicats/RJAVA/action \
  -H 'Content-Type: application/json' \
  -d '{"action":"restart"}'
echo ""
sleep 10
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/replicats/RJAVA/info/status | grep -o '"status":"[^"]*"'
