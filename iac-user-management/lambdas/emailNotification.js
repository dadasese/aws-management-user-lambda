const { SNSClient, PublishCommand } = require('@aws-sdk/client-sns');

const snsClient = new SNSClient({});

exports.handler = async (event) => {
  console.log('Received SQS event:', JSON.stringify(event, null, 2));

  for (const record of event.Records) {
    try {
      const message = JSON.parse(record.body);
      const user = message.user;

      console.log(`Processing user: ${user.id}`);

      await snsClient.send(new PublishCommand({
        TopicArn: process.env.SNS_TOPIC_ARN,
        Subject: 'New User Registered',
        Message: `
              A new user has registered!
              ++++++++++++++++++++++++++++
              - Name: ${user.name}
              - Email: ${user.email}
              - Date: ${user.createdAt}
              ++++++++++++++++++++++++++++
              This is an automatic message.
        `.trim()
      }));

      console.log(`SNS notification sent for user: ${user.id}`);
    } catch (error) {
      console.error('Error:', error);
      throw error;
    }
  }

  return { statusCode: 200, body: 'OK' };
};