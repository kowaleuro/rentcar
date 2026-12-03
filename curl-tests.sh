#!/usr/bin/env bash
# Manual API checks. Start the app first (./mvnw spring-boot:run), then run: ./curl-tests.sh
# The H2 database is rebuilt on every start, so restart the app before re-running.
# Dates are far in the future because the app uses the real clock.

BASE=${BASE:-http://localhost:8080/api}

call() {
  local title=$1 expected=$2; shift 2
  echo "=== $title (expect $expected)"
  curl -s -w '\n--> HTTP %{http_code}\n\n' "$@"
}

post() { # title expected json
  call "$1" "$2" -X POST "$BASE/reserve" -H 'Content-Type: application/json' -d "$3"
}

get() { # title expected query
  call "$1" "$2" "$BASE/cars/available?$3"
}

# --- Availability and capacity (SUV = 2) ---
get  "1. All SUVs free"                    "200, 2 cars" "type=SUV&startTime=2027-03-01T10:00:00&days=5"
post "2. First SUV"                        "201" '{"customerId":1,"type":"SUV","startTime":"2027-03-01T10:00:00","days":5}'
post "3. Second SUV, same period"          "201, other carId" '{"customerId":2,"type":"SUV","startTime":"2027-03-01T10:00:00","days":5}'
post "4. Third SUV, overlapping"           "409" '{"customerId":1,"type":"SUV","startTime":"2027-03-03T10:00:00","days":2}'
get  "5. SUVs inside the booked period"    "200, 0 cars" "type=SUV&startTime=2027-03-02T10:00:00&days=1"

# --- Overlap rules (VAN = 1) ---
post "6. Van 1-4 April"                    "201" '{"customerId":1,"type":"VAN","startTime":"2027-04-01T10:00:00","days":3}'
post "7. Van back-to-back from 4 April"    "201, same carId" '{"customerId":2,"type":"VAN","startTime":"2027-04-04T10:00:00","days":2}'
post "8. Van starting before, ending inside" "409" '{"customerId":2,"type":"VAN","startTime":"2027-03-31T10:00:00","days":2}'

# --- Errors ---
post "9. Unknown customer"                 "404" '{"customerId":99,"type":"SEDAN","startTime":"2027-05-01T10:00:00","days":3}'
post "10. Start in the past"               "400" '{"customerId":1,"type":"SEDAN","startTime":"2020-01-01T10:00:00","days":3}'
post "11. days = 0"                        "400" '{"customerId":1,"type":"SEDAN","startTime":"2027-05-01T10:00:00","days":0}'
post "12. Missing type"                    "400" '{"customerId":1,"startTime":"2027-05-01T10:00:00","days":3}'
post "13. Unknown car type"                "400" '{"customerId":1,"type":"TRUCK","startTime":"2027-05-01T10:00:00","days":3}'
get  "14. GET with unknown car type"       "400" "type=TRUCK&startTime=2027-03-01T10:00:00&days=5"
get  "15. GET with days = 0"               "400" "type=SEDAN&startTime=2027-03-01T10:00:00&days=0"
get  "16. GET without startTime"           "400" "type=SEDAN&days=5"
