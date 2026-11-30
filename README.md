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
