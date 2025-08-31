# 🚀 Deployment Guide

This guide provides step-by-step instructions for deploying the GitHub Repository to S3 Backup Service.

## 📋 Prerequisites

### Required Software

- **AWS CLI** (v2.0+)
- **Node.js** (v18.0+)
- **npm** (v8.0+)
- **Java JDK** (v17+)
- **Maven** (v3.6+)

### AWS Account Setup

1. **AWS Account**: Active AWS account with billing enabled
2. **IAM User**: User with appropriate permissions (see [IAM Permissions](#iam-permissions))
3. **AWS CLI Configuration**: Configured with your AWS credentials

### GitHub Setup

1. **Personal Access Token**: Create a GitHub PAT with `repo` scope
2. **Repository Access**: Ensure the PAT has access to repositories you want to backup

## 🔧 Initial Setup

### 1. Clone and Install Dependencies

```bash
# Clone the repository
git clone <your-repo-url>
cd RepositorytoS3

# Install Node.js dependencies
npm install

# Build the Lambda function
cd lambda
mvn clean package -DskipTests
cd ..
```

### 2. AWS CLI Configuration

```bash
# Configure AWS CLI (if not already done)
aws configure

# Enter your AWS credentials:
# AWS Access Key ID: [your-access-key]
# AWS Secret Access Key: [your-secret-key]
# Default region name: [your-region] (e.g., us-east-1)
# Default output format: json
```

### 3. CDK Bootstrap (First Time Only)

```bash
# Bootstrap CDK in your AWS account
npx cdk bootstrap
```

## 🚀 Deployment Steps

### Step 1: Deploy Infrastructure

```bash
# Deploy the CDK stack
npx cdk deploy
```

**Expected Output:**
```
✅  RepositorytoS3Stack

Outputs:
RepositorytoS3Stack.WebhookEndpoint = https://[api-id].execute-api.[region].amazonaws.com/prod/webhook
```

### Step 2: Configure GitHub PAT

```bash
# Add your GitHub Personal Access Token to Secrets Manager
aws secretsmanager put-secret-value \
  --secret-id github/pat \
  --secret-string "your-github-personal-access-token"
```

### Step 3: Setup GitHub Webhook

1. **Go to your GitHub repository**
2. **Navigate to Settings → Webhooks**
3. **Click "Add webhook"**
4. **Configure the webhook:**
   - **Payload URL**: `https://[api-id].execute-api.[region].amazonaws.com/prod/webhook`
   - **Content type**: `application/json`
   - **Secret**: (leave blank for now)
   - **Events**: Select "Just the push event"
   - **Active**: ✓

5. **Click "Add webhook"**

## 🧪 Testing the Deployment

### 1. Test the Webhook Endpoint

```bash
# Test with a sample payload
curl -X POST https://[api-id].execute-api.[region].amazonaws.com/prod/webhook \
  -H "Content-Type: application/json" \
  -d '{
    "ref": "refs/heads/main",
    "repository": {
      "name": "test-repo",
      "owner": {
        "name": "test-owner"
      }
    }
  }'
```

**Expected Response:**
```json
{
  "statusCode": 200,
  "body": "Snapshot backup complete"
}
```

### 2. Trigger a Real Push Event

1. **Make a change to your repository**
2. **Commit and push to main or develop branch**
3. **Check CloudWatch logs for Lambda execution**
4. **Verify S3 bucket contains the backup file**

### 3. Monitor the Deployment

```bash
# Check CloudWatch logs
aws logs describe-log-groups --log-group-name-prefix "/aws/lambda/RepositorytoS3Stack"

# Get recent Lambda logs
aws logs tail /aws/lambda/RepositorytoS3Stack-RepoToS3Lambda --follow
```

## 🔧 Configuration Options

### Environment Variables

You can customize the deployment by modifying the CDK stack:

```typescript
// In lib/repositoryto_s3-stack.ts
const repoToS3Lambda = new lambda.Function(this, 'RepoToS3Lambda', {
  // ... existing configuration
  memorySize: 2048, // Increase memory if needed
  timeout: cdk.Duration.minutes(10), // Increase timeout if needed
  environment: {
    BUCKET_NAME: bucket.bucketName,
    GITHUB_PAT_SECRET_ARN: githubPatSecret.secretArn,
    // Add custom environment variables here
  },
});
```

### S3 Bucket Configuration

```typescript
const bucket = new s3.Bucket(this, 'RepoZipsBucket', {
  removalPolicy: cdk.RemovalPolicy.RETAIN, // Keep bucket after stack deletion
  autoDeleteObjects: false, // Don't auto-delete objects
  versioned: true, // Enable versioning
  lifecycleRules: [
    {
      expiration: cdk.Duration.days(90), // Delete objects after 90 days
    },
  ],
});
```

## 🔒 Security Considerations

### IAM Permissions

Ensure your AWS user has these permissions:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "cloudformation:*",
        "s3:*",
        "lambda:*",
        "apigateway:*",
        "secretsmanager:*",
        "logs:*",
        "iam:*"
      ],
      "Resource": "*"
    }
  ]
}
```

### Production Security

For production deployments:

1. **Enable CloudTrail** for audit logging
2. **Use VPC** for Lambda function (if needed)
3. **Enable WAF** on API Gateway
4. **Rotate GitHub PAT** regularly
5. **Monitor CloudWatch metrics** for anomalies

## 🔄 Updating the Deployment

### Code Changes

```bash
# After making code changes
cd lambda
mvn clean package -DskipTests
cd ..
npx cdk deploy
```

### Infrastructure Changes

```bash
# Modify CDK code and deploy
npx cdk deploy
```

### Configuration Changes

```bash
# Update GitHub PAT
aws secretsmanager put-secret-value \
  --secret-id github/pat \
  --secret-string "new-github-pat"

