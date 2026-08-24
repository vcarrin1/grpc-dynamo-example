package com.vcarrin87.grpc_dynamo_example.interfaces;

public interface DynamoKeyable {

    String getPartitionKey();

    String getSortKey();
}
