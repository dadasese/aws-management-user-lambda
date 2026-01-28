package com.users.handlers;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.google.gson.Gson;
import com.sun.net.httpserver.Request;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GetUsersHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final DynamoDbClient dynamoDbClient = DynamoDbClient.create();
    private final Gson gson = new Gson();
    private final String tableName = System.getenv("USERS_TABLE");

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        context.getLogger().log("GetUsers request received");

        try{
            //validate if there's ID in path parameters
            Map<String, String> pathParams = event.getPathParameters();

                if (pathParams != null && pathParams.containsKey("id")){
                    // GET /users/{id} - get user
                    return getOneUser(pathParams.get("id"), context);
                } else {
                    // GET /users - get all users
                    return getAllUsers(context);
            }
        } catch (Exception e){
            context.getLogger().log("error: " + e.getMessage());
            return buildResponse(500, "{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    private APIGatewayProxyResponseEvent getOneUser(String id, Context context){
        context.getLogger().log("Getting user: " + id);

        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("id", AttributeValue.builder().s(id).build()))
                .build();

        GetItemResponse response = dynamoDbClient.getItem(request);

        if (!response.hasItem()){
            return buildResponse(404, "{\"error\": \"User not found\"}");
        }

        Map<String, Object> user = mapToUser(response.item());
        return buildResponse(200, gson.toJson(user));
    }

    private APIGatewayProxyResponseEvent getAllUsers(Context context){
        context.getLogger().log("Getting all users");

        ScanRequest request = ScanRequest.builder()
                .tableName(tableName)
                .build();

        ScanResponse response = dynamoDbClient.scan(request);

        List<Map<String, Object>> users = new ArrayList<>();
        for (Map<String, AttributeValue> item : response.items()){
            users.add(mapToUser(item));
        }

        return buildResponse(200, gson.toJson(users));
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
