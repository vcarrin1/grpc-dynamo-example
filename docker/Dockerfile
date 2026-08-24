FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY grpc-contracts ./grpc-contracts
RUN mvn -q -f grpc-contracts/pom.xml -DskipTests install

COPY customer-grpc-service ./customer-grpc-service
RUN mvn -q -f customer-grpc-service/pom.xml -DskipTests install

COPY inventory-grpc-service ./inventory-grpc-service
RUN mvn -q -f inventory-grpc-service/pom.xml -DskipTests install

COPY order-grpc-service ./order-grpc-service
RUN mvn -q -f order-grpc-service/pom.xml -DskipTests install

COPY payment-grpc-service ./payment-grpc-service
RUN mvn -q -f payment-grpc-service/pom.xml -DskipTests install

COPY product-grpc-service ./product-grpc-service
RUN mvn -q -f product-grpc-service/pom.xml -DskipTests install

COPY grpc-dynamo-example ./grpc-dynamo-example
RUN mvn -q -f grpc-dynamo-example/pom.xml -DskipTests package

FROM eclipse-temurin:25-jdk
WORKDIR /app
COPY --from=build /workspace/grpc-dynamo-example/target/grpc-dynamo-example.jar app.jar

EXPOSE 3000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]