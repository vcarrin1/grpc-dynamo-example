package com.vcarrin87.grpc_dynamo_example.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vcarrin87.grpc.contracts.customer.CustomerServiceGrpc;
import com.vcarrin87.grpc.contracts.inventory.InventoryServiceGrpc;
import com.vcarrin87.grpc.contracts.order.OrderServiceGrpc;
import com.vcarrin87.grpc.contracts.payment.PaymentServiceGrpc;
import com.vcarrin87.grpc.contracts.product.ProductServiceGrpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

@Configuration
public class GrpcClientConfig {

    @Bean
    public ManagedChannel customerChannel(
            @Value("${grpc.clients.customer.host:localhost}") String host,
            @Value("${grpc.clients.customer.port:50051}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    @Bean
    public ManagedChannel orderChannel(
            @Value("${grpc.clients.order.host:localhost}") String host,
            @Value("${grpc.clients.order.port:50052}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    @Bean
    public ManagedChannel productChannel(
            @Value("${grpc.clients.product.host:localhost}") String host,
            @Value("${grpc.clients.product.port:50053}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    @Bean
    public ManagedChannel paymentChannel(
            @Value("${grpc.clients.payment.host:localhost}") String host,
            @Value("${grpc.clients.payment.port:50054}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    @Bean
    public ManagedChannel inventoryChannel(
            @Value("${grpc.clients.inventory.host:localhost}") String host,
            @Value("${grpc.clients.inventory.port:50055}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    @Bean
    public CustomerServiceGrpc.CustomerServiceBlockingStub customerStub(ManagedChannel customerChannel) {
        return CustomerServiceGrpc.newBlockingStub(customerChannel);
    }

    @Bean
    public OrderServiceGrpc.OrderServiceBlockingStub orderStub(ManagedChannel orderChannel) {
        return OrderServiceGrpc.newBlockingStub(orderChannel);
    }

    @Bean
    public ProductServiceGrpc.ProductServiceBlockingStub productStub(ManagedChannel productChannel) {
        return ProductServiceGrpc.newBlockingStub(productChannel);
    }

    @Bean
    public PaymentServiceGrpc.PaymentServiceBlockingStub paymentStub(ManagedChannel paymentChannel) {
        return PaymentServiceGrpc.newBlockingStub(paymentChannel);
    }

    @Bean
    public InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub(ManagedChannel inventoryChannel) {
        return InventoryServiceGrpc.newBlockingStub(inventoryChannel);
    }
}