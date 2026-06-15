#!/bin/sh
# Restart capture
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/extracts/EXTCAP/action \
  -H 'Content-Type: application/json' \
  -d '{"action":"restart"}' > /dev/null
echo "Restarted EXTCAP"
sleep 5

# Check capture status
echo "EXTCAP Status:"
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/extracts/EXTCAP/info/status | grep -o '"status":"[^"]*"'
