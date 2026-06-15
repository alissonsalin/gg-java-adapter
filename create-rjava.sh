#!/bin/sh
echo "Creating RJAVA replicat..."
curl -s -u oggadmin:OggAdmin_1 -X POST http://localhost:9012/services/v2/replicats/RJAVA \
  -H 'Content-Type: application/json' \
  -d '{
    "source": {
      "type": "trail",
      "name": "hy",
      "path": "/u02/shared"
    },
    "target": {
      "type": "formatterAdapter"
    }
  }'
echo ""
sleep 3
echo "Checking RJAVA status..."
curl -s -u oggadmin:OggAdmin_1 http://localhost:9012/services/v2/replicats/RJAVA/info/status
