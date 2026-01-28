const { SNSClient, PublishCommand } =  require('@aws-sdk/client-sns');

const snsClient = new SNSClient({});

module.exports.handler = async (event) => {
    console.log('Recieved SQS event: ', JSON.stringify(event, null, 2));


    for(const record of event.Records){
        try{
            const message = JSON.parse(record.body);
            const user = message.user;

            console.log(`Processing user: ${user.id}`);

            //publish to SNS
            const snsResponse = await snsClient.send(new PublishCommand({
                TopicArn: process.env.SNS_TOPIC_ARN,
                Subject: 'New User Registered',
                Message: `a new user has registered in the system!
                -------------------------------------------------
                User details:
                -------------------------------------------------
                + name: ${user.name}
                + email: ${user.email}
                + Date: ${user.createdAt}
                ---------------------------------------------------
                This is an automatic message.`.trim()
            }));

            console.log(`SNS notification sent. MessageId: ${snsResponse.MessageId}`);
        } catch(error){
            console.log('Error processing record: ', error);
            throw error; // Re-throw error for retry-SQS
        }
    }

    return {
        statusCode: 200,
        body: JSON.stringify({ message: 'Notification processed'})
    };
}