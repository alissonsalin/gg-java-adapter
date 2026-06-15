#!/bin/sh
echo "=== Creating EXTCAP Extract ==="
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/extracts \
  -H 'Content-Type: application/json' \
  -d '{}'
echo ""
sleep 2

echo "=== Creating RJAVA Replicat ==="
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/replicats \
  -H 'Content-Type: application/json' \
  -d '{}'
echo ""
sleep 2

echo "=== Starting EXTCAP ==="
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/extracts/EXTCAP/action \
  -H 'Content-Type: application/json' \
  -d '{"action":"start"}'
echo ""
sleep 3

echo "=== Starting RJAVA ==="
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/replicats/RJAVA/action \
  -H 'Content-Type: application/json' \
  -d '{"action":"start"}'
echo ""
sleep 3

echo "=== EXTCAP Status ==="
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/extracts/EXTCAP/info/status

echo ""
echo "=== RJAVA Status ==="
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/replicats/RJAVA/info/status
