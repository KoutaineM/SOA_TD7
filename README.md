# E-commerce microservices (Spring Boot 3 / Spring Cloud 2023)

| Module            | Port | Rôle                                                              |
|-------------------|------|-------------------------------------------------------------------|
| config-server     | 8888 | Configuration centralisée (`src/main/resources/config/*.yml`)     |
| discovery-server  | 8761 | Eureka : registre et découverte des services                      |
| customer-service  | 8081 | Clients (base `customerdb`)                                       |
| order-service     | 8082 | Commandes (base `orderdb`)                                        |
| inventory-service | 8083 | Stock et commandes en attente (base `inventorydb`)                |
| api-gateway       | 8080 | Point d'entrée unique, sert aussi le front                        |

## Lancer

Prérequis : un JDK 21 ou plus récent et Maven dans le PATH.

- Windows : double-cliquer sur `start.bat`
- Linux, macOS, Git Bash : `./start.sh`

Le script compile le projet si un jar manque, démarre les services dans l'ordre
(config, Eureka, les trois services métier, gateway) en attendant que chacun réponde,
puis ouvre http://localhost:8080. Les journaux sont dans `logs/`.

Après une modification du code : `stop.bat`, puis `start.bat rebuild`.

## Arrêter proprement

- Windows : `stop.bat`
- Linux, macOS, Git Bash : `./stop.sh`

Le script appelle `POST /actuator/shutdown` sur chaque service, dans l'ordre inverse du
démarrage. Chaque service termine ses requêtes en cours (`server.shutdown: graceful`) et se
désenregistre d'Eureka. Depuis Eclipse : carré rouge de la console, gateway en premier.

L'endpoint `shutdown` est ouvert pour le confort en développement. Il ne doit pas être exposé
sans sécurité en production.

## Le front

http://localhost:8080 (fichier `api-gateway/src/main/resources/static/index.html`).

- Vue d'ensemble : schéma de l'architecture, test de chaque service, contenu du registre Eureka,
  scénario guidé.
- Clients, Stock, Commandes : les opérations de chaque service.
- Journal des appels : chaque requête HTTP, le service qui la traite, et les appels entre
  services qu'elle déclenche.

## Scénario de test (via la gateway, port 8080)

Le bouton « Lancer le scénario » du front enchaîne ces étapes :

1. `POST /customers`          `{"name":"Alice","email":"alice@insa.fr","address":"Toulouse"}`
2. `POST /inventory/articles` `{"name":"Clavier","price":29.9,"quantity":2}`
3. `POST /orders`             `{"customerId":1,"lines":[{"articleId":1,"quantity":5}]}` → `PENDING_RESTOCK`
4. `GET  /inventory/backorders`, `GET /orders/pending`
5. `PUT  /inventory/articles/1` `{"name":"Clavier","price":29.9,"quantity":10}` → la commande passe à `RESERVED`
6. `GET  /orders/1`

## En cas de souci

- Un service en rouge juste après le démarrage : attendre quelques secondes, Eureka propage le registre.
- Port déjà occupé (8080, 8081, 8082, 8083, 8761, 8888) : lancer `stop.bat` ou fermer l'application qui l'utilise.
- Échec de `start.bat rebuild` : l'application tourne encore et verrouille les jars, lancer `stop.bat` d'abord.
