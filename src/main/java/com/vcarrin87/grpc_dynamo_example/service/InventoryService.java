package com.vcarrin87.grpc_dynamo_example.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.vcarrin87.grpc.contracts.inventory.DeleteInventoryRequest;
import com.vcarrin87.grpc.contracts.inventory.InventoryItem;
import com.vcarrin87.inventory.models.InventoryItemModel;
import com.vcarrin87.grpc.contracts.inventory.GetInventoryRequest;
import com.vcarrin87.grpc.contracts.inventory.InventoryServiceGrpc;
import com.vcarrin87.grpc.contracts.inventory.UpsertInventoryRequest;

@Service
public class InventoryService {

    private final InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub;

    public InventoryService(InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub) {
        this.inventoryStub = inventoryStub;
    }

    public InventoryItemModel createInventoryRecord(InventoryItemModel inventoryInput) {
        var response = inventoryStub.upsertInventory(
                UpsertInventoryRequest.newBuilder().setInventoryItem(toProto(inventoryInput)).build());
        return fromProto(response.getInventoryItem());
    }

    public InventoryItemModel getInventoryByProductId(UUID productId) {
        var response = inventoryStub.getInventory(GetInventoryRequest.newBuilder().setProductId(productId.toString()).build());
        return response.hasInventoryItem() ? fromProto(response.getInventoryItem()) : null;
    }

    public boolean deleteInventory(UUID productId) {
        return inventoryStub.deleteInventory(DeleteInventoryRequest.newBuilder().setProductId(productId.toString()).build()).getDeleted();
    }

    private static InventoryItem toProto(InventoryItemModel item) {
        return InventoryItem.newBuilder()
                .setProductId(item.getProductId() == null ? "" : item.getProductId().toString())
                .setStockLevel(item.getStockLevel() == null ? 0 : item.getStockLevel())
                .build();
    }

    private static InventoryItemModel fromProto(InventoryItem item) {
        return InventoryItemModel.builder()
                .productId(item.getProductId().isBlank() ? null : UUID.fromString(item.getProductId()))
                .stockLevel(item.getStockLevel())
                .build();
    }
}
