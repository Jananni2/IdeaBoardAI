import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.json.JSONArray;
import org.json.JSONObject;

public class IdeaService {
private static final String DEVELOPMENT_SUMMARY_AGENT_ID =
        "16537000000069054";
    private static final String ZIA_ORG_ID = "60095975420";
    private static final String ZIA_AGENT_ID = "16537000000062001";
    private static final String MODERATION_AGENT_ID = "16537000000063033";
private static final String DUPLICATE_AGENT_ID = "16537000000075001";
    // Generate a fresh Zoho OAuth access token.
    private static String getZohoAccessToken() throws Exception {

        String clientId = System.getenv("ZOHO_CLIENT_ID");
        String clientSecret = System.getenv("ZOHO_CLIENT_SECRET");
        String refreshToken = System.getenv("ZOHO_REFRESH_TOKEN");

        if (clientId == null || clientSecret == null || refreshToken == null) {
            throw new Exception(
                    "Zoho OAuth environment variables are missing"
            );
        }

        String formData =
                "refresh_token=" + URLEncoder.encode(
                        refreshToken, StandardCharsets.UTF_8)
                + "&client_id=" + URLEncoder.encode(
                        clientId, StandardCharsets.UTF_8)
                + "&client_secret=" + URLEncoder.encode(
                        clientSecret, StandardCharsets.UTF_8)
                + "&grant_type=refresh_token";

        HttpRequest tokenRequest = HttpRequest.newBuilder()
                .uri(URI.create(
                        "https://accounts.zoho.in/oauth/v2/token"))
                .header(
                        "Content-Type",
                        "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formData))
                .build();

        HttpClient client = HttpClient.newHttpClient();

        HttpResponse<String> tokenResponse =
                client.send(
                        tokenRequest,
                        HttpResponse.BodyHandlers.ofString()
                );

        JSONObject tokenJson = new JSONObject(tokenResponse.body());

        if (tokenResponse.statusCode() != 200
                || !tokenJson.has("access_token")) {
            throw new Exception(
                    "OAuth token generation failed: "
                    + tokenResponse.body()
            );
        }

        return tokenJson.getString("access_token");
    }

    // Call the Module Grouping Agent.
    public static JSONObject classifyIdea(
            String title,
            String description) throws Exception {

        String accessToken = getZohoAccessToken();

        String agentUrl =
                "https://agents.zoho.in/ziaagents/api/v1/agents/"
                + ZIA_AGENT_ID + "/trigger";

        JSONObject agentRequest = new JSONObject();

        agentRequest.put(
                "query",
                "Classify this submitted idea.\n"
                + "Title: " + title + "\n"
                + "Description: " + description + "\n"
                + "Check the existing modules. If a suitable module "
                + "exists, use it. Otherwise create a new module. "
                + "Return the decision in the required JSON format."
        );

        agentRequest.put("reasoning", false);
        agentRequest.put("attachments", new JSONArray());
        agentRequest.put("systemArgs", new JSONObject());

        HttpRequest triggerRequest = HttpRequest.newBuilder()
                .uri(URI.create(agentUrl))
                .header("X-ZIAAGENTS-ORG", ZIA_ORG_ID)
                .header("X-ZIAAGENTS-AGENT-ID", ZIA_AGENT_ID)
                .header(
                        "X-ZIAAGENTS-AGENT-SESSION-ID",
                        String.valueOf(System.currentTimeMillis())
                )
                .header(
                        "Authorization",
                        "Zoho-oauthtoken " + accessToken
                )
                .header("Content-Type", "application/json")
                .timeout(java.time.Duration.ofSeconds(90))
                .POST(
                        HttpRequest.BodyPublishers.ofString(
                                agentRequest.toString())
                )
                .build();

        HttpClient client = HttpClient.newHttpClient();

        HttpResponse<String> agentResponse =
                client.send(
                        triggerRequest,
                        HttpResponse.BodyHandlers.ofString()
                );

        JSONObject outerResponse =
                new JSONObject(agentResponse.body());

        if (agentResponse.statusCode() != 200
                || !"success".equals(
                        outerResponse.optString("status"))) {
            throw new Exception(
                    "Agent execution failed: "
                    + agentResponse.body()
            );
        }

        JSONObject data = outerResponse.getJSONObject("data");
        String decisionText = data.getString("response");
        JSONObject decision = new JSONObject(decisionText);

        String action = decision.optString("action");
        String moduleId = decision.optString("moduleId");
        String moduleName = decision.optString("moduleName");

        if ((!action.equals("use_existing")
                && !action.equals("create_new"))
                || moduleId.isBlank()
                || moduleId.equals("null")
                || moduleName.isBlank()) {

            throw new Exception(
                    "Agent returned an invalid module decision: "
                    + decisionText
            );
        }

        return decision;
    }

    // Call the Idea Moderation Agent.
    public static JSONObject moderateIdea(
            String title,
            String description) throws Exception {

        String accessToken = getZohoAccessToken();

        String agentUrl =
                "https://agents.zoho.in/ziaagents/api/v1/agents/"
                + MODERATION_AGENT_ID + "/trigger";

        JSONObject agentRequest = new JSONObject();

        agentRequest.put(
                "query",
                "Evaluate this submitted idea for moderation.\n"
                + "Title: " + title + "\n"
                + "Description: " + description + "\n"
                + "Return only the required JSON decision."
        );

        agentRequest.put("reasoning", false);
        agentRequest.put("attachments", new JSONArray());
        agentRequest.put("systemArgs", new JSONObject());

        HttpRequest triggerRequest = HttpRequest.newBuilder()
                .uri(URI.create(agentUrl))
                .header("X-ZIAAGENTS-ORG", ZIA_ORG_ID)
                .header("X-ZIAAGENTS-AGENT-ID", MODERATION_AGENT_ID)
                .header(
                        "X-ZIAAGENTS-AGENT-SESSION-ID",
                        String.valueOf(System.currentTimeMillis())
                )
                .header(
                        "Authorization",
                        "Zoho-oauthtoken " + accessToken
                )
                .header("Content-Type", "application/json")
                .timeout(java.time.Duration.ofSeconds(90))
                .POST(
                        HttpRequest.BodyPublishers.ofString(
                                agentRequest.toString())
                )
                .build();

        HttpClient client = HttpClient.newHttpClient();

        HttpResponse<String> agentResponse =
                client.send(
                        triggerRequest,
                        HttpResponse.BodyHandlers.ofString()
                );

        JSONObject outerResponse =
                new JSONObject(agentResponse.body());

        if (agentResponse.statusCode() != 200
                || !"success".equals(
                        outerResponse.optString("status"))) {
            throw new Exception(
                    "Moderation agent execution failed: "
                    + agentResponse.body()
            );
        }

        JSONObject data = outerResponse.getJSONObject("data");
        String decisionText = data.getString("response");
        JSONObject decision = new JSONObject(decisionText);

        String moderationDecision =
                decision.optString("decision", "").trim();

        String category =
                decision.optString("category", "").trim();

        String reason =
                decision.optString("reason", "").trim();

        double confidence = decision.optDouble("confidence", -1);

        if ((!moderationDecision.equals("approve")
                && !moderationDecision.equals("flag")
                && !moderationDecision.equals("review"))
                || category.isEmpty()
                || reason.isEmpty()
                || confidence < 0
                || confidence > 1) {

            throw new Exception(
                    "Moderation agent returned an invalid decision: "
                    + decisionText
            );
        }

        decision.put("decision", moderationDecision);
        decision.put("category", category);
        decision.put("reason", reason);
        decision.put("confidence", confidence);

        return decision;
    }

    // Call the Duplicate Detection Agent.
    public static JSONObject findSimilarIdeas(
            String title,
            String description) throws Exception {

        String accessToken = getZohoAccessToken();

        String agentUrl =
                "https://ziaagents.zoho.in/ziaagents/api/v1/agents/"
                + DUPLICATE_AGENT_ID + "/trigger";

        JSONObject agentRequest = new JSONObject();

        agentRequest.put(
                "query",
                "Check whether this newly submitted idea already exists "
                + "in IdeaBoard.\n"
                + "New idea title: " + title + "\n"
                + "New idea description: " + description + "\n"
                + "Use the get_existing_ideas tool to retrieve existing "
                + "ideas. Compare their titles and descriptions "
                + "semantically. Return the required JSON response "
                + "with hasDuplicates and matches."
        );

        agentRequest.put("reasoning", false);
        agentRequest.put("attachments", new JSONArray());
        agentRequest.put("systemArgs", new JSONObject());

        HttpRequest triggerRequest = HttpRequest.newBuilder()
                .uri(URI.create(agentUrl))
                .header("X-ZIAAGENTS-ORG", ZIA_ORG_ID)
                .header("X-ZIAAGENTS-AGENT-ID", DUPLICATE_AGENT_ID)
                .header(
                        "X-ZIAAGENTS-AGENT-SESSION-ID",
                        String.valueOf(System.currentTimeMillis())
                )
                .header(
                        "Authorization",
                        "Zoho-oauthtoken " + accessToken
                )
                .header("Content-Type", "application/json")
                .timeout(java.time.Duration.ofSeconds(90))
                .POST(
                        HttpRequest.BodyPublishers.ofString(
                                agentRequest.toString())
                )
                .build();

        HttpClient client = HttpClient.newHttpClient();

        HttpResponse<String> agentResponse =
                client.send(
                        triggerRequest,
                        HttpResponse.BodyHandlers.ofString()
                );

        JSONObject outerResponse =
                new JSONObject(agentResponse.body());

        if (agentResponse.statusCode() != 200
                || !"success".equals(
                        outerResponse.optString("status"))) {

            throw new Exception(
                    "Duplicate detection failed: "
                    + agentResponse.body()
            );
        }

 JSONObject data = outerResponse.getJSONObject("data");

String decisionText = data.optString("response", "");

System.out.println("========== DUPLICATE AGENT DEBUG ==========");
System.out.println("HTTP Status: " + agentResponse.statusCode());
System.out.println("Agent response field:");
System.out.println(decisionText);
System.out.println("===========================================");

if (decisionText == null || decisionText.trim().isEmpty()) {
    throw new Exception("Duplicate agent returned an empty response.");
}

JSONObject decision;

try {
    decision = new JSONObject(decisionText.trim());
} catch (Exception e) {
    throw new Exception(
        "Duplicate agent did not return valid JSON. Raw response: "
        + decisionText,
        e
    );
}

        if (!decision.has("hasDuplicates")
                || !decision.has("matches")) {

            throw new Exception(
                    "Duplicate agent returned an invalid response: "
                    + decisionText
            );
        }

        return decision;
    }

// Generate an OAuth token specifically for file uploads.
private static String getZohoFilesAccessToken() throws Exception {

    String clientId = System.getenv("ZOHO_CLIENT_ID");
    String clientSecret = System.getenv("ZOHO_CLIENT_SECRET");
    String refreshToken = System.getenv("ZOHO_FILES_REFRESH_TOKEN");

    if (clientId == null || clientSecret == null || refreshToken == null) {
        throw new Exception("Zoho Files OAuth environment variables are missing");
    }

    String formData =
            "refresh_token=" + URLEncoder.encode(refreshToken, StandardCharsets.UTF_8)
            + "&client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
            + "&client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8)
            + "&grant_type=refresh_token";

    HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://accounts.zoho.in/oauth/v2/token"))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(formData))
            .build();

    HttpResponse<String> response = HttpClient.newHttpClient().send(
            request, HttpResponse.BodyHandlers.ofString());

    JSONObject result = new JSONObject(response.body());

    if (response.statusCode() != 200 || !result.has("access_token")) {
        throw new Exception("Files OAuth failed: " + response.body());
    }

    return result.getString("access_token");
}


// Upload an Excel spreadsheet and return its file ID.
public static String uploadDevelopmentSpreadsheet(
        byte[] fileBytes,
        String fileName) throws Exception {

    String accessToken = getZohoFilesAccessToken();

    String boundary = "----IdeaBoardBoundary" + System.currentTimeMillis();

    ByteArrayOutputStream body = new ByteArrayOutputStream();

    body.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
    body.write(("Content-Disposition: form-data; name=\"file\"; filename=\""
            + fileName + "\"\r\n").getBytes(StandardCharsets.UTF_8));
    body.write(("Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\r\n\r\n")
            .getBytes(StandardCharsets.UTF_8));
    body.write(fileBytes);
    body.write("\r\n".getBytes(StandardCharsets.UTF_8));

    body.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
    body.write(("Content-Disposition: form-data; name=\"fileName\"\r\n\r\n")
            .getBytes(StandardCharsets.UTF_8));
    body.write(fileName.getBytes(StandardCharsets.UTF_8));
    body.write("\r\n".getBytes(StandardCharsets.UTF_8));

    body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

    HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://ziaagents.zoho.in/ziaagents/api/v1/files"))
            .header("X-ZIAAGENTS-ORG", ZIA_ORG_ID)
            .header("Authorization", "Zoho-oauthtoken " + accessToken)
            .header("Content-Type", "multipart/form-data; boundary=" + boundary)
            .timeout(java.time.Duration.ofSeconds(120))
            .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
            .build();

    HttpResponse<String> response = HttpClient.newHttpClient().send(
            request, HttpResponse.BodyHandlers.ofString());

    JSONObject result = new JSONObject(response.body());

    if (response.statusCode() < 200
        || response.statusCode() >= 300
        || !"success".equals(result.optString("status"))) {
    throw new Exception("Spreadsheet upload failed: HTTP "
            + response.statusCode() + " - " + response.body());
}

    return result.getJSONObject("data").getString("fileId");
}


// Trigger the Development Summary Agent using an uploaded file ID.
public static JSONObject generateDevelopmentSummary(
        String fileId) throws Exception {

    String accessToken = getZohoAccessToken();

    JSONObject agentRequest = new JSONObject();

    agentRequest.put("query", "Analyze and generate a summary");
    agentRequest.put("systemArgs", new JSONObject());
    agentRequest.put("reasoning", false);
    agentRequest.put("enableA2UI", false);

    JSONArray attachments = new JSONArray();
    attachments.put(fileId);
    agentRequest.put("attachments", attachments);

    String agentUrl =
            "https://ziaagents.zoho.in/ziaagents/api/v1/agents/"
            + DEVELOPMENT_SUMMARY_AGENT_ID + "/trigger";

    HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(agentUrl))
            .header("X-ZIAAGENTS-ORG", ZIA_ORG_ID)
            .header("X-ZIAAGENT-SESSION-ID",
                    String.valueOf(System.currentTimeMillis()))
            .header("Authorization", "Zoho-oauthtoken " + accessToken)
            .header("Content-Type", "application/json")
            .timeout(java.time.Duration.ofSeconds(120))
            .POST(HttpRequest.BodyPublishers.ofString(agentRequest.toString()))
            .build();

    HttpResponse<String> response = HttpClient.newHttpClient().send(
            request, HttpResponse.BodyHandlers.ofString());

    JSONObject result = new JSONObject(response.body());

    if (response.statusCode() != 200
            || !"success".equals(result.optString("status"))) {
        throw new Exception("Development Summary Agent failed: "
                + response.body());
    }

    return result;
}

}
