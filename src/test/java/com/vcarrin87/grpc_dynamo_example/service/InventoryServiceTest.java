package com.vcarrin87.grpc_dynamo_example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vcarrin87.grpc.contracts.inventory.DeleteInventoryResponse;
import com.vcarrin87.grpc.contracts.inventory.GetInventoryResponse;
import com.vcarrin87.grpc.contracts.inventory.InventoryServiceGrpc;
import com.vcarrin87.grpc.contracts.inventory.UpsertInventoryResponse;
import com.vcarrin87.inventory.models.InventoryItemModel;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void createInventoryRecord_mapsGrpcResponse() {
        UUID productId = UUID.randomUUID();
        when(inventoryStub.upsertInventory(any())).thenReturn(
                UpsertInventoryResponse.newBuilder()
                        .setInventoryItem(com.vcarrin87.grpc.contracts.inventory.InventoryItem.newBuilder()
                                .setProductId(productId.toString())
                                .setStockLevel(42)
                                .build())
                        .build());

        InventoryItemModel saved = inventoryService.createInventoryRecord(InventoryItemModel.builder()
                .productId(productId)
                .stockLevel(42)
                .build());

        assertEquals(productId, saved.getProductId());
        assertEquals(42, saved.getStockLevel());
    }

    @Test
    void getInventoryByProductId_mapsGrpcResponse() {
        UUID productId = UUID.randomUUID();
        when(inventoryStub.getInventory(any())).thenReturn(
                GetInventoryResponse.newBuilder()
                        .setInventoryItem(com.vcarrin87.grpc.contracts.inventory.InventoryItem.newBuilder()
                                .setProductId(productId.toString())
                                .setStockLevel(7)
                                .build())
                        .build());

        InventoryItemModel actual = inventoryService.getInventoryByProductId(productId);

        assertEquals(productId, actual.getProductId());
        assertEquals(7, actual.getStockLevel());
    }

    @Test
    void getInventoryByProductId_whenMissing_returnsNull() {
        UUID productId = UUID.randomUUID();
        when(inventoryStub.getInventory(any())).thenReturn(GetInventoryResponse.newBuilder().build());

        InventoryItemModel actual = inventoryService.getInventoryByProductId(productId);

        assertNull(actual);
    }

    @Test
    void deleteInventory_returnsGrpcFlag() {
        UUID productId = UUID.randomUUID();
        when(inventoryStub.deleteInventory(any())).thenReturn(DeleteInventoryResponse.newBuilder().setDeleted(true).build());

        assertTrue(inventoryService.deleteInventory(productId));
        verify(inventoryStub).deleteInventory(any());
    }
}
