# Examen blanc - Systèmes distribués

Système de gestion de commandes en micro-services, basé sur **Event Sourcing** et **CQRS** avec Axon Framework,
Spring Cloud, MySQL, Axon Server et Kafka.

Trois micro-services métier, chacun découpé en une partie **Commande** et une partie **Query** :

| Service | Port | Rôle |
|---|---|---|
| Customer-Service | 8081 | Gestion des clients |
| Inventory-Service | 8082 | Gestion des produits et catégories |
| Order-Service | 8083 | Gestion des commandes et lignes de commande |

Services techniques :

| Service | Port | Rôle |
|---|---|---|
| Config-Service | 8888 | Configuration centralisée des services |
| Discovery-Service (Eureka) | 8761 | Annuaire des services |
| Gateway-Service | 8080 | Point d'entrée unique de l'application |
| Analytics-Service | 8084 | Analyse en temps réel des commandes (Kafka Streams) |

Infrastructure Docker : Axon Server (8024 / 8124), MySQL (3306), phpMyAdmin (8090), Kafka (9092), Kafka UI (8095).

## Q1 - Architecture technique

![architecture](docs/img/architecture.png)

## Q2 - Diagramme de classes global

![classes](docs/img/classes.png)

## Q3 - Déploiement d'Axon Server

Axon Server joue deux rôles : **Event Store** (il stocke les événements) et **bus** qui route les commandes,
les événements et les requêtes entre les parties Commande et Query des services.

Il est lancé avec Docker (`docker-compose.yml`) :

```
docker compose up -d
```

| Port | Usage |
|---|---|
| 8024 | Console web : http://localhost:8024 |
| 8124 | gRPC, utilisé par les micro-services |

La version est épinglée (`2024.2.24`) : les versions récentes d'Axon Server demandent un enregistrement
(essai limité à 12 h), ce qui n'est pas adapté à un projet de TP.

![Console Axon Server](docs/img/01-axon-server.png)

## Q4 - Customer-Service

Un client est défini par son `id`, son `nom`, son `adresse`, son `email` et son `telephone`.

### CQRS et Event Sourcing

Le code est séparé en deux parties indépendantes :

```
customer-service/src/main/java/ma/uca/orders/customer/
├── command/            partie COMMANDE
│   ├── commands/       CreateCustomerCommand, UpdateCustomerCommand, DeleteCustomerCommand
│   ├── aggregate/      CustomerAggregate (@CommandHandler decide, @EventSourcingHandler fait evoluer l'etat)
│   └── controllers/    CustomerCommandController  ->  /api/customers/commands/...
├── events/             CustomerCreatedEvent, CustomerUpdatedEvent, CustomerDeletedEvent
└── query/              partie QUERY
    ├── entities/       CustomerEntity (JPA, table `customers`)
    ├── handlers/       CustomerProjection (@EventHandler met a jour MySQL, @QueryHandler repond aux requetes)
    └── controllers/    CustomerQueryController    ->  /api/customers/queries/...
```

- **Partie Commande** : le controller envoie une commande au `CommandGateway`. L'agrégat la valide et émet un
  événement, stocké dans l'Event Store (Axon Server). L'état de l'agrégat n'est jamais stocké : il est reconstruit
  en rejouant ses événements.
- **Partie Query** : la projection écoute les événements et met à jour la base MySQL `customer_db`. Les lectures
  passent par le `QueryGateway` et lisent cette base. La base de lecture est mise à jour de façon asynchrone
  (cohérence à terme).

### API

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/api/customers/commands/create` | Créer un client (retourne son `id`) |
| PUT | `/api/customers/commands/update/{id}` | Modifier un client |
| DELETE | `/api/customers/commands/delete/{id}` | Supprimer un client |
| GET | `/api/customers/queries/all` | Lister les clients |
| GET | `/api/customers/queries/{id}` | Retrouver un client |

Corps JSON pour créer ou modifier : `nom` et `email` sont obligatoires (l'email doit être valide).

### Lancer et tester

```
docker compose up -d                                  # Axon Server, MySQL, phpMyAdmin
mvn -pl customer-service spring-boot:run
```

phpMyAdmin : http://localhost:8090 (base `customer_db`).

Tests unitaires de l'agrégat (given / when / then) :

```
mvn -pl customer-service test
```

Scénario (PowerShell) :

```powershell
$b = "http://localhost:8081/api/customers"

