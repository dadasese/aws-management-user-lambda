#!/bin/bash

# ============================================================
# DEPLOY SCRIPT - CloudFormation Users API
# ============================================================

set -e  # Exit on error

# Configuration
PROJECT_NAME="iac-user-management"
ENVIRONMENT="dev"
REGION="us-east-1"
S3_BUCKET="${PROJECT_NAME}-${ENVIRONMENT}-lambda-code"

echo "=========================================="
echo "Deploying Users API with CloudFormation"
echo "=========================================="

# Step 1: Create S3 bucket for Lambda code (if not exists)
echo "[1/5] Creating S3 bucket for Lambda code..."
aws s3 mb s3://${S3_BUCKET} --region ${REGION} 2>/dev/null || echo "Bucket already exists"

# Step 2: Install Lambda dependencies
echo "[2/5] Installing Lambda dependencies..."
cd lambdas
npm init -y
npm install @aws-sdk/client-dynamodb @aws-sdk/lib-dynamodb @aws-sdk/client-sqs @aws-sdk/client-sns
cd ..

# Step 3: Package Lambda code
echo "[3/5] Packaging Lambda code..."
cd lambdas
zip -r ../lambdas.zip .
cd ..

# Step 4: Upload to S3
echo "[4/5] Uploading Lambda code to S3..."
aws s3 cp lambdas.zip s3://${S3_BUCKET}/lambdas.zip

# Step 5: Deploy CloudFormation stack
echo "[5/5] Deploying CloudFormation stack..."
aws cloudformation deploy \
  --template-file template.yaml \
  --stack-name ${PROJECT_NAME}-${ENVIRONMENT} \
  --parameter-overrides \
      Environment=${ENVIRONMENT} \
      ProjectName=${PROJECT_NAME} \
  --capabilities CAPABILITY_NAMED_IAM \
  --region ${REGION}

# Get outputs
echo ""
echo "=========================================="
echo "Deployment Complete!"
echo "=========================================="
aws cloudformation describe-stacks \
  --stack-name ${PROJECT_NAME}-${ENVIRONMENT} \
  --query 'Stacks[0].Outputs' \
  --output table \
  --region ${REGION}