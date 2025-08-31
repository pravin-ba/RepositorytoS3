# Use the official AWS Lambda Java 17 base image
FROM public.ecr.aws/lambda/java:17

# Copy fat jar
COPY target/lambda-1.0-SNAPSHOT.jar ${LAMBDA_TASK_ROOT}/lib/

# Command is handler (no .jar)
CMD ["com.example.lambda.GitHubSnapshotHandler::handleRequest"]
