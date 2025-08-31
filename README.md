# 🚀 GitHub Repository to S3 Backup Service

[![AWS CDK](https://img.shields.io/badge/AWS%20CDK-TypeScript-blue)](https://aws.amazon.com/cdk/)
[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.java.net/)
[![AWS Lambda](https://img.shields.io/badge/AWS%20Lambda-Java%2017-yellow)](https://aws.amazon.com/lambda/)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)
[![CI/CD](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-blue)](.github/workflows/ci.yml)

A full-stack AWS application that automatically backs up GitHub repositories to S3 when code is pushed to main or develop branches. Built with AWS CDK (TypeScript) and Java Lambda.

## 🏗️ Architecture

```
GitHub Push Event → API Gateway → Lambda Function → S3 Bucket
                      ↓
                Secrets Manager (GitHub PAT)
```

### Components:
- **AWS CDK (TypeScript)**: Infrastructure as Code
- **API Gateway**: Webhook endpoint for GitHub events
- **Lambda Function (Java 17)**: Processes webhooks and fetches repository snapshots
- **S3 Bucket**: Stores repository ZIP files
- **Secrets Manager**: Securely stores GitHub Personal Access Token
- **CloudWatch Logs**: Comprehensive logging for monitoring

## ✨ Features

- 🔄 **Automatic Backup**: Triggers on push to `main` or `develop` branches
- 🔒 **Secure**: Uses AWS Secrets Manager for GitHub PAT storage
- 📦 **Efficient**: Uses GitHub Zipball API for direct streaming to S3
- 🚀 **Serverless**: Fully managed AWS services
- 📊 **Monitored**: CloudWatch logging and API Gateway access logs
- 🏗️ **Infrastructure as Code**: Complete CDK deployment

## 🛠️ Tech Stack

- **Infrastructure**: AWS CDK (TypeScript)
- **Runtime**: AWS Lambda (Java 17)
- **Storage**: Amazon S3
- **API**: Amazon API Gateway
- **Security**: AWS Secrets Manager
- **Monitoring**: CloudWatch Logs
- **Build Tool**: Maven
- **Testing**: JUnit 5 + Mockito

## 📋 Prerequisites

- AWS CLI configured with appropriate permissions
- Node.js 18+ and npm
- Java 17 JDK
- Maven 3.6+
- GitHub Personal Access Token with `repo` scope

## 🚀 Quick Start

### 1. Clone and Setup

```bash
git clone <your-repo-url>
cd RepositorytoS3
npm install
```

### 2. Build Lambda

```bash
cd lambda
mvn clean package -DskipTests
cd ..
```

### 3. Deploy Infrastructure

```bash
npx cdk bootstrap  # First time only
npx cdk deploy
```

### 4. Configure GitHub PAT

```bash
aws secretsmanager put-secret-value \
  --secret-id github/pat \
  --secret-string "your-github-personal-access-token"
```

### 5. Setup GitHub Webhook

1. Go to your GitHub repository → Settings → Webhooks
2. Add webhook URL: `https://[api-id].execute-api.[region].amazonaws.com/prod/webhook`
3. Content type: `application/json`
4. Events: Select "Just the push event"

## 📁 Project Structure

```
RepositorytoS3/
├── lib/
│   └── repositoryto_s3-stack.ts    # CDK infrastructure definition
├── lambda/
│   ├── src/main/java/com/example/lambda/
│   │   └── GitHubSnapshotHandler.java  # Lambda handler
│   ├── src/test/java/com/example/lambda/
│   │   └── GitHubSnapshotHandlerTest.java  # Unit tests
│   ├── pom.xml                     # Maven dependencies
│   └── Dockerfile                  # Docker config (optional)
├── cdk.json                        # CDK configuration
├── package.json                    # Node.js dependencies
└── README.md                       # This file
```

## 🔧 Configuration

### Environment Variables

The Lambda function uses these environment variables:
- `BUCKET_NAME`: S3 bucket for storing repository snapshots
- `GITHUB_PAT_SECRET_ARN`: ARN of the Secrets Manager secret containing GitHub PAT

### Lambda Configuration

- **Runtime**: Java 17
- **Memory**: 1024 MB
- **Timeout**: 5 minutes
- **Handler**: `com.example.lambda.GitHubSnapshotHandler::handleRequest`

## 🧪 Testing

### Unit Tests

```bash
cd lambda
mvn test
```

### Manual Testing

Test the webhook endpoint with a sample payload:

```bash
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

## 📊 Monitoring

### CloudWatch Logs

- **Lambda Logs**: `/aws/lambda/RepositorytoS3Stack-RepoToS3Lambda`
- **API Gateway Logs**: `/aws/apigateway/RepositorytoS3Stack-RepoWebhookApi`

### Key Metrics

- Lambda invocation count and duration
- API Gateway request count and latency
- S3 bucket storage usage
- Error rates and 4xx/5xx responses

## 🔒 Security

- GitHub PAT stored in AWS Secrets Manager
- IAM roles with least privilege access
- API Gateway with proper authentication
- S3 bucket with appropriate access controls

## 🚀 Deployment

### Development

```bash
npx cdk deploy
```

### Production

```bash
npx cdk deploy --require-approval never
```

### Cleanup

```bash
npx cdk destroy
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📝 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- AWS CDK for infrastructure as code
- GitHub API for repository access
- AWS Lambda for serverless compute
- Maven for Java dependency management

## 📞 Support

For questions or issues:
- Create an issue in this repository
- Check CloudWatch logs for debugging
- Review AWS CDK documentation

---

⭐ **Star this repository if you find it helpful!**
