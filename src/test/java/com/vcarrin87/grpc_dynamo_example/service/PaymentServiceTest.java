package com.vcarrin87.grpc_dynamo_example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vcarrin87.grpc.contracts.payment.CreatePaymentResponse;
import com.vcarrin87.grpc.contracts.payment.DeletePaymentRequest;
import com.vcarrin87.grpc.contracts.payment.ListPaymentsByOrderResponse;
import com.vcarrin87.grpc.contracts.payment.Payment;
import com.vcarrin87.grpc.contracts.payment.PaymentServiceGrpc;
import com.vcarrin87.payment.models.PaymentItemModel;

import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentServiceGrpc.PaymentServiceBlockingStub paymentStub;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void createPayment_mapsGrpcResponse() {
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment responsePayment = Payment.newBuilder()
                .setPaymentId(paymentId.toString())
                .setOrderId(orderId.toString())
                .setAmount(18.5)
                .setPaymentMethod("CARD")
                .build();
        when(paymentStub.createPayment(any())).thenReturn(CreatePaymentResponse.newBuilder().setPayment(responsePayment).build());

        PaymentItemModel saved = paymentService.createPayment(PaymentItemModel.builder()
                .orderId(orderId)
                .amount(BigDecimal.valueOf(18.50))
                .paymentMethod("CARD")
                .build());

        assertEquals(orderId, saved.getOrderId());
        assertEquals(paymentId, saved.getPaymentId());
        assertEquals(BigDecimal.valueOf(18.5), saved.getAmount());
    }

    @Test
    void listPaymentsForOrderIds_mapsGrpcResponse() {
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.newBuilder()
                .setPaymentId(paymentId.toString())
                .setOrderId(orderId.toString())
                .setAmount(12.0)
                .setPaymentMethod("CARD")
                .build();
        when(paymentStub.listPaymentsByOrder(any())).thenReturn(
                ListPaymentsByOrderResponse.newBuilder().addPayments(payment).build());

        List<PaymentItemModel> payments = paymentService.listPaymentsForOrderIds(List.of(orderId));

        assertEquals(1, payments.size());
        assertEquals(paymentId, payments.get(0).getPaymentId());
        assertEquals(orderId, payments.get(0).getOrderId());
    }

    @Test
    void deletePayment_invokesStub() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        paymentService.deletePayment(paymentId, orderId);

        verify(paymentStub).deletePayment(DeletePaymentRequest.newBuilder()
                .setPaymentId(paymentId.toString())
                .setOrderId(orderId.toString())
                .build());
    }

    @Test
    void buildDeleteOperationsForOrderIds_returnsEmptyList() {
        UUID orderId = UUID.randomUUID();

        List<TransactWriteItem> operations = paymentService.buildDeleteOperationsForOrderIds(List.of(orderId));

        assertEquals(List.of(), operations);
    }
}
