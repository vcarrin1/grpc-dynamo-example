# DynamoDB Example (GraphQL Gateway + gRPC Services)

This project is a GraphQL gateway in a distributed local architecture.

Instead of reading and writing all domain data directly, the gateway calls gRPC domain services backed by a DynamoDB Local instance.

## Architecture

- GraphQL gateway: this module, grpc-dynamo-example
- Shared contracts: sibling module [grpc-contracts](https://github.com/vcarrin1/grpc-contracts)
- gRPC domain services:
  - [customer-grpc-service](https://github.com/vcarrin1/customer-grpc-service)
  - [order-grpc-service](https://github.com/vcarrin1/order-grpc-service)
  - [product-grpc-service](https://github.com/vcarrin1/product-grpc-service)
  - [payment-grpc-service](https://github.com/vcarrin1/payment-grpc-service)
  - [inventory-grpc-service](https://github.com/vcarrin1/inventory-grpc-service)
- Data store: one shared DynamoDB Local instance

Request flow:

1. Client calls GraphQL endpoint on grpc-dynamo-example.
2. Gateway resolver calls one or more gRPC clients.
3. gRPC services read/write DynamoDB tables.
4. Gateway assembles response and returns GraphQL result.

## Repository Layout

Sibling projects used by this gateway:

- ../grpc-contracts
- ../customer-grpc-service
- ../order-grpc-service
- ../product-grpc-service
- ../payment-grpc-service
- ../inventory-grpc-service

## Service Ports

- GraphQL gateway: 3000
- DynamoDB Local: 8000
- Customer gRPC: 50051
- Order gRPC: 50052
- Product gRPC: 50053
- Payment gRPC: 50054
- Inventory gRPC: 50055

These match docker-compose.yaml and src/main/resources/application.yaml.

## Build Order

Build shared contracts first so generated stubs are available:

```bash
cd ../grpc-contracts
mvn install
```

Then build/compile service modules and gateway as needed.

## Local Run (Recommended)

Run from this folder (grpc-dynamo-example).

1) Start DynamoDB, all gRPC services, and the GraphQL gateway:

```bash
docker compose up -d
```

2) Create tables and load sample data:

```bash
node create-tables.js
node load-sample-data.js
```

3) Open GraphiQL:

- http://localhost:3000/graphiql?path=/graphql

This project uses a custom GraphQL console page with global value injection support.

### Global Values in the Console

- Open `http://localhost:3000/graphiql?path=/graphql`
- Set values in the **Global Values (JSON)** panel (for example `TOKEN`, `CUSTOMER_ID`)
- Use placeholders in queries/variables/headers with `{{KEY}}` syntax
- Click **Save** to persist values in browser local storage
- Click **Run** (or use Cmd/Ctrl + Enter) to execute a request
- Use **Saved Query Name** + **Save Query** to store named queries
- Select a saved query from **Saved Queries** to reload it later

![GraphQL UI](graphql-ui.png)

## What Lives Where

Handled via gRPC services:

- Customer
- Order
- Product
- Payment
- Inventory

Still local in gateway:

- GraphQL schema/resolvers
- DataLoader orchestration
- Order line item workflows that remain in this module
- Security and API presentation concerns

## gRPC Client Configuration (Gateway)

The gateway config is in src/main/resources/application.yaml under grpc.clients.

Default local values:

- customer: localhost:50051
- order: localhost:50052
- product: localhost:50053
- payment: localhost:50054
- inventory: localhost:50055

## Security

Auth0 resource server config remains in this module and still guards GraphQL operations.

Configuration location:

- src/main/resources/application.yaml
- src/main/java/com/vcarrin87/dynamodb_example/config/SecurityConfig.java

## Seed Scripts

Scripts at repository root are still used:

- create-tables.js
- load-sample-data.js
- sample-items.json

They target DynamoDB Local at http://localhost:8000.

## Notes for Development

- If proto contracts change, re-run mvn install in grpc-contracts before rebuilding gateway/services.
- If running services outside Docker, ensure ports in each service application.yaml match the gateway grpc.clients config.
- If running in Docker Compose, service containers use DYNAMODB_ENDPOINT=http://dynamodb-local:8000.

## Useful Endpoints

- GraphQL UI: http://localhost:3000/graphiql?path=/graphql
- GraphQL endpoint: http://localhost:3000/graphql
- DynamoDB Local: http://localhost:8000
