import * as cdk from 'aws-cdk-lib';
import { Construct } from 'constructs';
import * as s3 from 'aws-cdk-lib/aws-s3';
import * as secretsmanager from 'aws-cdk-lib/aws-secretsmanager';
import * as lambda from 'aws-cdk-lib/aws-lambda';
import * as apigateway from 'aws-cdk-lib/aws-apigateway';
import * as iam from 'aws-cdk-lib/aws-iam';
import * as logs from 'aws-cdk-lib/aws-logs';

export class RepositorytoS3Stack extends cdk.Stack {
  constructor(scope: Construct, id: string, props?: cdk.StackProps) {
    super(scope, id, props);

    // 1. S3 bucket for storing ZIP files of the GitHub repository
    //    - removalPolicy: DESTROY means the bucket will be deleted when the stack is destroyed (for dev/testing)
    //    - autoDeleteObjects: true allows all objects to be deleted with the bucket (for dev/testing)
    //    - For production, use RETAIN and false for these options
    const bucket = new s3.Bucket(this, 'RepoZipsBucket', {
      removalPolicy: cdk.RemovalPolicy.DESTROY, // Remove bucket on stack deletion
      autoDeleteObjects: true, // Delete all objects with the bucket
    });

    // 2. Secrets Manager secret to securely store your GitHub Personal Access Token (PAT)
    //    - secretName: the name you will use to reference this secret
    //    - description: a human-readable description
    const githubPatSecret = new secretsmanager.Secret(this, 'GitHubPATSecret', {
      secretName: 'github/pat',
      description: 'GitHub Personal Access Token for Lambda',
    });

    // Lambda log group retention
    const lambdaLogRetention = logs.RetentionDays.ONE_WEEK;

    // 3. Lambda function (Java 17)
    //    - runtime: specifies Java 17
    //    - handler: the fully qualified class and method (Class::method) for Lambda entry point
    //    - code: JAR file from the lambda/target directory
    //    - memorySize/timeout: resource limits for the function
    //    - environment: pass bucket name and secret ARN to Lambda as environment variables
    const repoToS3Lambda = new lambda.Function(this, 'RepoToS3Lambda', {
      runtime: lambda.Runtime.JAVA_17, // Java 17 runtime
      handler: 'com.example.lambda.GitHubSnapshotHandler::handleRequest', // Handler class and method
      code: lambda.Code.fromAsset('lambda/target/lambda-1.0-SNAPSHOT.jar'), // JAR file
      memorySize: 1024, // 1 GB RAM
      timeout: cdk.Duration.minutes(5), // 5 minute timeout
      environment: {
        BUCKET_NAME: bucket.bucketName, // S3 bucket name
        GITHUB_PAT_SECRET_ARN: githubPatSecret.secretArn, // Secret ARN
      },
      logRetention: lambdaLogRetention,
    });

    // 4. Grant Lambda permissions to write to S3 and read the secret
    bucket.grantPut(repoToS3Lambda); // Allow Lambda to upload files to S3
    githubPatSecret.grantRead(repoToS3Lambda); // Allow Lambda to read the GitHub PAT

    // 5. (Optional) Add extra permissions if Lambda needs to invoke other Lambdas or use git CLI
    //    - This is a placeholder; you may not need this for your use case
    repoToS3Lambda.addToRolePolicy(new iam.PolicyStatement({
      actions: ['lambda:InvokeFunction'],
      resources: ['*'],
    }));

    // API Gateway access log group
    const apiLogGroup = new logs.LogGroup(this, 'ApiAccessLogs', {
      retention: logs.RetentionDays.ONE_WEEK,
    });

    // 6. API Gateway REST API with access logging
    //    - Creates a public HTTP API
    //    - restApiName/description: for identification
    //    - deployOptions: sets the stage name (e.g., prod)
    const api = new apigateway.RestApi(this, 'RepoWebhookApi', {
      restApiName: 'Repo Webhook Service',
      description: 'Receives GitHub webhook events and triggers Lambda.',
      deployOptions: {
        stageName: 'prod',
        accessLogDestination: new apigateway.LogGroupLogDestination(apiLogGroup),
        accessLogFormat: apigateway.AccessLogFormat.jsonWithStandardFields(),
      },
    });

    // 7. Add a POST /webhook endpoint to the API
    //    - This is the URL GitHub will call on push events
    //    - The endpoint triggers the Lambda function
    const webhook = api.root.addResource('webhook');
    webhook.addMethod('POST', new apigateway.LambdaIntegration(repoToS3Lambda));

    // Explicitly grant API Gateway permission to invoke the Lambda
    repoToS3Lambda.addPermission('ApiGatewayInvokePermission', {
      principal: new iam.ServicePrincipal('apigateway.amazonaws.com'),
      action: 'lambda:InvokeFunction',
      sourceArn: `${api.arnForExecuteApi('POST', '/webhook', 'prod')}`,
    });

    // 8. Output the API endpoint URL after deployment
    //    - You will use this URL as the webhook in your GitHub repo settings
    new cdk.CfnOutput(this, 'WebhookEndpoint', {
      value: `${api.url}webhook`,
      description: 'Public API Gateway endpoint for GitHub webhook',
    });
  }
}
