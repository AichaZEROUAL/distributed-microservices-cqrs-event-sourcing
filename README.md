# Examen blanc - Systèmes distribués

Système de gestion de commandes en micro-services, basé sur **Event Sourcing** et **CQRS** avec Axon Framework,
Spring Cloud, MySQL, Axon Server et Kafka.

Trois micro-services métier, chacun découpé en une partie **Commande** et une partie **Query** :

| Service | Port | Rôle |
|---|---|---|
| Customer-Service | 8081 | Gestion des clients |
| Inventory-Service | 8082 | Gestion des produits et catégories |
| Order-Service | 8083 | Gestion des commandes et lignes de commande |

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
