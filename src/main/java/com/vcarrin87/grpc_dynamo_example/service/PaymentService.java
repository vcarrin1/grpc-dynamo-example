package com.vcarrin87.grpc_dynamo_example.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import com.vcarrin87.grpc.contracts.payment.CreatePaymentRequest;
import com.vcarrin87.grpc.contracts.payment.DeletePaymentRequest;
import com.vcarrin87.grpc.contracts.payment.ListPaymentsByOrderRequest;
import com.vcarrin87.grpc.contracts.payment.Payment;
import com.vcarrin87.grpc.contracts.payment.PaymentServiceGrpc;
import com.vcarrin87.payment.models.PaymentItemModel;

import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;

@Service
public class PaymentService {

    private final PaymentServiceGrpc.PaymentServiceBlockingStub paymentStub;

    public PaymentService(PaymentServiceGrpc.PaymentServiceBlockingStub paymentStub) {
        this.paymentStub = paymentStub;
    }

    public List<PaymentItemModel> listPaymentsForOrderIds(List<UUID> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return paymentStub.listPaymentsByOrder(
                        ListPaymentsByOrderRequest.newBuilder().addAllOrderIds(orderIds.stream().map(UUID::toString).toList()).build())
                .getPaymentsList().stream().map(PaymentService::fromProto).toList();
    }

    public PaymentItemModel createPayment(PaymentItemModel paymentInput) {
        var response = paymentStub.createPayment(CreatePaymentRequest.newBuilder().setPayment(toProto(paymentInput)).build());
        return fromProto(response.getPayment());
    }

    public void deletePayment(UUID paymentId, UUID orderId) {
        paymentStub.deletePayment(DeletePaymentRequest.newBuilder().setPaymentId(paymentId.toString()).setOrderId(orderId.toString()).build());
    }

    public List<TransactWriteItem> buildDeleteOperationsForOrderIds(List<UUID> orderIds) {
        return List.of();
    }

    private static Payment toProto(PaymentItemModel payment) {
        Payment.Builder builder = Payment.newBuilder()
                .setPaymentId(payment.getPaymentId() == null ? "" : payment.getPaymentId().toString())
                .setOrderId(payment.getOrderId() == null ? "" : payment.getOrderId().toString())
                .setPaymentMethod(payment.getPaymentMethod() == null ? "" : payment.getPaymentMethod());
        if (payment.getAmount() != null) {
            builder.setAmount(payment.getAmount().doubleValue());
        }
        if (payment.getPaymentDate() != null) {
            builder.setPaymentDate(payment.getPaymentDate().toString());
        }
        return builder.build();
    }

    private static PaymentItemModel fromProto(Payment payment) {
        return PaymentItemModel.builder()
                .paymentId(payment.getPaymentId().isBlank() ? null : UUID.fromString(payment.getPaymentId()))
                .orderId(payment.getOrderId().isBlank() ? null : UUID.fromString(payment.getOrderId()))
                .paymentMethod(payment.getPaymentMethod())
                .amount(BigDecimal.valueOf(payment.getAmount()))
                .paymentDate(payment.getPaymentDate().isBlank() ? null : Instant.parse(payment.getPaymentDate()))
                .build();
    }
}