# creer un client
$c = Invoke-RestMethod -Method Post -Uri "$b/commands/create" -ContentType application/json `
     -Body '{"nom":"Layla","adresse":"Casablanca","email":"layla@mail.com","telephone":"0600000000"}'

# lister, puis modifier
Invoke-RestMethod -Uri "$b/queries/all"
Invoke-RestMethod -Method Put -Uri "$b/commands/update/$($c.id)" -ContentType application/json `
     -Body '{"nom":"Layla B.","adresse":"Rabat","email":"layla@mail.com","telephone":"0611111111"}'
Invoke-RestMethod -Uri "$b/queries/$($c.id)"
```

### Captures

Scénario exécuté : création de 3 clients (Karim, Layla, Sara) puis modification de Karim et de Layla,
soit 3 événements `CustomerCreatedEvent` et 2 événements `CustomerUpdatedEvent`.

**Axon Server - Overview** : `customer-service` est connecté au contexte `default`.

![Axon Server - application connectée](docs/img/02-axon-customer-connecte.png)

**Axon Server - Search** : les 5 événements stockés dans l'Event Store (token 0 à 4), un par action effectuée.
L'état des clients n'est pas stocké : il se déduit de ces événements.

![Axon Server - événements](docs/img/03-axon-evenements.png)

**API - partie Query** : `GET /api/customers/queries/all` renvoie les 3 clients, avec l'état à jour
(Karim et Layla ont leur adresse modifiée).

![Test API](docs/img/04-test-api-customer.png)

**MySQL (phpMyAdmin)** : la table `customers` de `customer_db` contient la vue de lecture alimentée par la projection.

![phpMyAdmin](docs/img/05-phpmyadmin-customers.png)

## Q5 - Inventory-Service

Gère les **catégories** (`id`, `nom`, `description`) et les **produits** (`id`, `nom`, `prix`, `quantiteStock`,
`etat`, `categoryId`). Un produit a un état : `DISPONIBLE`, `RUPTURE`, `PRODUCTION` ou `ABANDON`.
Même architecture que Customer-Service (parties Commande et Query séparées), avec **deux agrégats**.

```
inventory-service/src/main/java/ma/uca/orders/inventory/
├── command/
│   ├── commands/       Create/Update/Delete Category, Create/Update/ChangeStatus/DecreaseStock/Delete Product
│   ├── aggregate/      CategoryAggregate, ProductAggregate (regles metier)
│   └── controllers/    CategoryCommandController, ProductCommandController
├── events/             CategoryCreated/Updated/Deleted, ProductCreated/Updated/StatusChanged/StockDecreased/Deleted
├── enums/              ProductStatus
├── query/
│   ├── entities/       CategoryEntity, ProductEntity (tables `categories` et `products`)
│   ├── handlers/       CategoryProjection, ProductProjection
│   └── controllers/    CategoryQueryController, ProductQueryController
└── ApiExceptionHandler.java   erreurs metier -> codes HTTP (404, 409)
```

### Règles métier (dans `ProductAggregate`)

- Un produit créé sans stock est en `RUPTURE`, sinon `DISPONIBLE` (sauf si un `etat` est fourni).
- On ne peut diminuer le stock que d'un produit `DISPONIBLE`, et pas au-delà du stock restant.
- Quand le stock tombe à 0, le produit passe automatiquement en `RUPTURE`.
- Réapprovisionner un produit en `RUPTURE` (modification du stock) le remet `DISPONIBLE`. Les états `PRODUCTION`
  et `ABANDON`, choisis à la main, sont conservés.
- Un produit doit appartenir à une catégorie existante (vérifiée par le `QueryGateway` avant la création).

La commande `DecreaseStockCommand` sera utilisée par Order-Service quand une commande est passée.

### API

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/api/categories/commands/create` | Créer une catégorie |
| PUT | `/api/categories/commands/update/{id}` | Modifier une catégorie |
| DELETE | `/api/categories/commands/delete/{id}` | Supprimer une catégorie |
| GET | `/api/categories/queries/all` | Lister les catégories |
| GET | `/api/categories/queries/{id}` | Retrouver une catégorie |
| POST | `/api/products/commands/create` | Créer un produit |
| PUT | `/api/products/commands/update/{id}` | Modifier un produit |
| PUT | `/api/products/commands/status/{id}` | Changer l'état d'un produit |
| PUT | `/api/products/commands/decrease-stock/{id}` | Diminuer le stock (`{"quantity": n}`) |
| DELETE | `/api/products/commands/delete/{id}` | Supprimer un produit |
| GET | `/api/products/queries/all` | Lister les produits (avec le nom de leur catégorie) |
| GET | `/api/products/queries/category/{categoryId}` | Produits d'une catégorie |
| GET | `/api/products/queries/{id}` | Retrouver un produit |