# Update other secrets as needed
aws secretsmanager update-secret \
  --secret-id github/pat \
  --description "Updated GitHub PAT"
```

## 🗑️ Cleanup

### Destroy the Stack

```bash
# Remove all AWS resources
npx cdk destroy
```

**Warning**: This will delete all resources including the S3 bucket and its contents.

### Manual Cleanup

If CDK destroy fails, manually delete:

1. **S3 Bucket**: Delete all objects and the bucket
2. **Lambda Function**: Delete the function and its log group
3. **API Gateway**: Delete the REST API
4. **Secrets Manager**: Delete the secret
5. **CloudWatch Logs**: Delete log groups
6. **IAM Roles**: Delete roles created by CDK

## 🐛 Troubleshooting

### Common Issues

#### 1. CDK Bootstrap Error

```bash
# Error: CDK toolkit stack not found
npx cdk bootstrap
```

#### 2. Lambda Deployment Error

```bash
# Check if JAR file exists
ls -la lambda/target/lambda-1.0-SNAPSHOT.jar

# Rebuild if missing
cd lambda && mvn clean package && cd ..
```

#### 3. Permission Denied

```bash
# Check AWS credentials
aws sts get-caller-identity

# Verify IAM permissions
aws iam get-user
```

#### 4. Webhook Not Triggering

1. **Check API Gateway logs**
2. **Verify webhook URL is correct**
3. **Test endpoint manually**
4. **Check Lambda logs for errors**

### Debug Commands

```bash
# Check CDK stack status
npx cdk diff

# View CloudFormation template
npx cdk synth

# Check Lambda function
aws lambda get-function --function-name RepositorytoS3Stack-RepoToS3Lambda

# Check API Gateway
aws apigateway get-rest-apis

# Check S3 bucket
aws s3 ls s3://[bucket-name]
```

## 📊 Monitoring

### CloudWatch Dashboards

Create a custom dashboard to monitor:

- Lambda invocation metrics
- API Gateway request metrics
- S3 bucket metrics
- Error rates and latency

### Alerts

Set up CloudWatch alarms for:

- Lambda errors > 0
- API Gateway 5xx errors
- Lambda duration > 4 minutes
- S3 bucket size thresholds

## 📚 Additional Resources

- [AWS CDK Workshop](https://cdkworkshop.com/)
- [AWS Lambda Java Guide](https://docs.aws.amazon.com/lambda/latest/dg/java-programming-model.html)
- [GitHub Webhooks Documentation](https://docs.github.com/en/developers/webhooks-and-events/webhooks)
- [AWS CloudFormation Documentation](https://docs.aws.amazon.com/cloudformation/) 