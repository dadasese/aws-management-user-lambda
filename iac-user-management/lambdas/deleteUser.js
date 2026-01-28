const { DynamoDBClient } = require('@aws-sdk/client-dynamodb');
const { DynamoDBDocumentClient, DeleteCommand, GetCommand} = require('@aws-sdk/lib-dynamodb');

const client = DynamoDBDocumentClient.from(new DynamoDBClient({}));

exports.handler = async(event) => {
    try{

        const { id } = event.pathParameters;

        const existing = await client.send(new GetCommand ({
            TableName: process.env.USERS_TABLE,
            Key: { id }
        }));

        if(!existing.Item){
            return response(400, { error: 'User not found'});
        }

        await client.send(new DeleteCommand ({
            TableName: process.env.USER_TABLE,
            Key: { id }
        }));

        return response(200, { message: 'User deleted', user: existing.Item});

    } catch(error){
        console.error('Error: ', error);
        return response(500, {error: error.message});

    }
}

const response = (statusCode, body) => ({
    statusCode,
    headers: {
        'Content-Type': 'application/json',
        'Access-Control-Allow-Origin': '*'
    },
    body: JSON.stringify(body)
});