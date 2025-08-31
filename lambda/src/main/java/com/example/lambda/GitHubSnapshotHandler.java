package com.example.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class GitHubSnapshotHandler
        implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        context.getLogger().log("Received event\n");

        // --- Parse webhook ---
        String body = event.getBody();
        String branch;
        String repoName;
        String owner;
        try {
            JsonNode root = objectMapper.readTree(body);
            String ref = root.path("ref").asText(); // e.g. refs/heads/main
            if (!ref.startsWith("refs/heads/")) {
                return response(400, "Invalid ref in payload");
            }
            branch = ref.substring("refs/heads/".length());

            repoName = root.path("repository").path("name").asText();
            owner = root.path("repository").path("owner").path("name").asText(); // For org repos
            if (owner == null || owner.isEmpty()) {
                owner = root.path("repository").path("owner").path("login").asText(); // For user repos
            }

            context.getLogger().log("Repo=" + repoName + ", Owner=" + owner + ", Branch=" + branch + "\n");
        } catch (Exception e) {
            context.getLogger().log("Error parsing webhook payload: " + e.getMessage() + "\n");
            return response(400, "Invalid payload");
        }

        // --- Only backup main/develop ---
        if (!"main".equals(branch) && !"develop".equals(branch)) {
            context.getLogger().log("Skipping branch: " + branch + "\n");
            return response(200, "Branch not handled");
        }

        // --- Fetch GitHub PAT ---
        String secretArn = System.getenv("GITHUB_PAT_SECRET_ARN");
        String githubPat = fetchSecret(secretArn);
        context.getLogger().log("Fetched PAT from Secrets Manager\n");

        // --- Build GitHub API request ---
        String zipballUrl = String.format("https://api.github.com/repos/%s/%s/zipball/%s", owner, repoName, branch);
        String bucketName = System.getenv("BUCKET_NAME");
        String s3Key = repoName + "-" + branch + "-" + System.currentTimeMillis() + ".zip";

        try {
            // Call GitHub API
            HttpURLConnection conn = (HttpURLConnection) new URL(zipballUrl).openConnection();
            conn.setRequestProperty("Authorization", "token " + githubPat);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "lambda-snapshot-backup");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.connect();

            int status = conn.getResponseCode();
            if (status != 200) {
                String errorBody = new String(conn.getErrorStream().readAllBytes());
                context.getLogger().log("GitHub API error: " + status + " - " + errorBody);
                return response(502, "GitHub API error: " + status);
            }

            // Stream to S3
            try (InputStream in = conn.getInputStream();
                    S3Client s3 = S3Client.builder()
                            .httpClientBuilder(UrlConnectionHttpClient.builder())
                            .region(Region.of(System.getenv("AWS_REGION")))
                            .build()) {

                long contentLength = conn.getContentLengthLong();
                s3.putObject(
                        PutObjectRequest.builder()
                                .bucket(bucketName)
                                .key(s3Key)
                                .build(),
                        RequestBody.fromInputStream(in, contentLength == -1 ? in.available() : contentLength));

            }

            context.getLogger().log("Uploaded snapshot to S3: " + s3Key + "\n");
        } catch (Exception e) {
            context.getLogger().log("Error fetching/uploading snapshot: " + e.getMessage() + "\n");
            return response(500, "Snapshot backup error");
        }

        return response(200, "Snapshot backup complete");
    }

    // --- Fetch secret from Secrets Manager ---
    protected String fetchSecret(String secretArn) {
        String region = System.getenv("AWS_REGION");
        SecretsManagerClient client = SecretsManagerClient.builder()
                .region(Region.of(region))
                .build();
        GetSecretValueResponse res = client.getSecretValue(
                GetSecretValueRequest.builder().secretId(secretArn).build());
        return res.secretString();
    }

    // --- Simple API Gateway Response ---
    private APIGatewayProxyResponseEvent response(int code, String body) {
        return new APIGatewayProxyResponseEvent().withStatusCode(code).withBody(body);
    }
}
