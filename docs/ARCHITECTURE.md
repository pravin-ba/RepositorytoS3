# 🏗️ Architecture Documentation

This document provides a detailed overview of the GitHub Repository to S3 Backup Service architecture.

## 🎯 System Overview

The system automatically backs up GitHub repositories to Amazon S3 whenever code is pushed to the `main` or `develop` branches. It uses a serverless architecture built entirely on AWS services.

## 🔄 Data Flow

```
GitHub Repository
       ↓
   Push Event
       ↓
  GitHub Webhook
       ↓
   API Gateway
       ↓
   Lambda Function
       ↓
  GitHub Zipball API
       ↓
   S3 Bucket
```

## 🧩 Component Architecture

### 1. API Gateway (REST API)

**Purpose**: Receives GitHub webhook events and routes them to the Lambda function.

**Configuration**:
- **Type**: REST API
- **Stage**: `prod`
- **Endpoint**: `/webhook` (POST)
- **Access Logging**: Enabled with JSON format
- **Log Retention**: 7 days

**Security**:
- Public endpoint (GitHub needs access)
- No authentication required (GitHub webhook validation handled in Lambda)

### 2. Lambda Function (Java 17)

**Purpose**: Processes webhook events, fetches repository snapshots, and uploads them to S3.

**Configuration**:
- **Runtime**: Java 17
- **Memory**: 1024 MB
- **Timeout**: 5 minutes
- **Handler**: `com.example.lambda.GitHubSnapshotHandler::handleRequest`

**Environment Variables**:
- `BUCKET_NAME`: S3 bucket name for storing snapshots
- `GITHUB_PAT_SECRET_ARN`: ARN of the Secrets Manager secret containing GitHub PAT

**IAM Permissions**:
- `s3:PutObject` on the S3 bucket
- `secretsmanager:GetSecretValue` on the GitHub PAT secret
- `logs:CreateLogGroup`, `logs:CreateLogStream`, `logs:PutLogEvents` for CloudWatch

### 3. S3 Bucket

**Purpose**: Stores repository snapshot ZIP files.

**Configuration**:
- **Lifecycle**: Objects deleted when stack is destroyed (development)
- **Versioning**: Disabled
- **Encryption**: Server-side encryption enabled
- **Access**: Private (only Lambda can access)

**Naming Convention**:
- Format: `{repo-name}-{branch}-{timestamp}.zip`
- Example: `my-repo-main-1703123456789.zip`

### 4. Secrets Manager

**Purpose**: Securely stores the GitHub Personal Access Token.

**Configuration**:
- **Secret Name**: `github/pat`
- **Description**: GitHub Personal Access Token for Lambda
- **Rotation**: Manual (user must update token)

**Security**:
- Encrypted at rest
- Access controlled via IAM
- Only Lambda function can read

### 5. CloudWatch Logs

**Purpose**: Provides comprehensive logging for monitoring and debugging.

**Log Groups**:
- **Lambda Logs**: `/aws/lambda/RepositorytoS3Stack-RepoToS3Lambda`
- **API Gateway Logs**: `/aws/apigateway/RepositorytoS3Stack-RepoWebhookApi`

**Retention**: 7 days (configurable)

## 🔐 Security Architecture

### Authentication & Authorization

1. **GitHub Webhook Validation**: Lambda validates webhook payload (future enhancement)
2. **IAM Roles**: Least privilege access for all components
3. **Secrets Management**: GitHub PAT stored securely in Secrets Manager
4. **Network Security**: All communication over HTTPS

### Data Protection

1. **Encryption at Rest**: S3 bucket and Secrets Manager encrypted
2. **Encryption in Transit**: All API calls use HTTPS
3. **Access Control**: IAM policies restrict access to resources

## 📊 Monitoring & Observability

### CloudWatch Metrics

**Lambda Metrics**:
- Invocation count
- Duration
- Error count
- Throttle count

**API Gateway Metrics**:
- Request count
- Latency
- 4xx/5xx error rates