Codes d'erreur : `400` (données invalides ou catégorie inconnue), `404` (produit inexistant),
`409` (règle métier refusée, ex : stock insuffisant).

### Lancer et tester

```
docker compose up -d
mvn -pl inventory-service spring-boot:run
mvn -pl inventory-service test        # 11 tests unitaires des agregats
```

Scénario (PowerShell) :

```powershell
$b = "http://localhost:8082/api"

# une categorie, puis un produit dans cette categorie
$cat = Invoke-RestMethod -Method Post -Uri "$b/categories/commands/create" -ContentType application/json `
       -Body '{"nom":"Informatique","description":"Ordinateurs et ecrans"}'
$p = Invoke-RestMethod -Method Post -Uri "$b/products/commands/create" -ContentType application/json `
     -Body (@{ nom = "Laptop Pro 15"; prix = 8500; quantiteStock = 15; categoryId = $cat.id } | ConvertTo-Json)

# diminuer le stock de 3 : 15 -> 12
Invoke-RestMethod -Method Put -Uri "$b/products/commands/decrease-stock/$($p.id)" -ContentType application/json -Body '{"quantity":3}'
Invoke-RestMethod -Uri "$b/products/queries/$($p.id)"
```

### Captures

Scénario exécuté : 2 catégories (Informatique, Accessoires) et 5 produits. Le stock du laptop passe de 15 à 12, la
souris (stock 2) tombe à 0 et passe en `RUPTURE`, le prix du clavier est modifié, et le casque est en `PRODUCTION`.

**Axon Server - Overview** : `inventory-service` apparaît à côté de `customer-service`.

![Axon Server - inventory connecté](docs/img/06-axon-inventory-connecte.png)

**Axon Server - Search** : événements `CategoryCreatedEvent`, `ProductCreatedEvent`, `StockDecreasedEvent` et
`ProductUpdatedEvent`, un par action (les 5 premiers événements du Customer-Service sont sur la page suivante).

![Axon Server - événements inventory](docs/img/07-axon-evenements-inventory.png)

**API - catégories** :

![API catégories](docs/img/08-api-categories.png)

**API - produits** : le nom de la catégorie est résolu à la lecture ; les états `PRODUCTION` et `RUPTURE` sont visibles.

![API produits](docs/img/09-api-produits.png)

**Règles métier** : les requêtes refusées renvoient un code HTTP explicite et ne produisent aucun événement.

![Règles métier](docs/img/11-api-regles-metier.png)

**MySQL (phpMyAdmin)** : table `products` de `inventory_db`.

![phpMyAdmin products](docs/img/10-phpmyadmin-products.png)

## Q6 - Order-Service

Une commande est définie par son `id`, sa `dateCommande`, sa `dateLivraison`, son `adresseLivraison` et son `statut`
(`CREE`, `ACTIVEE`, `ABANDONNEE`, `EN_PREPARATION`, `EXPEDIEE`, `LIVREE`). Elle concerne un client et contient plusieurs
lignes de commande (`id`, `quantite`, `prixUnitaire`, `remise`), chacune concernant un produit.

### Comment Order-Service parle aux autres services

Order-Service ne possède ni les clients ni les produits (ils sont dans d'autres services, avec d'autres bases).
Il les référence par identifiant (`customerId`, `productId`) et les **interroge par le Query Bus d'Axon** avant
d'accepter une commande :

```
POST /api/orders/commands/create
        |
        v
OrderPlacementService ---- GetCustomerByIdQuery ---->  Customer-Service   le client existe ?
        |
        +---------------- GetProductByIdQuery  ---->   Inventory-Service  produit DISPONIBLE, stock suffisant, prix ?
        |
        v
CreateOrderCommand --> OrderAggregate --> OrderCreatedEvent --> Axon Server (Event Store)
```

