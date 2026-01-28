const { DynamoDBClient } = require('@aws-sdk/client-dynamodb');
const { DynamoDBDocumentClient, PutCommand } = require('@aws-sdk/lib-dynamodb');
const { SQSClient, SendMessageCommand } = require('@aws-sdk/client-sqs');

const crypto = require('crypto'); 
const client = DynamoDBDocumentClient.from(new DynamoDBClient({}));
const sqsClient = new SQSClient({});

module.exports.handler = async (event) => {
    try{
        const body = JSON.parse(event.body);

        // basic validation
        if(!body.name || !body.email){
            return {
                statusCode: 400,
                headers: { 'Content-Type': 'application/json'},
                body: JSON.stringify({error: 'name and email fields are required'})
            };
        }

        const user = {
            id: crypto.randomUUID(),
            name: body.name,
            email: body.email,
            createdAt: new Date().toISOString()
        };

        //save in DynamoDB
        await client.send(new PutCommand({
            TableName: process.env.USERS_TABLE,
            Item: user
        }));

        //send message to SQS
        await sqsClient.send(new SendMessageCommand({
            QueueUrl: process.env.SQS_QUEUE_URL,
            MessageBody: JSON.stringify({
                action: 'USER_CREATED',
                user: user,
                timestamp: new Date().toISOString()
            })
        }));

        console.log(`User created and message sent to SQS: ${user.id}`);

        return {
            statusCode: 201,
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify(user)
        };
    } catch(error){
        return {
            statusCode: 500,
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({ error: error.message})
        };
    }
}