#!/usr/bin/env bash
# Arret propre : POST /actuator/shutdown sur chaque service, dans l'ordre inverse du demarrage.
cd "$(dirname "$0")"
stop() {  # module port
  if ! curl -s -o /dev/null --max-time 5 -X POST "http://127.0.0.1:$2/actuator/shutdown"; then
    echo "  $1 est deja arrete"; return
  fi
  for _ in $(seq 30); do
    if ! curl -s -o /dev/null --max-time 2 "http://127.0.0.1:$2/actuator/health"; then
      echo "  [OK] $1 arrete"; return
    fi
    sleep 1
  done
  echo "  [ATTENTION] $1 repond encore sur le port $2"
}
echo "Arret des services..."
stop api-gateway 8080
stop order-service 8082
stop inventory-service 8083
stop customer-service 8081
stop discovery-server 8761
stop config-server 8888
echo "Termine."
