const { DynamoDBClient } = require('@aws-sdk/client-dynamodb');
const { DynamoDBDocumentClient, DeleteCommand, GetCommand } = require('@aws-sdk/lib-dynamodb');

const client = DynamoDBDocumentClient.from(new DynamoDBClient({}));

module.exports.handler = async (event) => {
    try{
        const { id } = event.pathParameters;

        //Validate if exists before got deleted
        const existing = await client.send(new GetCommand({
            TableName: process.env.USERS_TABLE,
            Key: { id }
        }));

        if (!existing.Item) {
            return {
                statusCode: 404,
                headers: { 'Content-Type': 'application/json'},
                body: JSON.stringify({error: 'user not found'})
            };
        }

        await client.send(new DeleteCommand({
            TableName: process.env.USERS_TABLE,
            Key: { id }
        }));

        return {
            statusCode: 200,
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({
                message: 'User deleted',
                user: existing.Item
            })
        };
    } catch (error) {
        return {
            statusCode: 500,
            headers: { 'Content-Type': 'application/json'},
            body: JSON.stringify( { error: error.message })
        };
    }
}