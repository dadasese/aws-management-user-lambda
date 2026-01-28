package com.users.handlers;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.google.gson.Gson;
import com.users.models.User;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.util.HashMap;
import java.util.Map;

public class CreateUserHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final DynamoDbClient dynamoDbClient= DynamoDbClient.create();
    private final SqsClient sqsClient = SqsClient.create();
    private final Gson gson = new Gson();

    private final String tableName = System.getenv("USERS_TABLE");
    private final String sqsQueueUrl = System.getenv("SQS_QUEUE_URL");

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {

        context.getLogger().log("Received request: " + event.getBody());

        try{

            User inputUser = gson.fromJson(event.getBody(), User.class);

            if (inputUser.getName() == null || inputUser.getEmail() == null){
                return buildResponse(400, "{\"error\": \"name and email fields are required\"}");
            }

            User user = new User(inputUser.getName(), inputUser.getEmail());

            Map<String, AttributeValue> item = new HashMap<>();
            item.put("id", AttributeValue.builder().s(user.getId()).build());
            item.put("name", AttributeValue.builder().s(user.getName()).build());
            item.put("email", AttributeValue.builder().s(user.getEmail()).build());
            item.put("createdAt", AttributeValue.builder().s(user.getCreatedAt()).build());

            dynamoDbClient.putItem(PutItemRequest.builder().tableName(tableName).item(item).build());

            context.getLogger().log("User saved to DynamoDB: " + user.getId());

            String sqsMessage = gson.toJson(Map.of(
                    "action", "USER_CREATED",
                    "user", user
            ));

            sqsClient.sendMessage(SendMessageRequest.builder()
                    .queueUrl(sqsQueueUrl)
                    .messageBody(sqsMessage)
                    .build());

            context.getLogger().log("Message sent to SQS");

            return buildResponse(201, gson.toJson(user));

        } catch (Exception e){
            context.getLogger().log("Error: " + e.getMessage());
            return buildResponse(500, "{\"error\": \"" + e.getMessage() + "\"}");
        }

    }

    private APIGatewayProxyResponseEvent buildResponse(int statusCode, String body){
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
