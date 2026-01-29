#!/bin/bash
# Force rebuild and redeploy - ensures NiFi picks up processor changes
set -e
cd "$(dirname "$0")"

echo "=== Force clean (remove target) ==="
rm -rf target

echo "=== Rebuild NAR (no cache) ==="
mvn clean package -U -DskipTests=false

echo "=== NAR built: target/pdf-to-bytearray-processor-1.0.nar ==="
ls -la target/*.nar 2>/dev/null || true

echo ""
echo "=== Restart NiFi to load new NAR ==="
docker compose restart

echo ""
echo "Done. In NiFi UI: stop any flow using the processor, then refresh the processor list"
echo "or remove and re-add the processor to the canvas to use the updated version."
