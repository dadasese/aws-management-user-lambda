const { DynamoDBClient } = require('@aws-sdk/client-dynamodb');
const { DynamoDBDocumentClient, GetCommand, ScanCommand } = require('@aws-sdk/lib-dynamodb');

const client = DynamoDBDocumentClient.from(new DynamoDBClient({}));

exports.handler = async(event) => {
    try{

        const id = event.pathParameters && event.pathParameters.id;

        if (id && id.trim() !== '') {
            const result = await client.send(new GetCommand({
                TableName: process.env.USERS_TABLE,
                Key: { id }
            }));

            if(!result.Item){
                return response(400, {error: 'User not found'});
            }
            return response(200, result.Item);
        }

        const result = await client.send(new ScanCommand({
            TableName: process.env.USERS_TABLE
        }));

        return response(200, result.Items);
    } catch(error){
        console.log('error', error);
        return response(500, { error: error.message})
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