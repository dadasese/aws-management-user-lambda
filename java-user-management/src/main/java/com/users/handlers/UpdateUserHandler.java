package com.users.handlers;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.google.gson.Gson;
import com.users.models.User;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

import java.util.HashMap;
import java.util.Map;

public class UpdateUserHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final DynamoDbClient dynamoDbClient = DynamoDbClient.create();
    private final Gson gson = new Gson();
    private final String tableName = System.getenv("USERS_TABLE");

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        context.getLogger().log("UpdateUser request received");

        try{
            // get ID from path
            String id = event.getPathParameters().get("id");
            if (id == null){
                return buildResponse(400, "{\"error\": \"User ID is required\"}");
            }

            // Parser body
            User inputUser = gson.fromJson(event.getBody(), User.class);

            if (inputUser.getName() == null && inputUser.getEmail() == null){
                return buildResponse(400, "{\"error\": \"name or email required to update\"}");
            }

            // build expression for dynamic update
            StringBuilder updateExpression = new StringBuilder("SET ");
            Map<String, AttributeValue> expressionsValues = new HashMap<>();
            Map<String, String> expressionNames = new HashMap<>();

            if (inputUser.getName() != null){
                updateExpression.append("#name = :name, ");
                expressionNames.put("#name", "name");
                expressionsValues.put(":name", AttributeValue.builder().s(inputUser.getName()).build());
            }

            if (inputUser.getEmail() != null){
                updateExpression.append("#email = :email, ");
                expressionNames.put("#email", "email");
                expressionsValues.put(":email", AttributeValue.builder().s(inputUser.getEmail()).build());
            }

            UpdateItemRequest request = UpdateItemRequest.builder()
                    .tableName(tableName)
                    .key(Map.of("id", AttributeValue.builder().s(id).build()))
                    .updateExpression(updateExpression.toString())
                    .expressionAttributeNames(expressionNames)
                    .expressionAttributeValues(expressionsValues)
                    .returnValues(ReturnValue.ALL_NEW)
                    .build();

            UpdateItemResponse response = dynamoDbClient.updateItem(request);

            Map<String, Object> updatedUser = mapToUser(response.attributes());

            context.getLogger().log("User updated: " + id);
            return buildResponse(200, gson.toJson(updatedUser));

        } catch (Exception e){
            context.getLogger().log("error: " +  e.getMessage());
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
