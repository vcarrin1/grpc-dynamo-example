package com.vcarrin87.grpc_dynamo_example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vcarrin87.customer.models.CustomerItemModel;
import com.vcarrin87.grpc_dynamo_example.models.CustomerFilterInput;
import com.vcarrin87.grpc_dynamo_example.models.CustomerPage;
import com.vcarrin87.grpc.contracts.customer.Customer;
import com.vcarrin87.grpc.contracts.customer.CustomerServiceGrpc;
import com.vcarrin87.grpc.contracts.customer.DeleteCustomerRequest;
import com.vcarrin87.grpc.contracts.customer.GetCustomerResponse;
import com.vcarrin87.grpc.contracts.customer.ListCustomersResponse;
import com.vcarrin87.grpc.contracts.customer.UpsertCustomerResponse;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerServiceGrpc.CustomerServiceBlockingStub customerStub;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void getCustomerById_whenMissing_returnsEmpty() {
        UUID customerId = UUID.randomUUID();
        when(customerStub.getCustomer(any())).thenReturn(GetCustomerResponse.newBuilder().build());

        var result = customerService.getCustomerById(customerId);

        assertFalse(result.isPresent());
    }

    @Test
    void createCustomer_mapsGrpcResponse() {
        UUID customerId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2024-01-01T00:00:00Z");
        Customer responseCustomer = Customer.newBuilder()
                .setCustomerId(customerId.toString())
                .setName("Jane")
                .setEmail("jane@example.com")
                .setAddress("123 Main St")
                .setCreatedAt(createdAt.toString())
                .build();
        when(customerStub.upsertCustomer(any())).thenReturn(UpsertCustomerResponse.newBuilder().setCustomer(responseCustomer).build());

        CustomerItemModel saved = customerService.createCustomer(CustomerItemModel.builder().name("Jane").email("jane@example.com").build());

        assertEquals(customerId, saved.getCustomerId());
        assertEquals("Jane", saved.getName());
        assertEquals("jane@example.com", saved.getEmail());
        assertEquals("123 Main St", saved.getAddress());
        assertEquals(createdAt, saved.getCreatedAt());
    }

    @Test
    void getCustomers_mapsReturnedCustomers() {
        UUID customerId = UUID.randomUUID();
        CustomerFilterInput filter = CustomerFilterInput.builder().customerId(customerId).name("Jane").createdAt("x").build();
        Customer responseCustomer = Customer.newBuilder()
                .setCustomerId(customerId.toString())
                .setName("Jane")
                .setEmail("jane@example.com")
                .setCreatedAt("2024-01-01T00:00:00Z")
                .build();
        when(customerStub.listCustomers(any())).thenReturn(
                ListCustomersResponse.newBuilder().addCustomers(responseCustomer).setNextToken("").build());

        CustomerPage actual = customerService.getCustomers(10, null, filter);

        assertEquals(1, actual.getItems().size());
        assertEquals(customerId, actual.getItems().get(0).getCustomerId());
        assertEquals("Jane", actual.getItems().get(0).getName());
        assertEquals("jane@example.com", actual.getItems().get(0).getEmail());
    }

    @Test
    void deleteCustomer_invokesStub() {
        UUID customerId = UUID.randomUUID();

        customerService.deleteCustomer(customerId);

        verify(customerStub).deleteCustomer(DeleteCustomerRequest.newBuilder().setCustomerId(customerId.toString()).build());
    }
}
