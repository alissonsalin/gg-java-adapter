#!/bin/sh
echo "Starting EXTCAP..."
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/extracts/EXTCAP/action \
  -H 'Content-Type: application/json' \
  -d '{"action":"start"}'
echo ""
sleep 3
echo "EXTCAP status:"
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/extracts/EXTCAP/info/status

echo ""
echo "Starting RJAVA..."
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/replicats/RJAVA/action \
  -H 'Content-Type: application/json' \
  -d '{"action":"start"}'
echo ""
sleep 3
echo "RJAVA status:"
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/replicats/RJAVA/info/status