Axon identifie une requête par le nom complet de sa classe : les requêtes et réponses échangées entre services sont
donc dans un petit module partagé, **`common-api`** (`GetCustomerByIdQuery`, `CustomerView`, `GetProductByIdQuery`,
`ProductView`). Customer-Service et Inventory-Service y répondent avec `CustomerContractQueryHandler` et
`ProductContractQueryHandler`.

Le client n'envoie jamais de prix : il est lu chez Inventory-Service et copié dans la ligne de commande. Une
modification de prix ultérieure ne change donc pas les commandes déjà passées. Le nom du client et celui des produits sont
aussi copiés dans la commande.

### CQRS et Event Sourcing

```
order-service/src/main/java/ma/uca/orders/order/
├── command/
│   ├── commands/       CreateOrderCommand, ChangeOrderStatusCommand
│   ├── aggregate/      OrderAggregate (cycle de vie des statuts)
│   ├── controllers/    OrderCommandController
│   └── OrderPlacementService.java   validation aupres des autres services (Query Bus)
├── events/             OrderCreatedEvent, OrderStatusChangedEvent, OrderLineData
├── enums/              OrderStatus
└── query/
    ├── entities/       OrderEntity, OrderLineEntity (tables `orders` et `order_lines`)
    ├── handlers/       OrderProjection
    └── controllers/    OrderQueryController
```

### Règles métier

- Le client doit exister, chaque produit doit exister, être `DISPONIBLE` et avoir un stock suffisant.
- Une commande contient au moins une ligne ; la quantité est positive ; la remise est un pourcentage de 0 à 100.
- La date de livraison est facultative (par défaut : dans 3 jours) et ne peut pas être dans le passé.
- Le total d'une ligne vaut `quantite x prixUnitaire x (1 - remise / 100)` ; le total de la commande est la somme des lignes.
- Cycle de vie du statut (`OrderAggregate`) :

```
CREE --> ACTIVEE --> EN_PREPARATION --> EXPEDIEE --> LIVREE
  |         |
  +---------+--> ABANDONNEE        (LIVREE et ABANDONNEE sont définitifs)
```

La baisse du stock après une commande est branchée à la Q8 : Order-Service publie ses commandes sur Kafka et
Inventory-Service les consomme pour envoyer `DecreaseStockCommand`.

### API

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/api/orders/commands/create` | Créer une commande (retourne son `id` et son `total`) |
| PUT | `/api/orders/commands/status/{id}` | Changer le statut (`{"statut": "ACTIVEE"}`) |
| GET | `/api/orders/queries/all` | Lister les commandes (les plus récentes d'abord) |
| GET | `/api/orders/queries/customer/{customerId}` | Commandes d'un client |
| GET | `/api/orders/queries/{id}` | Retrouver une commande |

Codes d'erreur : `400` (données invalides, client ou produit inconnu), `404` (commande inexistante),
`409` (produit indisponible, stock insuffisant, transition de statut interdite).

### Lancer et tester

Order-Service a besoin de Customer-Service et d'Inventory-Service. Après une mise à jour du code, il faut
**redémarrer les trois services** : les deux premiers doivent charger le nouveau contrat `common-api`.

```
docker compose up -d
mvn install -DskipTests                       # installe common-api, une seule fois
mvn -pl customer-service spring-boot:run
mvn -pl inventory-service spring-boot:run
mvn -pl order-service spring-boot:run
mvn -pl order-service test                    # 9 tests unitaires de l'agregat
```

Scénario (PowerShell), avec un client et un produit déjà créés aux étapes précédentes :

```powershell
$customerId = "..."   # id d'un client (GET http://localhost:8081/api/customers/queries/all)
$productId  = "..."   # id d'un produit (GET http://localhost:8082/api/products/queries/all)

$body = @{
  customerId = $customerId
  adresseLivraison = "12 rue Hassan II, Rabat"
  lines = @(@{ productId = $productId; quantite = 2; remise = 10 })
} | ConvertTo-Json -Depth 3

$o = Invoke-RestMethod -Method Post -Uri "http://localhost:8083/api/orders/commands/create" `
     -ContentType application/json -Body $body
$o        # id et total

# faire avancer la commande : CREE -> ACTIVEE -> EN_PREPARATION
Invoke-RestMethod -Method Put -Uri "http://localhost:8083/api/orders/commands/status/$($o.id)" `
     -ContentType application/json -Body '{"statut":"ACTIVEE"}'
