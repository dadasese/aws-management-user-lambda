package com.users.handlers;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.google.gson.Gson;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

import java.util.HashMap;
import java.util.Map;

public class DeleteUserHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final DynamoDbClient dynamoDbClient = DynamoDbClient.create();
    private final Gson gson = new Gson();
    private final String tableName = System.getenv("USERS_TABLE");

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {

        context.getLogger().log("DeleteUser request received");

        try{
            String id = event.getPathParameters().get("id");
            if (id == null){
                return buildResponse(400, "{\"error\": \"User ID is required\"}");
            }

            GetItemRequest getItemRequest = GetItemRequest.builder()
                    .tableName(tableName)
                    .key(Map.of("id", AttributeValue.builder().s(id).build()))
                    .build();
            GetItemResponse getItemResponse = dynamoDbClient.getItem(getItemRequest);

            if (!getItemResponse.hasItem()) {
                return buildResponse(404, "{\"error\": \"User not found\"}");
            }

            Map<String, Object> deletedUser = mapToUser(getItemResponse.item());

            DeleteItemRequest deleteItemRequest = DeleteItemRequest
                    .builder()
                    .tableName(tableName)
                    .key(Map.of("id", AttributeValue.builder().s(id).build()))
                    .build();

            dynamoDbClient.deleteItem(deleteItemRequest);

            context.getLogger().log("User  deleted: " + id);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "User deleted");
            response.put("user", deletedUser);

            return buildResponse(200, gson.toJson(response));
        } catch (Exception e){
            context.getLogger().log("error: " + e.getMessage());
            return buildResponse(500, "{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    private Map<String, Object> mapToUser(Map<String, AttributeValue> item) {
        Map<String, Object> user = new HashMap<>();
        if (item.get("id") != null) user.put("id", item.get("id").s());
        if (item.get("name") != null) user.put("name", item.get("name").s());
        if (item.get("email") != null) user.put("email", item.get("email").s());
        if (item.get("createdAt") != null) user.put("createdAt", item.get("createdAt").s());
        if (item.get("updatedAt") != null) user.put("updatedAt", item.get("updatedAt").s());
        return user;
    }

    private APIGatewayProxyResponseEvent buildResponse(int statusCode, String body) {
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        response.setStatusCode(statusCode);
        response.setBody(body);
        response.setHeaders(Map.of(
                "Content-Type", "application/json",
                "Access-Control-Allow-Origin", "*"
        ));
        return response;
    }
}
