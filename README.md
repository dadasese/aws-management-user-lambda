# Serverless Users CRUD Challenge

API REST for management user, implemented for multiple technologies

## Architecture
```
API Gateway → Lambda → DynamoDB
                 ↓
                SQS → Lambda → SNS → Email
```

## Projects

| folder  | Technology | Description |
|---------|------------|-------------|
| `node-user-management/` | NodeJS + Serverless Framework | Main implementation |
| `java-user-management/` | Java 17 + Serverless Framework | Java version |
| `iac-user-management/`  | pure CloudFormation  | IaC without abstraction |

## AWS Resources created

- DynamoDB Table
- 5 Lambda Functions (CRUD + Email)
- API Gateway (REST)
- SQS Queue
- SNS Topic
- IAM Roles

## Deploy

### NodeJS (Serverless Framework)
```bash
cd node-serverless
npm install
serverless deploy
```

### Java (Serverless Framework)
```bash
cd java-serverless
mvn clean package
serverless deploy
```

### CloudFormation
```bash
cd cloudformation
chmod +x deploy.sh
./deploy.sh
```

## Endpoints

| Method |   Endpoint  |    Description     |
|--------|-------------|--------------------|
| POST   | /users      | Create user 	    |
| GET	 | /users      | List user	    |
| GET	 | /users/{id} | get user	    |
| PUT	 | /users/{id} | update user        |
| DELETE | /users/{id} | delete user	    |

## Autor
Cuaichar