Invoke-RestMethod -Method Put -Uri "http://localhost:8083/api/orders/commands/status/$($o.id)" `
     -ContentType application/json -Body '{"statut":"EN_PREPARATION"}'
Invoke-RestMethod -Uri "http://localhost:8083/api/orders/queries/$($o.id)"
```

### Captures

Scénario exécuté : une commande de Layla (1 laptop à 8500 + 2 claviers à 420 avec 10 % de remise = **9256**) amenée
jusqu'à `EN_PREPARATION`, et une commande de Karim (2 écrans à 2200 avec 5 % de remise = **4180**) au statut `ACTIVEE`.

**Axon Server - Overview** : les trois services métier sont connectés.

![Axon Server - order connecté](docs/img/12-axon-order-connecte.png)

**Axon Server - Search** : `OrderCreatedEvent` (2) et `OrderStatusChangedEvent` (3), à côté des événements de
l'inventaire.

![Axon Server - événements order](docs/img/13-axon-evenements-order.png)

**API - commandes** : les prix, les remises, les montants de ligne et le total sont calculés ; le nom du client est copié
dans la commande.

![API commandes](docs/img/14-api-commandes.png)

**Règles métier** : 9 requêtes refusées, avec un code HTTP et un message explicites. Aucune ne produit d'événement.

![Règles métier commandes](docs/img/15-api-regles-commandes.png)

**MySQL (phpMyAdmin)** : tables `orders` et `order_lines` de `order_db`.

![phpMyAdmin orders](docs/img/16-phpmyadmin-orders.png)
![phpMyAdmin order_lines](docs/img/17-phpmyadmin-order-lines.png)

## Q7 - Services techniques : Config, Eureka et Gateway

Trois services techniques complètent l'architecture. Ils ne contiennent aucune logique métier.

| Service | Port | Rôle |
|---|---|---|
| `config-service` | 8888 | **Spring Cloud Config Server** : fournit à chaque service sa configuration |
| `discovery-service` | 8761 | **Eureka Server** : annuaire où les services s'enregistrent |
| `gateway-service` | 8080 | **Spring Cloud Gateway** : point d'entrée unique, route vers les services |

```
  Client (frontend, Postman...)
        |
        v
  gateway-service :8080 ---- demande l'adresse de "customer-service" ---->  discovery-service :8761 (Eureka)
        |                                                                          ^
        | /api/customers/**  -> customer-service                                   | chaque service s'enregistre
        | /api/categories/** -> inventory-service                                  | au demarrage
        | /api/products/**   -> inventory-service                                  |
        | /api/orders/**     -> order-service  ---------------------------------- (customer, inventory, order)
        v
  Les services lisent leur configuration au demarrage dans config-service :8888
```

### Config Server

Au lieu d'avoir un `application.properties` complet dans chaque service, la configuration est centralisée dans
`config-service/src/main/resources/config/` :

| Fichier | Contenu |
|---|---|
| `application.properties` | Commun à tous : adresse d'Eureka, d'Axon Server, sérialisation Jackson |
| `customer-service.properties` | Port 8081, base `customer_db` |
| `inventory-service.properties` | Port 8082, base `inventory_db` |
| `order-service.properties` | Port 8083, base `order_db` |
| `gateway-service.properties` | Port 8080, **routes**, CORS pour le frontend Angular |

Chaque service ne garde en local que son nom et l'adresse du Config Server :

```properties
spring.application.name=customer-service
spring.config.import=configserver:${CONFIG_SERVER_URL:http://localhost:8888}
```

Si le Config Server n'est pas démarré, le service refuse de démarrer (comportement voulu : pas de configuration
partielle). On peut voir ce que le Config Server renvoie : `http://localhost:8888/customer-service/default`.

### Eureka

Chaque service (customer, inventory, order, gateway) s'enregistre auprès d'Eureka avec son nom
(`spring.application.name`). Le tableau de bord est sur `http://localhost:8761`.
Les échanges entre Order-Service et les autres services passent par le Query Bus d'Axon (Q6), pas par Eureka :
Eureka sert ici à la Gateway.

### Gateway

