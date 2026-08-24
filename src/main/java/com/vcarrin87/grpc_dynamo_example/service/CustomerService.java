package com.vcarrin87.grpc_dynamo_example.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Service;

import com.vcarrin87.customer.models.CustomerItemModel;
import com.vcarrin87.grpc_dynamo_example.models.CustomerFilterInput;
import com.vcarrin87.grpc_dynamo_example.models.CustomerPage;
import com.vcarrin87.grpc.contracts.customer.Customer;
import com.vcarrin87.grpc.contracts.customer.CustomerServiceGrpc;
import com.vcarrin87.grpc.contracts.customer.DeleteCustomerRequest;
import com.vcarrin87.grpc.contracts.customer.ListCustomersRequest;
import com.vcarrin87.grpc.contracts.customer.UpsertCustomerRequest;

@Service
public class CustomerService {

    private final CustomerServiceGrpc.CustomerServiceBlockingStub customerStub;

    public CustomerService(CustomerServiceGrpc.CustomerServiceBlockingStub customerStub) {
        this.customerStub = customerStub;
    }

    public Optional<CustomerItemModel> getCustomerById(UUID customerId) {
        if (customerId == null) {
            return Optional.empty();
        }
        var response = customerStub.getCustomer(
                com.vcarrin87.grpc.contracts.customer.GetCustomerRequest.newBuilder()
                        .setCustomerId(customerId.toString())
                        .build());
        return response.hasCustomer() ? Optional.of(fromProto(response.getCustomer())) : Optional.empty();
    }

    public CompletableFuture<List<CustomerItemModel>> getCustomersByIds(List<UUID> customerIds) {
        if (customerIds == null || customerIds.isEmpty()) {
            return CompletableFuture.completedFuture(List.of());
        }
        List<CustomerItemModel> customers = customerIds.stream()
                .map(this::getCustomerById)
                .map(opt -> opt.orElse(null))
                .toList();
        return CompletableFuture.completedFuture(customers);
    }

    public CustomerItemModel createCustomer(CustomerItemModel customerInput) {
        var response = customerStub.upsertCustomer(UpsertCustomerRequest.newBuilder().setCustomer(toProto(customerInput)).build());
        return fromProto(response.getCustomer());
    }

    public CustomerPage getCustomers(int pageSize, String nextToken, CustomerFilterInput filter) {
        var response = customerStub.listCustomers(
                ListCustomersRequest.newBuilder()
                        .setPageSize(pageSize)
                        .setNextToken(nextToken == null ? "" : nextToken)
                        .build());
        return CustomerPage.builder()
                .items(response.getCustomersList().stream().map(CustomerService::fromProto).toList())
                .nextToken(response.getNextToken().isBlank() ? null : response.getNextToken())
                .build();
    }

    public void deleteCustomer(UUID customerId) {
        customerStub.deleteCustomer(DeleteCustomerRequest.newBuilder().setCustomerId(customerId.toString()).build());
    }

    private static Customer toProto(CustomerItemModel item) {
        Customer.Builder builder = Customer.newBuilder()
                .setCustomerId(item.getCustomerId() == null ? "" : item.getCustomerId().toString())
                .setName(item.getName() == null ? "" : item.getName())
                .setEmail(item.getEmail() == null ? "" : item.getEmail())
                .setAddress(item.getAddress() == null ? "" : item.getAddress());
        if (item.getCreatedAt() != null) {
            builder.setCreatedAt(item.getCreatedAt().toString());
        }
        return builder.build();
    }

    private static CustomerItemModel fromProto(Customer customer) {
        return CustomerItemModel.builder()
                .customerId(customer.getCustomerId().isBlank() ? null : UUID.fromString(customer.getCustomerId()))
                .name(customer.getName())
                .email(customer.getEmail())
                .address(customer.getAddress())
                .createdAt(customer.getCreatedAt().isBlank() ? null : Instant.parse(customer.getCreatedAt()))
                .build();
    }
}
