#!/bin/sh
set -e
printf 'OggAdmin_1\n' | /u01/ogg/bin/adminclient -s http://localhost:9012 -u oggadmin -D Local -k -O /tmp/admin-info-extract.obey
