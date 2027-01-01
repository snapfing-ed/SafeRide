#!/usr/bin/env bash
# Usage: API_KEY=... RIDER_EMAIL=... RIDER_PASSWORD=... bash test_fleet.sh
B=${BASE:-http://localhost:8080}/api/v1
call() { curl -s -w "  [%{http_code}]\n" -X "$1" "$B$2" -H "Content-Type: application/json" -H "X-Api-Key: $API_KEY" -H "Authorization: Bearer $3" ${4:+-d "$4"}; }
token() { grep -o '"accessToken":"[^"]*' | cut -d'"' -f4; }
first_id() { grep -o '"id":"[^"]*' | head -1 | cut -d'"' -f4; }

O=$(curl -s "$B/auth/register" -H "Content-Type: application/json" -H "X-Api-Key: $API_KEY" \
  -d "{\"firstName\":\"Fleet\",\"lastName\":\"Test\",\"email\":\"fleet$(date +%s)@test.com\",\"password\":\"Ft$(date +%s)x9\",\"role\":\"FLEET_OWNER\"}" | token)
R=$(curl -s "$B/auth/login" -H "Content-Type: application/json" -H "X-Api-Key: $API_KEY" \
  -d "{\"email\":\"$RIDER_EMAIL\",\"password\":\"$RIDER_PASSWORD\"}" | token)
[ -n "$O" ] && [ -n "$R" ] || { echo "Could not get tokens"; exit 1; }

echo "invite (200)";            call POST /fleet/riders "$O" "{\"email\":\"$RIDER_EMAIL\"}"
echo "rider blocked (403)";     call GET /fleet/riders "$R"
INV=$(call GET /rider/fleet "$R" | first_id)
echo "accept (200)";            call POST /rider/fleet/$INV/accept "$R"
RID=$(call GET /fleet/riders "$O" | first_id)
echo "add vehicle (200)";       call POST /fleet/vehicles "$O" "{\"plateNumber\":\"T$(date +%s)\",\"make\":\"Honda\",\"model\":\"Boxer\"}"
VID=$(call GET /fleet/vehicles "$O" | first_id)
echo "assign (200)";            call PUT /fleet/vehicles/$VID/rider "$O" "{\"riderId\":\"$RID\"}"
echo "remittance (200)";        call POST /fleet/transactions "$O" "{\"riderId\":\"$RID\",\"type\":\"REMITTANCE\",\"amount\":150}"
echo "negative amount (400)";   call POST /fleet/transactions "$O" '{"type":"EXPENSE","amount":-5}'
echo "ledger";                  call GET /fleet/transactions "$O"
echo "rider leaves (200)";      call DELETE /rider/fleet/$INV "$R"
echo "vehicle unassigned";      call GET /fleet/vehicles "$O"
