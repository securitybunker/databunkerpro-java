package org.databunker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.databunker.options.BasicOptions;
import org.databunker.options.FileOptions;
import org.databunker.options.SharedRecordOptions;
import org.databunker.options.TokenOptions;

import static org.junit.Assert.*;

public class DatabunkerproApiTest {
    private DatabunkerproApi api;
    private static final String API_URL = "https://pro.databunker.org";
    private static String tenantName;
    private static String apiToken;
    private static boolean serverAvailable = false;
    private static final Random random = new Random();

    @BeforeClass
    public static void setUpBeforeClass() throws IOException {
        // Fetch tenant credentials from DatabunkerPro test environment
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpGet request = new HttpGet("https://databunker.org/api/newtenant.php");
            try (CloseableHttpResponse response = httpClient.execute(request)) {
                HttpEntity entity = response.getEntity();
                String responseString = EntityUtils.toString(entity);
                ObjectMapper mapper = new ObjectMapper();
                Map<String, Object> data = mapper.readValue(responseString, Map.class);
                
                if (data != null && "ok".equals(data.get("status"))) {
                    tenantName = (String) data.get("tenantname");
                    apiToken = (String) data.get("xtoken");
                    serverAvailable = true;
                    System.out.println("\nSuccessfully connected to DatabunkerPro server");
                    System.out.println("Tenant: " + tenantName);
                    System.out.println("API URL: " + API_URL);
                }
            }
        } catch (Exception e) {
            serverAvailable = false;
            System.out.println("\nFailed to connect to DatabunkerPro server: " + e.getMessage());
        }
    }

    @Before
    public void setUp() throws IOException {
        if (!serverAvailable) {
            throw new RuntimeException("DatabunkerPro server is not available or credentials could not be obtained");
        }
        api = new DatabunkerproApi(API_URL, apiToken, tenantName);
    }

    @After
    public void tearDown() throws IOException {
        if (api != null) {
            api.close();
        }
    }

    @Test
    public void testCreateUser() throws IOException {
        System.out.println("\nTesting user creation...");
        Map<String, Object> userData = Map.of(
            "email", "test" + random.nextInt(1000000) + "@example.com",
            "name", "Test User " + random.nextInt(1000000),
            "phone", String.valueOf(random.nextInt(1000000))
        );
        Map<String, Object> result = api.createUser(userData, null, null);
        assertNotNull(result);
        assertEquals("ok", result.get("status"));
        assertNotNull(result.get("token"));
        System.out.println("Created user with email: " + userData.get("email"));
    }

    @Test
    public void testGetUser() throws IOException {
        System.out.println("\nTesting user retrieval...");
        String email = "test" + random.nextInt(1000000) + "@example.com";
        Map<String, Object> userData = Map.of(
            "email", email,
            "name", "Test User " + random.nextInt(1000000),
            "phone", String.valueOf(random.nextInt(1000000))
        );
        api.createUser(userData, null, null);
        
        Map<String, Object> result = api.getUser("email", email, null);
        assertNotNull(result);
        assertEquals("ok", result.get("status"));
        assertNotNull(result.get("profile"));
        System.out.println("Retrieved user with email: " + email);
    }

    @Test
    public void testUpdateUser() throws IOException {
        System.out.println("\nTesting user update...");
        String email = "test" + random.nextInt(1000000) + "@example.com";
        Map<String, Object> userData = Map.of(
            "email", email,
            "name", "Test User " + random.nextInt(1000000),
            "phone", String.valueOf(random.nextInt(1000000))
        );
        api.createUser(userData, null, null);
        
        Map<String, Object> updateData = Map.of(
            "name", "Updated Test User",
            "phone", "+9876543210"
        );
        Map<String, Object> result = api.updateUser("email", email, updateData, null);
        assertNotNull(result);
        assertEquals("ok", result.get("status"));
        
        // Verify the update
        Map<String, Object> updatedUser = api.getUser("email", email, null);
        assertEquals(updateData.get("name"), ((Map<String, Object>)updatedUser.get("profile")).get("name"));
        assertEquals(updateData.get("phone"), ((Map<String, Object>)updatedUser.get("profile")).get("phone"));
        System.out.println("Updated user with email: " + email);
        System.out.println("New name: " + updateData.get("name"));
        System.out.println("New phone: " + updateData.get("phone"));
    }

    @Test
    public void testGetUserHTMLReport() throws IOException {
        System.out.println("\nTesting user HTML report generation...");
        String email = "test" + random.nextInt(1000000) + "@example.com";
        Map<String, Object> userData = Map.of(
            "email", email,
            "name", "Test User " + random.nextInt(1000000),
            "phone", String.valueOf(random.nextInt(1000000))
        );
        api.createUser(userData, null, null);

        // The test tenant is not the main tenant, and only the main tenant may call this API
        Map<String, Object> result = api.getUserHTMLReport("email", email, null);
        assertNotNull(result);
        assertEquals("error", result.get("status"));
        assertEquals("Only the main tenant can use this API", result.get("message"));
        System.out.println("HTML report refused for a non-main tenant, as expected");
    }

    // @Test
    // public void testGetUserReport() throws IOException {
    //     System.out.println("\nTesting user report generation...");
    //     String email = "test" + random.nextInt(1000000) + "@example.com";
    //     Map<String, Object> userData = Map.of(
    //         "email", email,
    //         "name", "Test User " + random.nextInt(1000000),
    //         "phone", String.valueOf(random.nextInt(1000000))
    //     );
    //     api.createUser(userData, null, null);

    //     Map<String, Object> result = api.getUserReport("email", email, null);
    //     System.out.println("Full Response: " + result);
    //     assertNotNull(result);
    //     assertEquals("ok", result.get("status"));
    //     assertNotNull(result.get("report"));
    //     System.out.println("Successfully generated report for user: " + email);
    // }

    @Test
    public void testSessionManagement() throws IOException {
        System.out.println("\nTesting session management...");
        String sessionuuid = java.util.UUID.randomUUID().toString();
        Map<String, Object> sessionData = Map.of(
            "userid", "test-user-" + random.nextInt(1000000),
            "ip", "127.0.0.1",
            "useragent", "Test Browser"
        );

        // Create/Update session with options
        BasicOptions options = new BasicOptions.Builder()
            .slidingtime("1h")
            .finaltime("24h")
            .build();
        Map<String, Object> upsertResult = api.upsertSession(sessionuuid, sessionData, options, null);
        assertNotNull(upsertResult);
        assertEquals("ok", upsertResult.get("status"));
        System.out.println("\nSession Upsert Result:");
        System.out.println("Status: " + upsertResult.get("status"));
        System.out.println("Session UUID: " + sessionuuid);
        System.out.println("Successfully created/updated session: " + sessionuuid);

        // Get session
        Map<String, Object> getResult = api.getSession(sessionuuid, null);
        assertNotNull(getResult);
        assertEquals("ok", getResult.get("status"));
        assertNotNull(getResult.get("sessiondata"));
        System.out.println("Successfully retrieved session: " + sessionuuid);

        // Delete session
        Map<String, Object> deleteResult = api.deleteSession(sessionuuid, null);
        assertNotNull(deleteResult);
        assertEquals("ok", deleteResult.get("status"));
        System.out.println("Successfully deleted session: " + sessionuuid);
    }

    @Test
    public void testGetSystemMetrics() throws IOException {
        System.out.println("\nTesting system metrics retrieval...");
        Map<String, Object> result = api.getSystemMetrics(null);
        assertNotNull(result);
        // Verify that we got some metrics
        assertFalse(result.isEmpty());
        // Check for some common metrics that should be present
        assertTrue(result.keySet().stream().anyMatch(key -> key.startsWith("http_requests_total")));
        System.out.println("Successfully retrieved system metrics");
        System.out.println("Metrics found: " + result.keySet());
    }

    @Test
    public void testParsePrometheusMetrics() throws IOException {
        System.out.println("\nTesting Prometheus metrics parsing...");
        String metricsText = "# HELP http_requests_total Total number of HTTP requests\n" +
                           "# TYPE http_requests_total counter\n" +
                           "http_requests_total{method=\"GET\",status=\"200\"} 100\n" +
                           "http_requests_total{method=\"POST\",status=\"200\"} 50\n" +
                           "# HELP cpu_usage CPU usage percentage\n" +
                           "# TYPE cpu_usage gauge\n" +
                           "cpu_usage 75.5";

        Map<String, Object> result = api.parsePrometheusMetrics(metricsText);
        assertNotNull(result);
        assertEquals(100.0, result.get("http_requests_total{method=\"GET\",status=\"200\"}"));
        assertEquals(50.0, result.get("http_requests_total{method=\"POST\",status=\"200\"}"));
        assertEquals(75.5, result.get("cpu_usage"));
        System.out.println("Successfully parsed Prometheus metrics");
    }

    @Test
    public void testSharedRecordManagement() throws IOException {
        System.out.println("\nTesting shared record management...");
        String email = "test" + random.nextInt(1000000) + "@example.com";
        Map<String, Object> userData = Map.of(
            "email", email,
            "name", "Test User " + random.nextInt(1000000),
            "phone", String.valueOf(random.nextInt(1000000))
        );
        api.createUser(userData, null, null);

        // Create shared record
        SharedRecordOptions options = new SharedRecordOptions.Builder()
            .fields("name,email")
            .partner("test-partner")
            .finaltime("1d")
            .build();
        Map<String, Object> createResult = api.createSharedRecord("email", email, options, null);
        assertNotNull(createResult);
        assertEquals("ok", createResult.get("status"));
        assertNotNull(createResult.get("recorduuid"));
        String recorduuid = (String) createResult.get("recorduuid");
        System.out.println("Successfully created shared record: " + recorduuid);

        // Get shared record
        Map<String, Object> getResult = api.getSharedRecord(recorduuid, null);
        assertNotNull(getResult);
        assertEquals("ok", getResult.get("status"));
        assertNotNull(getResult.get("data"));
        System.out.println("Successfully retrieved shared record: " + recorduuid);
    }

    @Test
    public void testFileManagement() throws IOException {
        System.out.println("\nTesting file management...");
        String email = "test" + random.nextInt(1000000) + "@example.com";
        Map<String, Object> userData = Map.of(
            "email", email,
            "name", "Test User " + random.nextInt(1000000),
            "phone", String.valueOf(random.nextInt(1000000))
        );
        api.createUser(userData, null, null);

        // Store a file
        String content = "file content " + random.nextInt(1000000);
        String filedata = Base64.getEncoder().encodeToString(content.getBytes(StandardCharsets.UTF_8));
        String filename = "notes" + random.nextInt(1000000) + ".txt";
        FileOptions options = FileOptions.builder()
            .mimetype("text/plain")
            .tags(Arrays.asList("kyc", "notes"))
            .finaltime("1d")
            .build();
        Map<String, Object> createResult = api.createFile("email", email, filename, filedata, options, null);
        assertNotNull(createResult);
        assertEquals("ok", createResult.get("status"));
        assertNotNull(createResult.get("fileuuid"));
        String fileuuid = (String) createResult.get("fileuuid");
        System.out.println("Successfully created file: " + fileuuid);

        // Get the file metadata by uuid; the content comes only with full
        Map<String, Object> getResult = api.getFile("email", email, fileuuid, null);
        assertNotNull(getResult);
        assertEquals("ok", getResult.get("status"));
        assertEquals(filename, getResult.get("filename"));
        assertEquals("text/plain", getResult.get("mimetype"));
        assertNull(getResult.get("filedata"));
        Map<String, Object> fullResult = api.getFile("email", email, fileuuid, null, null, true, null);
        assertEquals(content, new String(Base64.getDecoder().decode((String) fullResult.get("filedata")),
            StandardCharsets.UTF_8));
        System.out.println("Successfully retrieved file by uuid: " + fileuuid);

        // Download the decrypted content
        byte[] downloaded = api.downloadFile("email", email, fileuuid, null);
        assertEquals(content, new String(downloaded, StandardCharsets.UTF_8));

        // Get the same file by name and by tag
        Map<String, Object> byName = api.getFile("email", email, null, filename, null, false, null);
        assertNotNull(byName);
        assertEquals("ok", byName.get("status"));
        assertEquals(fileuuid, byName.get("fileuuid"));
        Map<String, Object> byTag = api.getFile("email", email, null, null, "kyc", false, null);
        assertEquals(fileuuid, byTag.get("fileuuid"));
        System.out.println("Successfully retrieved file by name: " + filename);

        // List all files of the user
        Map<String, Object> listResult = api.listUserFiles("email", email, null);
        assertNotNull(listResult);
        assertEquals("ok", listResult.get("status"));
        List<Map<String, Object>> files = (List<Map<String, Object>>) listResult.get("files");
        assertNotNull(files);
        assertEquals(1, files.size());
        assertEquals(fileuuid, files.get(0).get("fileuuid"));

        // List files filtered by a tag, and confirm a foreign tag matches nothing
        Map<String, Object> taggedResult = api.listUserFiles("email", email, "kyc", null);
        assertEquals("ok", taggedResult.get("status"));
        assertEquals(1, ((List<Map<String, Object>>) taggedResult.get("files")).size());
        Map<String, Object> otherTagResult = api.listUserFiles("email", email, "invoice", null);
        assertEquals("ok", otherTagResult.get("status"));
        assertTrue(((List<Map<String, Object>>) otherTagResult.get("files")).isEmpty());
        System.out.println("Successfully listed user files");

        // Add, delete and rename tags
        Map<String, Object> addResult = api.addFileTags("email", email, fileuuid, Arrays.asList("verified"), null);
        assertEquals("ok", addResult.get("status"));
        assertTrue(((List<String>) addResult.get("tags")).contains("verified"));
        Map<String, Object> delResult = api.deleteFileTags("email", email, fileuuid, Arrays.asList("notes"), null);
        assertEquals("ok", delResult.get("status"));
        assertFalse(((List<String>) delResult.get("tags")).contains("notes"));
        Map<String, Object> renameResult = api.renameFileTag("email", email, fileuuid, "verified", "approved", null);
        assertEquals("ok", renameResult.get("status"));
        List<String> tags = (List<String>) renameResult.get("tags");
        assertEquals(2, tags.size());
        assertTrue(tags.contains("kyc"));
        assertTrue(tags.contains("approved"));
        System.out.println("Successfully changed file tags: " + tags);

        // Delete the file
        Map<String, Object> deleteResult = api.deleteFile("email", email, fileuuid, null);
        assertNotNull(deleteResult);
        assertEquals("ok", deleteResult.get("status"));
        Map<String, Object> afterDelete = api.listUserFiles("email", email, null);
        assertTrue(((List<Map<String, Object>>) afterDelete.get("files")).isEmpty());
        System.out.println("Successfully deleted file: " + fileuuid);
    }

    @Test
    public void testTokenTags() throws IOException {
        System.out.println("\nTesting token tags...");
        String tag = "hr" + random.nextInt(1000000);
        TokenOptions options = TokenOptions.builder().tags(Arrays.asList(tag, "pii")).build();
        Map<String, Object> created = api.createToken("string", "tagged-" + random.nextInt(1000000), options, null);
        assertEquals("ok", created.get("status"));
        assertTrue(((List<String>) created.get("tags")).contains(tag));
        String token = (String) created.get("tokenuuid");

        Map<String, Object> added = api.addTokenTags(token, Arrays.asList("payroll"), null);
        assertEquals("ok", added.get("status"));
        assertTrue(((List<String>) added.get("tags")).contains("payroll"));
        Map<String, Object> deleted = api.deleteTokenTags(token, Arrays.asList("pii"), null);
        assertEquals("ok", deleted.get("status"));
        assertFalse(((List<String>) deleted.get("tags")).contains("pii"));
        Map<String, Object> renamed = api.renameTokenTag(token, "payroll", "salary", null);
        assertEquals("ok", renamed.get("status"));
        List<String> tags = (List<String>) renamed.get("tags");
        assertTrue(tags.contains("salary"));
        assertFalse(tags.contains("payroll"));

        String unlockuuid = (String) api.bulkListUnlock(null).get("unlockuuid");
        Map<String, Object> byTag = api.bulkListTokensByTag(unlockuuid, tag, null);
        assertEquals("ok", byTag.get("status"));
        List<Map<String, Object>> rows = (List<Map<String, Object>>) byTag.get("rows");
        assertEquals(1, rows.size());
        assertEquals(token, rows.get(0).get("tokenuuid"));

        api.deleteToken(token, null);
        System.out.println("Successfully changed token tags: " + tags);
    }

    @Test
    public void testDeleteUsersBulk() throws IOException {
        System.out.println("\nTesting bulk user deletion...");
        
        // Create multiple users first to get their tokens
        String[] emails = {
            "bulk1" + random.nextInt(1000000) + "@example.com",
            "bulk2" + random.nextInt(1000000) + "@example.com",
            "bulk3" + random.nextInt(1000000) + "@example.com"
        };
        
        String[] userTokens = new String[emails.length];
        
        // Create users and collect their tokens
        for (int i = 0; i < emails.length; i++) {
            Map<String, Object> userData = Map.of(
                "email", emails[i],
                "name", "Bulk Test User " + random.nextInt(1000000),
                "phone", String.valueOf(random.nextInt(1000000))
            );
            Map<String, Object> createResult = api.createUser(userData, null, null);
            userTokens[i] = (String) createResult.get("token");
        }
        
        // Delete users in bulk using their email addresses
        Map<String, Object>[] usersToDelete = new Map[emails.length];
        for (int i = 0; i < emails.length; i++) {
            Map<String, Object> userToDelete = new HashMap<>();
            userToDelete.put("mode", "email");
            userToDelete.put("identity", emails[i]);
            usersToDelete[i] = userToDelete;
        }
        Map<String, Object> result = api.deleteUsersBulk(usersToDelete, null);
        assertNotNull(result);
        System.out.println("Bulk delete result: " + result);
        assertEquals("ok", result.get("status"));
        System.out.println("Successfully deleted " + userTokens.length + " users in bulk");
    }

    @Test
    public void testSetLicenseKey() throws IOException {
        System.out.println("\nTesting license key setting...");
        
        // Note: This test may fail if the license key is invalid or already set
        // In a real scenario, you would use a valid license key
        String testLicenseKey = "test-license-key-" + random.nextInt(1000000);
        
        try {
            Map<String, Object> result = api.setLicenseKey(testLicenseKey, null);
            assertNotNull(result);
            // The result might be "ok" or an error depending on the license key validity
            System.out.println("License key setting result: " + result.get("status"));
            if ("ok".equals(result.get("status"))) {
                System.out.println("Successfully set license key");
            } else {
                System.out.println("License key setting failed (expected for test key): " + result.get("message"));
            }
        } catch (Exception e) {
            // Expected for invalid license keys
            System.out.println("License key setting failed as expected: " + e.getMessage());
        }
    }
} 