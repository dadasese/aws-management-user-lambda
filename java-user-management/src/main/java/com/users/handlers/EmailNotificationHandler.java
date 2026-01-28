package com.users.handlers;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.SQSEvent.SQSMessage;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import netscape.javascript.JSObject;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;

public class EmailNotificationHandler implements RequestHandler<SQSEvent, String> {

    private final SnsClient snsClient = SnsClient.create();
    private final Gson gson = new Gson();
    private final String snsTopicArn = System.getenv("SNS_TOPIC_ARN");


    @Override
    public String handleRequest(SQSEvent event, Context context) {
        context.getLogger().log("Received SQS event with " + event.getRecords().size() + " records");

        for (SQSMessage record : event.getRecords()){
            try{
                context.getLogger().log("Processing message: " + record.getMessageId());

                JsonObject message = gson.fromJson(record.getBody(), JsonObject.class);
                JsonObject user = message.getAsJsonObject("user");

                String userName = user.get("name").getAsString();
                String userEmail = user.get("email").getAsString();
                String createdAt = user.get("createdAt").getAsString();

                String emailMessage = String.format("""
                        A new user has registered in the system!
                        ++++++++++++++++++++++++++++++++
                        User details:
                        ++++++++++++++++++++++++++++++++
                        Name: %s
                        Email: %s
                        Date: %s
                        ++++++++++++++++++++++++++++++++
                        This is an automatic message.
                        """, userName, userEmail, createdAt);

                PublishRequest publishRequest = PublishRequest.builder()
                        .topicArn(snsTopicArn)
                        .subject("New User Registered")
                        .message(emailMessage)
                        .build();

                PublishResponse publishResponse = snsClient.publish(publishRequest);

                context.getLogger().log("SNS notification sent. MessageId: " +
                        publishResponse.messageId());
            } catch (Exception e) {
                context.getLogger().log("Error processing record: " + e.getMessage());
                throw new RuntimeException(e); // Re-throw for SQS re-try
            }
        }

        return "OK";
    }
}