Les routes sont définies dans `gateway-service.properties`. La destination `lb://customer-service` signifie
« un des services enregistrés sous ce nom dans Eureka », avec répartition de charge s'il y en a plusieurs :

| Chemin | Service |
|---|---|
| `/api/customers/**` | customer-service |
| `/api/categories/**`, `/api/products/**` | inventory-service |
| `/api/orders/**` | order-service |
| `/api/analytics/**` | analytics-service (Q8) |

Le frontend n'a donc qu'une adresse à connaître : `http://localhost:8080`. La configuration CORS autorise
`http://localhost:4200` (Angular, Q9). La liste des routes est visible sur `http://localhost:8080/actuator/gateway/routes`.

### Ordre de démarrage

```
docker compose up -d                          # Axon Server, MySQL, phpMyAdmin
1. config-service        (8888)               # avant tout : les autres lisent leur configuration ici
2. discovery-service     (8761)
3. customer-service, inventory-service, order-service, analytics-service (8084)
4. gateway-service       (8080)               # en dernier
```

Avec Maven : `mvn install -DskipTests`, puis `mvn -pl <module> spring-boot:run` pour chaque service dans cet ordre.
Dans IntelliJ : lancer la classe `...Application` de chaque module dans le même ordre.
La Gateway met jusqu'à 30 secondes à voir un service qui vient de s'enregistrer (rafraîchissement du registre).

> **Dependances** : Eureka (Netflix) importe Guava 14.0.1, incompatible avec gRPC utilisé par le connecteur d'Axon
> Server (erreur `NoSuchMethodError ... Preconditions.checkArgument`). La version de Guava est donc fixée dans le
> `pom.xml` parent (`guava.version`).

### Captures

**Eureka** : les services enregistrés et `UP`. (Dans ce test, `customer-service` tourne sur le port 8091 car le 8081
était déjà occupé par une autre instance ; avec la configuration normale, il est sur le 8081.)

![Eureka](docs/img/18-eureka-services.png)

**Config Server** : la configuration servie à `customer-service` (fichier propre au service + fichier commun).

![Config Server](docs/img/19-config-server.png)

**Gateway - routes** : les 4 routes définies dans le Config Server.

![Routes de la Gateway](docs/img/20-gateway-routes.png)

**Appels via la Gateway** : les trois services répondent sur la même adresse (`localhost:8080`) ; une route inconnue
renvoie 404.

![Appels via la Gateway](docs/img/21-api-via-gateway.png)

## Q8 - Analytics temps réel avec Kafka Streams

Objectif : afficher, en temps réel, **le nombre et le total des commandes sur une fenêtre de 5 secondes**.
Pour cela, les commandes sont publiées sur **Kafka**, et un nouveau service, `analytics-service`, les analyse avec
**Kafka Streams**. La même publication permet aussi de faire baisser le stock des produits commandés.

```
                          topic Kafka "orders" (un message JSON par commande)
order-service  ----------------------------------------------------------+------------------------+
 (OrderCreatedEvent)                                                      |                        |
                                                                          v                        v
                                                          inventory-service                analytics-service
                                                          DecreaseStockCommand             Kafka Streams
                                                          (le stock baisse)                fenetres de 5 s : nombre + total
                                                                                                   |
                                                                       topic "orders-analytics" <--+--> SSE /api/analytics/stream
                                                                                                         tableau de bord
```

### Kafka

Kafka et son interface web sont ajoutés au `docker-compose.yml` (mode KRaft, un seul nœud, sans Zookeeper) :

| Service | Port | Usage |
|---|---|---|
| `kafka` | 9092 | Broker (pour les services lancés depuis IntelliJ / Maven) |
| `kafka-ui` | 8095 | Interface web : topics, messages, consumer groups |

```
docker compose up -d
```

### Order-Service publie les commandes

`OrderKafkaPublisher` écoute `OrderCreatedEvent` et envoie un message JSON sur le topic `orders` (clé = id de la
commande). Le message (`OrderPlacedMessage`, dans `common-api`) contient le client, le total et les lignes.

- Il est dans son **propre processing group** : si Kafka est indisponible, seul l'envoi est retenté ; la projection MySQL
  des commandes n'est pas bloquée.
- Il démarre à la **fin** de l'Event Store : seules les commandes passées à partir de maintenant sont publiées, les
  anciennes ne sont pas rejouées vers Kafka.

