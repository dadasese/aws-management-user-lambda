const { DynamoDBClient } = require('@aws-sdk/client-dynamodb');
const { DynamoDBDocumentClient, GetCommand, ScanCommand } = require('@aws-sdk/lib-dynamodb');
const client = DynamoDBDocumentClient.from(new DynamoDBClient({}));

module.exports.handler = async (event) => {
    
    try {

        const id = event.pathParameters?.id;

        if(id) {
            // GET /users/{id} - Get a specific user
            const result = await client.send(new GetCommand({
                TableName: process.env.USERS_TABLE,
                Key: { id }
            }));

            if(!result.Item){
                return {
                    statusCode: 404,
                    headers: {'Content-Type': 'application/json'},
                    body: JSON.stringify({error: 'User not found'})
                };
            }

            return {
                statusCode: 200,
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify(result.Item)
            };
        }

        // GET /users - Get all users
        const result = await client.send(new ScanCommand({
            TableName: process.env.USERS_TABLE
        }));

        return {
            statusCode: 200,
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify(result.Items)
        };
    } catch (error) {
        return{
            statusCode: 500,
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({error: error.message})
        };
    }
}