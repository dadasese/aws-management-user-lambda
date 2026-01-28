const { DynamoDBClient } = require('@aws-sdk/client-dynamodb');
const { DynamoDBDocumentClient, PutCommand } = require('@aws-sdk/lib-dynamodb');
const { SQSClient, SendMessageCommand } =  require('@aws-sdk/client-sqs');
const crypto = require('crypto');

const dynamoClient = DynamoDBDocumentClient.from(new DynamoDBClient({}));
const sqsClient = new SQSClient({});

exports.handler = async (event) => {
    try {

        const body = JSON.parse(event.body);

        if(!body.name || !body.email){
            return response(400, { error: 'name and email are required' });
        }

        const user = {
            id: crypto.randomUUID(),
            name: body.name,
            email: body.email,
            createdAt: new Date().toISOString()
        }
        //save to DynamoDB    
        await dynamoClient.send(new PutCommand({
            TableName: process.env.USERS_TABLE,
            Item: user
        }));

        // send to SQS
        await sqsClient.send(new SendMessageCommand({
            QueueUrl: process.env.SQS_QUEUE_URL,
            MessageBody: JSON.stringify({ action: 'USER_CREATED', user})
        }));

        return response(201, user);

    } catch(error){
        console.error('Error: ', error);
        return response(500, { error: error.message })
    }
};


const response = (statusCode, body) => ({
    statusCode,
    headers: {
        'Content-Type': 'application/json',
        'Access-Control-Allow-Origin': '*'
    },
    body: JSON.stringify(body)
});