### Inventory-Service consomme les commandes

`OrderEventsConsumer` (`@KafkaListener` sur le topic `orders`) envoie un `DecreaseStockCommand` par ligne de commande.
Les règles de l'agrégat (Q5) s'appliquent : le stock baisse, et le produit passe en `RUPTURE` quand il atteint 0.

> **Limite connue** : la validation du stock se fait à la création de la commande, et la baisse arrive ensuite de
> façon asynchrone. Si deux commandes passent presque en même temps pour le dernier exemplaire, la seconde baisse de
> stock est refusée et **seulement journalisée** (pas de compensation automatique). Une saga serait la suite logique.

### Analytics-Service (Kafka Streams)

La topologie est dans `OrderStatsTopology` :

```
topic "orders" -> extraire le total -> regrouper -> fenetres de 5 s (TimeWindows) -> agreger (nombre, total)
                                                                                         |
                                                                       +-----------------+----------------+
                                                                       v                                  v
                                                          topic "orders-analytics"            SSE vers le tableau de bord
```

- **Fenêtres tumbling de 5 secondes** (`TimeWindows.ofSizeWithNoGrace`) : chaque commande tombe dans une seule fenêtre.
- **Résultats continus** : la fenêtre est mise à jour à chaque commande (cache désactivé, `commit.interval.ms=500`), et
  chaque mise à jour est écrite sur le topic `orders-analytics` et diffusée en SSE.
- Le *state store* est **en mémoire** (aucune dépendance native RocksDB).

| Méthode | URL | Rôle |
|---|---|---|
| GET | `/api/analytics/windows` | Les dernières fenêtres de 5 s (la plus récente en premier) |
| GET | `/api/analytics/stream` | Flux temps réel (Server-Sent Events), une ligne `window` par mise à jour |
| GET | `/api/analytics/dashboard.html` | Tableau de bord qui affiche le flux en direct |

Tout passe par la Gateway : `http://localhost:8080/api/analytics/dashboard.html`.

### Lancer et tester

```
docker compose up -d                          # Axon Server, MySQL, Kafka, Kafka UI...
mvn install -DskipTests
# config-service, discovery-service, customer, inventory, order, analytics, puis gateway-service
mvn -pl analytics-service test                # 2 tests de la topologie (TopologyTestDriver, sans broker)
```

Le test de la topologie vérifie qu'avec 3 commandes dans la première fenêtre et 1 dans la suivante, on obtient bien
`3 commandes / 400` puis `1 commande / 300`, et qu'un message invalide est ignoré.

Scénario (PowerShell) : placer plusieurs commandes d'affilée, puis ouvrir le tableau de bord.

```powershell
# rafale : plusieurs commandes dans la meme fenetre de 5 secondes
1..4 | ForEach-Object {
  Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/orders/commands/create" -ContentType application/json -Body $body
}
Invoke-RestMethod -Uri "http://localhost:8080/api/analytics/windows"
```

(`$body` est le corps JSON d'une commande, voir la Q6.)

### Captures

Scénario exécuté : une rafale de 4 commandes (8500 + 840 + 2200 + 1197 = **12 737**), 7 secondes de pause, puis 2 commandes
(7650 + 840 = **8 490**). Elles tombent dans deux fenêtres de 5 secondes différentes.

**Kafka UI - topics** : `orders` (6 messages), `orders-analytics` (6 résultats de fenêtres) et les topics internes de
Kafka Streams (état et repartition).

![Kafka UI - topics](docs/img/22-kafka-ui-topics.png)

**Kafka UI - messages du topic `orders`** : une commande par message, clé = id de la commande.

![Kafka UI - messages](docs/img/23-kafka-ui-messages.png)

**Tableau de bord temps réel** (via la Gateway, flux SSE) : 4 commandes pour 12 737, puis 2 commandes pour 8 490.

![Tableau de bord analytics](docs/img/24-analytics-dashboard.png)

**Axon Server - Search** : chaque `OrderCreatedEvent` est suivi des `StockDecreasedEvent` déclenchés par le message Kafka.

![Axon Server - stock diminué](docs/img/25-axon-stock-decreased.png)

**Stock après les commandes** : laptop 12 → 10, clavier 30 → 23, écran 8 → 7.

![Stock après commandes](docs/img/26-api-stock-apres-commandes.png)
