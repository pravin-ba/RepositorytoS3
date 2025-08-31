package com.example.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class GitHubSnapshotHandlerTest {

    private GitHubSnapshotHandler handler;
    private Context mockContext;
    private LambdaLogger mockLogger;

    @Before
    public void setUp() {
        // Clean up /tmp/repo and /tmp/repo-develop before each test
        deleteIfExists("/tmp/repo");
        deleteIfExists("/tmp/repo-develop");
        deleteIfExists("/tmp/repo.zip");
        deleteIfExists("/tmp/repo-develop.zip");
        handler = new GitHubSnapshotHandler() {
            @Override
            protected String fetchSecret(String secretArn) {
                return "dummy-pat";
            }
            
        };
        mockContext = mock(Context.class);
        mockLogger = mock(LambdaLogger.class);
        when(mockContext.getLogger()).thenReturn(mockLogger);
        System.setProperty("BUCKET_NAME", "dummy-bucket");
        System.setProperty("AWS_REGION", "us-east-1");
    }

    private void deleteIfExists(String path) {
        java.io.File file = new java.io.File(path);
        if (file.exists()) {
            if (file.isDirectory()) {
                for (java.io.File child : file.listFiles()) {
                    deleteIfExists(child.getAbsolutePath());
                }
            }
            file.delete();
        }
    }

    @Test
    public void testMainBranchTriggersProcessing() {
        String payload = "{ \"ref\": \"refs/heads/main\", \"repository\": { \"clone_url\": \"https://github.com/test/repo.git\", \"name\": \"repo\" } }";
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent().withBody(payload);
        APIGatewayProxyResponseEvent response = handler.handleRequest(event, mockContext);
        assertEquals(200, (int) response.getStatusCode());
        assertEquals("Snapshot backup complete", response.getBody());
    }

    @Test
    public void testDevelopBranchTriggersProcessing() {
        String payload = "{ \"ref\": \"refs/heads/develop\", \"repository\": { \"clone_url\": \"https://github.com/test/repo.git\", \"name\": \"repo\" } }";
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent().withBody(payload);
        APIGatewayProxyResponseEvent response = handler.handleRequest(event, mockContext);
        assertEquals(200, (int) response.getStatusCode());
        assertEquals("Snapshot backup complete", response.getBody());
    }

    @Test
    public void testOtherBranchIsIgnored() {
        String payload = "{ \"ref\": \"refs/heads/feature-branch\", \"repository\": { \"clone_url\": \"https://github.com/test/repo.git\", \"name\": \"repo\" } }";
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent().withBody(payload);
        APIGatewayProxyResponseEvent response = handler.handleRequest(event, mockContext);
        assertEquals(200, (int) response.getStatusCode());
        assertTrue(response.getBody().contains("Branch not handled"));
    }

    @Test
    public void testInvalidPayloadReturns400() {
        String payload = "not a valid json";
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent().withBody(payload);
        APIGatewayProxyResponseEvent response = handler.handleRequest(event, mockContext);
        assertEquals(400, (int) response.getStatusCode());
        assertTrue(response.getBody().contains("Invalid payload"));
    }
} 