#!/bin/sh
echo "Attempting to start RJAVA..."
curl -X POST http://localhost:9012/services/v2/replicats/RJAVA/action \
  -u oggadmin:OggAdmin_1 \
  -H 'Content-Type: application/json' \
  -d '{"action":"start"}'
echo ""
echo "Waiting 8 seconds for RJAVA to initialize..."
sleep 8
echo "Checking RJAVA status..."
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/replicats/RJAVA/info/status