**S3 Metrics**:
- Bucket size
- Object count
- Request count

### CloudWatch Logs

**Lambda Logs**:
- Function execution logs
- Error details
- Performance metrics

**API Gateway Logs**:
- Request/response details
- Client IP addresses
- Response times

## 🔄 Event Processing Flow

### 1. Webhook Reception

```mermaid
sequenceDiagram
    participant GH as GitHub
    participant AG as API Gateway
    participant L as Lambda
    participant SM as Secrets Manager
    participant S3 as S3 Bucket

    GH->>AG: POST /webhook (push event)
    AG->>L: Invoke Lambda
    L->>L: Parse webhook payload
    L->>L: Validate branch (main/develop)
    L->>SM: Get GitHub PAT
    L->>GH: Call Zipball API
    GH->>L: Return ZIP stream
    L->>S3: Upload ZIP file
    L->>AG: Return success response
    AG->>GH: 200 OK
```

### 2. Error Handling

- **Invalid Payload**: Returns 400 Bad Request
- **Unsupported Branch**: Returns 200 OK (ignored)
- **GitHub API Error**: Returns 502 Bad Gateway
- **S3 Upload Error**: Returns 500 Internal Server Error
- **Secrets Manager Error**: Returns 500 Internal Server Error

## 🚀 Deployment Architecture

### CDK Stack Structure

```
RepositorytoS3Stack
├── RepoZipsBucket (S3)
├── GitHubPATSecret (Secrets Manager)
├── RepoToS3Lambda (Lambda Function)
├── RepoWebhookApi (API Gateway)
│   └── /webhook (Resource)
│       └── POST (Method)
├── ApiAccessLogs (CloudWatch Log Group)
└── Lambda Log Group (CloudWatch)
```

### Deployment Process

1. **CDK Bootstrap** (first time only)
2. **CDK Deploy**:
   - Creates/updates CloudFormation stack
   - Builds and uploads Lambda JAR
   - Creates all AWS resources
   - Outputs API Gateway endpoint

## 🔧 Configuration Management

### Environment-Specific Settings

**Development**:
- S3 bucket auto-deletes objects
- Log retention: 7 days
- Stack removal policy: DESTROY

**Production**:
- S3 bucket retains objects
- Log retention: 30+ days
- Stack removal policy: RETAIN

### Scalability Considerations

- **Lambda**: Auto-scales based on concurrent requests
- **API Gateway**: Handles thousands of requests per second
- **S3**: Virtually unlimited storage
- **Secrets Manager**: No scaling concerns

## 🛠️ Development & Testing

### Local Development

1. **CDK Synthesis**: `npx cdk synth`
2. **Unit Testing**: `mvn test`
3. **Manual Testing**: Use sample webhook payloads

### Testing Strategy

1. **Unit Tests**: Mock external dependencies
2. **Integration Tests**: Test complete flow
3. **Load Testing**: Test with multiple concurrent requests
4. **Security Testing**: Validate IAM permissions

## 🔮 Future Enhancements

### Planned Features

1. **Webhook Signature Validation**: Verify GitHub webhook authenticity
2. **Branch Filtering**: Configurable branch patterns
3. **Compression Options**: Different compression algorithms
4. **Retention Policies**: Automatic cleanup of old snapshots
5. **Notifications**: SNS/SQS for backup completion alerts

### Scalability Improvements

1. **Multi-Region Deployment**: Global availability
2. **CDN Integration**: Faster snapshot downloads
3. **Database Integration**: Track backup history
4. **Monitoring Dashboard**: Custom CloudWatch dashboards

## 📚 References

- [AWS CDK Documentation](https://docs.aws.amazon.com/cdk/)
- [AWS Lambda Java Documentation](https://docs.aws.amazon.com/lambda/latest/dg/java-programming-model.html)
- [GitHub Webhooks Documentation](https://docs.github.com/en/developers/webhooks-and-events/webhooks)
- [GitHub Zipball API](https://docs.github.com/en/rest/repos/contents#download-a-repository-archive-zip) 