#!/usr/bin/env bash
# Lance toute l'application dans l'ordre. Usage : ./start.sh [rebuild]
set -u
cd "$(dirname "$0")"
MODULES="config-server discovery-server customer-service inventory-service order-service api-gateway"

need_build=0
[ "${1:-}" = "rebuild" ] && need_build=1
for m in $MODULES; do [ -f "$m/target/$m-1.0.0.jar" ] || need_build=1; done
if [ "$need_build" = 1 ]; then
  echo "Compilation du projet..."
  mvn -q clean package -DskipTests || { echo "[ERREUR] La compilation a echoue."; exit 1; }
fi

mkdir -p logs
up() { curl -s -o /dev/null --max-time 2 "http://127.0.0.1:$1/actuator/health"; }
launch() {  # module port
  if up "$2"; then echo "  $1 tourne deja sur le port $2"; return; fi
  nohup java -jar "$1/target/$1-1.0.0.jar" > "logs/$1.log" 2>&1 &
}
wait_for() {  # module port
  for _ in $(seq 90); do
    if up "$2"; then echo "  [OK] $1 sur le port $2"; return 0; fi
    sleep 2
  done
  echo "  [ERREUR] $1 ne repond pas. Voir logs/$1.log"; exit 1
}

echo "Demarrage des services, les journaux sont dans le dossier logs"
launch config-server 8888;    wait_for config-server 8888
launch discovery-server 8761; wait_for discovery-server 8761
launch customer-service 8081; launch inventory-service 8083; launch order-service 8082
wait_for customer-service 8081; wait_for inventory-service 8083; wait_for order-service 8082
launch api-gateway 8080;      wait_for api-gateway 8080

echo "Attente de l'enregistrement des services dans Eureka..."
for _ in $(seq 60); do
  ok=1
  for p in customers inventory/articles orders; do
    curl -s -f -o /dev/null --max-time 3 "http://127.0.0.1:8080/$p" || ok=0
  done
  [ "$ok" = 1 ] && break
  sleep 2
done
echo
echo "Pret : http://localhost:8080"
echo "Pour arreter proprement : ./stop.sh"
