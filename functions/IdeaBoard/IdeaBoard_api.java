 import java.util.Base64;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.stream.Collectors;
import java.util.ArrayList;
 import com.zc.component.ZCUserDetail;
import com.zc.component.users.ZCUser;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.catalyst.advanced.CatalystAdvancedIOHandler;
import com.zc.component.object.ZCObject;
import com.zc.component.object.ZCRowObject;
import com.zc.component.object.ZCRowPagedResponse;
import com.zc.component.object.ZCTable;

import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
public class IdeaBoard_api implements CatalystAdvancedIOHandler {

    private static final Logger LOGGER =
            Logger.getLogger(IdeaBoard_api.class.getName());
 private static final String ZIA_ORG_ID = "60095975420";

private static final String PRODUCT_INSIGHTS_AGENT_ID =
        "16537000000100001";
   private static final long IDEAS_TABLE_ID = 103948000000110762L;
 private static final long DEVELOPMENT_SUMMARIES_TABLE_ID =
        103948000000183024L;

private static String getZohoAccessToken() throws Exception {

    String clientId = System.getenv("ZOHO_CLIENT_ID");
    String clientSecret = System.getenv("ZOHO_CLIENT_SECRET");
    String refreshToken = System.getenv("ZOHO_REFRESH_TOKEN");

    if (clientId == null || clientSecret == null
            || refreshToken == null) {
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

    JSONObject tokenJson =
            new JSONObject(tokenResponse.body());

    if (tokenResponse.statusCode() != 200
            || !tokenJson.has("access_token")) {
        throw new Exception(
                "OAuth token generation failed: "
                + tokenResponse.body()
        );
    }

    return tokenJson.getString("access_token");
}

// Call the Product Insights Agent and retrieve the analysis.
private static JSONObject generateProductInsights() throws Exception {

    String accessToken = getZohoAccessToken();

    String agentUrl =
            "https://agents.zoho.in/ziaagents/api/v1/agents/"
            + PRODUCT_INSIGHTS_AGENT_ID + "/trigger";

    JSONObject agentRequest = new JSONObject();

    agentRequest.put(
            "query",
            "Generate a complete Product Insights analysis for IdeaBoard AI.\n"
            + "Use your connected custom tools to retrieve the latest data.\n\n"
            + "Follow this sequence:\n"
            + "1. Call getIdeas to retrieve all ideas.\n"
            + "2. Call getModules to retrieve all modules.\n"
            + "3. For every idea, call getVotes using its ROWID as ideaId.\n"
            + "4. For every idea, call getComments using its ROWID as ideaId.\n"
            + "5. Analyze all retrieved feedback together.\n\n"
            + "Identify popular ideas, recurring suggestions, common concerns, "
            + "module trends, and evidence-based recommendations.\n\n"
            + "Return the result using the required JSON structure. "
            + "Return valid JSON only, without Markdown or code fences."
    );

    agentRequest.put("reasoning", false);
    agentRequest.put("attachments", new JSONArray());
    agentRequest.put("systemArgs", new JSONObject());

    HttpRequest triggerRequest = HttpRequest.newBuilder()
            .uri(URI.create(agentUrl))
            .header("X-ZIAAGENTS-ORG", ZIA_ORG_ID)
            .header(
                    "X-ZIAAGENTS-AGENT-ID",
                    PRODUCT_INSIGHTS_AGENT_ID
            )
            .header(
                    "X-ZIAAGENTS-AGENT-SESSION-ID",
                    String.valueOf(System.currentTimeMillis())
            )
            .header(
                    "Authorization",
                    "Zoho-oauthtoken " + accessToken
            )
            .header("Content-Type", "application/json")
            .timeout(java.time.Duration.ofSeconds(180))
            .POST(
                    HttpRequest.BodyPublishers.ofString(
                            agentRequest.toString()
                    )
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
                "Product Insights Agent execution failed: "
                + agentResponse.body()
        );
    }

    JSONObject data = outerResponse.getJSONObject("data");

    String insightsText = data.getString("response").trim();

    // Parse the agent's JSON response.
    JSONObject insights = new JSONObject(insightsText);

    return insights;
}

    @Override
    public void runner(
            HttpServletRequest request,
            HttpServletResponse response) throws Exception {

        try {

            String path = request.getRequestURI();
            String method = request.getMethod();

            response.setContentType("application/json");

            response.setHeader(
                    "Access-Control-Allow-Origin",
                    "http://localhost:3000"
            );
 
            response.setHeader(
                    "Access-Control-Allow-Methods",
                    "GET, POST, DELETE, OPTIONS"
            );

            response.setHeader(
                    "Access-Control-Allow-Headers",
                    "Content-Type, Authorization"
            );

            if ("OPTIONS".equalsIgnoreCase(method)) {
                response.setStatus(HttpServletResponse.SC_OK);
                return;
            }

            // GET /health
            if (path.endsWith("/health") && method.equals("GET")) {

                response.setStatus(HttpServletResponse.SC_OK);

                response.getWriter().write(
                        "{\"status\":\"ok\","
                        + "\"message\":\"IdeaBoard AI API is running\"}"
                );
            }
 // GET /test-auth
else if (path.endsWith("/test-auth")
        && method.equals("GET")) {

    ZCUserDetail details =
            ZCUser.getInstance().getCurrentUser();

    JSONObject result = new JSONObject();

    result.put("roleId", details.getRoleId());
    result.put("roleDetails", String.valueOf(details.getRoleDetails()));

    response.setStatus(HttpServletResponse.SC_OK);
    response.getWriter().write(result.toString());
}
 
// POST /admin/product-insights
else if (path.endsWith("/admin/product-insights")
        && method.equals("POST")) {

    try {

        LOGGER.info("Generating Product Insights...");

        JSONObject insights = generateProductInsights();

        response.setStatus(HttpServletResponse.SC_OK);

        response.getWriter().write(
                insights.toString()
        );

    } catch (Exception e) {

        LOGGER.log(
                Level.SEVERE,
                "Product Insights generation failed",
                e
        );

        response.setStatus(
                HttpServletResponse.SC_BAD_GATEWAY
        );

        JSONObject error = new JSONObject();

        error.put(
                "error",
                "Failed to generate Product Insights"
        );

        error.put("details", e.getMessage());

        response.getWriter().write(error.toString());
    }
}
       
             // GET /modules
else if (path.endsWith("/modules")
        && method.equals("GET")) {

    JSONArray modules = ModuleService.getModules();

    response.setStatus(HttpServletResponse.SC_OK);
    response.getWriter().write(modules.toString());
}
// DELETE /admin/delete-module
else if (path.endsWith("/admin/delete-module")
        && method.equals("POST")) {

    AdminService.verifyAdmin();

    String requestBody = request.getReader()
            .lines()
            .collect(Collectors.joining());

    JSONObject requestData = new JSONObject(requestBody);

    String moduleId = requestData.optString("moduleId");

    JSONObject result = ModuleService.deleteModule(moduleId);

    response.setStatus(HttpServletResponse.SC_OK);
    response.getWriter().write(result.toString());
}
            // GET /ideas
            else if (path.endsWith("/ideas")
                    && method.equals("GET")) {

                ZCTable table =
                        ZCObject.getInstance()
                                .getTableInstance(IDEAS_TABLE_ID);

                ZCRowPagedResponse result =
                        table.getPagedRows(null, 200);

                JSONArray ideas = new JSONArray();

                for (ZCRowObject row : result.getRows()) {

                    JSONObject idea = new JSONObject();

                    idea.put("ROWID", row.get("ROWID"));
                    idea.put("userId", row.get("userId"));
                    idea.put("username", row.get("username"));
                    idea.put("title", row.get("title"));
                    idea.put("description", row.get("description"));
                    idea.put("moduleId", row.get("moduleId"));
                    idea.put("status", row.get("status"));
                    idea.put("moderationStatus", row.get("moderationStatus"));
                    idea.put("moderationCategory", row.get("moderationCategory"));
                    idea.put("moderationReason", row.get("moderationReason"));
                    idea.put("moderationConfidence", row.get("moderationConfidence"));
                    idea.put("createdAt", row.get("createdAt"));

                    ideas.put(idea);
                }

                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write(ideas.toString());
            }

 // POST /modules
else if (path.endsWith("/modules")
        && method.equals("POST")) {

    String requestBody = request.getReader()
            .lines()
            .collect(Collectors.joining());

    JSONObject body = new JSONObject(requestBody);

    String name = body.optString("name", "").trim();
    String description = body.optString("description", "").trim();

    if (name.isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        response.getWriter().write(
                "{\"error\":\"Module name is required\"}"
        );

        return;
    }

    JSONObject result =
            ModuleService.createModule(name, description);

    response.setStatus(HttpServletResponse.SC_CREATED);
    response.getWriter().write(result.toString());
}

            // POST /check-duplicates
            else if (path.endsWith("/check-duplicates")
                    && method.equals("POST")) {

                String requestBody = request.getReader()
                        .lines()
                        .collect(Collectors.joining());

                if (requestBody == null
                        || requestBody.trim().isEmpty()) {

                    response.setStatus(
                            HttpServletResponse.SC_BAD_REQUEST);

                    response.getWriter().write(
                            "{\"error\":\"Request body is required\"}"
                    );
                    return;
                }

                JSONObject body = new JSONObject(requestBody);

                String title =
                        body.optString("title", "").trim();

                String description =
                        body.optString("description", "").trim();

                if (title.isEmpty() || description.isEmpty()) {

                    response.setStatus(
                            HttpServletResponse.SC_BAD_REQUEST);

                    response.getWriter().write(
                            "{\"error\":\"title and description are required\"}"
                    );
                    return;
                }

                JSONObject result =
                        IdeaService.findSimilarIdeas(
                                title,
                                description
                        );

                response.setContentType("application/json");
                response.setStatus(
                        HttpServletResponse.SC_OK);

                response.getWriter().write(result.toString());

                return;
            }

            // POST /ideas
            else if (path.endsWith("/ideas")
                    && method.equals("POST")) {

                String requestBody = request.getReader()
                        .lines()
                        .collect(Collectors.joining());

                if (requestBody == null
                        || requestBody.trim().isEmpty()) {

                    response.setStatus(
                            HttpServletResponse.SC_BAD_REQUEST);

                    response.getWriter().write(
                            "{\"error\":\"Request body is required "
                            + "and must be JSON\"}"
                    );

                    return;
                }

                JSONObject body = new JSONObject(requestBody);

                String userId =
                        body.optString("userId", "").trim();
                String username =
                        body.optString("username", "").trim();
                String title =
                        body.optString("title", "").trim();
                String description =
                        body.optString("description", "").trim();

                if (userId.isEmpty()
                        || title.isEmpty()
                        || description.isEmpty()) {

                    response.setStatus(
                            HttpServletResponse.SC_BAD_REQUEST);

                    response.getWriter().write(
                            "{\"error\":\"userId, title, and "
                            + "description are required\"}"
                    );
                    return;
                }

                try {
                    // 1. Moderate the idea before assigning a module.
                    JSONObject moderation =
        IdeaService.moderateIdea(title, description);

                    String moderationDecision =
                            moderation.getString("decision");
                    String moderationCategory =
                            moderation.getString("category");
                    String moderationReason =
                            moderation.getString("reason");
                    double moderationConfidence =
                            moderation.getDouble("confidence");

                    String moderationStatus;
                    if ("approve".equals(moderationDecision)) {
                        moderationStatus = "Approved";
                    } else if ("flag".equals(moderationDecision)) {
                        moderationStatus = "Flagged";
                    } else {
                        moderationStatus = "Pending Review";
                    }

                    String moduleId = null;
                    String moduleName = null;
                    String moduleAction = null;

 

// Read the module selected by the user.
String selectedModuleId =
        body.optString("moduleId", "").trim();

// 2. Only approved ideas proceed to module grouping.
if ("approve".equals(moderationDecision)) {

    if (!selectedModuleId.isEmpty()) {

        // User selected an existing module.
        // Keep that module instead of calling the agent.
        moduleId = selectedModuleId;
        moduleAction = "user_selected";

    } else {

        // No module selected: let the agent decide.
        JSONObject moduleDecision =
                IdeaService.classifyIdea(title, description);

        moduleId = moduleDecision.getString("moduleId");
        moduleName = moduleDecision.getString("moduleName");
        moduleAction = moduleDecision.getString("action");
    }
}

                    // 3. Save the idea and its moderation result.
                    ZCTable table =
                            ZCObject.getInstance()
                                    .getTableInstance(IDEAS_TABLE_ID);

                    ZCRowObject row = ZCRowObject.getInstance();
                    row.set("userId", userId);

                    if (!username.isEmpty()) {
                        row.set("username", username);
                    }

                    row.set("title", title);
                    row.set("description", description);
                    row.set("status", "New");
                    row.set("moderationStatus", moderationStatus);
                    row.set("moderationCategory", moderationCategory);
                    row.set("moderationReason", moderationReason);
                    row.set("moderationConfidence", moderationConfidence);

                    // Flagged/review ideas intentionally have no module yet.
                    if (moduleId != null && !moduleId.isBlank()) {
                        row.set("moduleId", moduleId);
                    }

                    table.insertRow(row);

                    // 4. Return moderation and module information to React.
                    JSONObject result = new JSONObject();
                    result.put(
                            "message",
                            "Idea submitted successfully"
                    );
                    result.put("moderationDecision", moderationDecision);
                    result.put("moderationStatus", moderationStatus);
                    result.put("moderationCategory", moderationCategory);
                    result.put("moderationReason", moderationReason);
                    result.put("moderationConfidence", moderationConfidence);

                    if (moduleId != null) {
                        result.put("moduleId", moduleId);
                        result.put("moduleName", moduleName);
                        result.put("action", moduleAction);
                    } else {
                        result.put(
                                "message",
                                "Idea submitted and saved for admin moderation"
                        );
                    }

                    response.setStatus(HttpServletResponse.SC_CREATED);
                    response.getWriter().write(result.toString());

                } catch (Exception e) {
                    LOGGER.log(
                            Level.SEVERE,
                            "Idea moderation, classification, or submission failed",
                            e
                    );

                    response.setStatus(
                            HttpServletResponse.SC_BAD_GATEWAY);

                    JSONObject error = new JSONObject();
                    error.put(
                            "error",
                            "Idea moderation, classification, or submission failed"
                    );
                    error.put("details", e.getMessage());
                    response.getWriter().write(error.toString());
                }
            }
// GET /development-summary
else if (path.endsWith("/development-summary")
        && method.equals("GET")) {

    String ideaId = request.getParameter("ideaId");

    if (ideaId == null || ideaId.trim().isEmpty()) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"ideaId is required\"}");
        return;
    }

    try {
        ZCTable table = ZCObject.getInstance()
                .getTableInstance(DEVELOPMENT_SUMMARIES_TABLE_ID);

        ZCRowPagedResponse result = table.getPagedRows(null, 200);

        JSONObject latestSummary = null;
        long latestTimestamp = Long.MIN_VALUE;

          
for (ZCRowObject row : result.getRows()) {

    if (ideaId.equals(String.valueOf(row.get("ideaId")))) {

        long rowTimestamp = Long.parseLong(
                String.valueOf(row.get("updatedAt"))
        );

        if (rowTimestamp > latestTimestamp) {

            latestTimestamp = rowTimestamp;

            latestSummary = new JSONObject();

            latestSummary.put("ideaId", row.get("ideaId"));
            latestSummary.put("moduleId", row.get("moduleId"));
            latestSummary.put("summary",
                    new JSONObject(String.valueOf(row.get("summary"))));
            latestSummary.put("fileId", row.get("fileId"));
            latestSummary.put("updatedAt", row.get("updatedAt"));
        }
    }
}


        if (latestSummary == null) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(
                    "{\"message\":\"No development updates yet\"}");
            return;
        }

        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write(latestSummary.toString());

    } catch (Exception e) {
        LOGGER.log(Level.SEVERE,
                "Failed to retrieve development summary", e);

        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

        JSONObject error = new JSONObject();
        error.put("error", "Failed to retrieve development summary");
        error.put("details", e.getMessage());

        response.getWriter().write(error.toString());
    }

    return;
}
            // POST /admin/development-summary
            else if (path.endsWith("/admin/development-summary")
                    && method.equals("POST")) {

                AdminService.verifyAdmin();

                String requestBody = request.getReader()
                        .lines()
                        .collect(Collectors.joining());

                if (requestBody == null || requestBody.trim().isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.getWriter().write(
                            "{\"error\":\"Request body is required\"}");
                    return;
                }

                JSONObject body = new JSONObject(requestBody);

                String moduleId = body.optString("moduleId", "").trim();
                String fileName = body.optString("fileName", "").trim();
                String fileBase64 = body.optString("fileBase64", "").trim();

                if (moduleId.isEmpty()
                        || fileName.isEmpty()
                        || fileBase64.isEmpty()
                        || !fileName.toLowerCase().endsWith(".xlsx")) {

                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.getWriter().write(
                            "{\"error\":\"moduleId, fileName and a valid XLSX file are required\"}");
                    return;
                }

                try {
                    // 1. Decode the uploaded Excel file.
                    byte[] fileBytes = Base64.getDecoder().decode(fileBase64);

                    // 2. Upload the spreadsheet to Zoho.
                    String fileId =
                            IdeaService.uploadDevelopmentSpreadsheet(
                                    fileBytes, fileName);

                    // 3. Trigger the Development Summary Agent.
                    JSONObject agentResult =
                            IdeaService.generateDevelopmentSummary(fileId);
                            JSONArray summaries =
        extractDevelopmentSummaries(agentResult);

int savedCount = saveDevelopmentSummaries(
        summaries,
        moduleId,
        fileId
);

                    // 4. Return the result.
                    JSONObject result = new JSONObject();
                    result.put("message",
                            "Spreadsheet uploaded and agent triggered successfully");
                    result.put("moduleId", moduleId);
                    result.put("fileId", fileId);
                    result.put("agentResult", agentResult);
result.put("savedCount", savedCount);
                    response.setStatus(HttpServletResponse.SC_OK);
                    response.getWriter().write(result.toString());

                } catch (Exception e) {
                    LOGGER.log(Level.SEVERE,
                            "Development summary processing failed", e);

                    response.setStatus(
                            HttpServletResponse.SC_BAD_GATEWAY);

                    JSONObject error = new JSONObject();
                    error.put("error",
                            "Development summary processing failed");
                    error.put("details", e.getMessage());

                    response.getWriter().write(error.toString());
                }

                return;
            }


             // POST /admin/moderate
else if (path.endsWith("/admin/moderate")
        && method.equals("POST")) {
AdminService.verifyAdmin();
    String requestBody = request.getReader()
            .lines()
            .collect(Collectors.joining());

    if (requestBody == null || requestBody.trim().isEmpty()) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"Request body is required and must be JSON\"}");
        return;
    }

    JSONObject body = new JSONObject(requestBody);

    String ideaId = body.optString("ideaId", "").trim();
    String action = body.optString("action", "")
            .trim().toLowerCase();

    if (ideaId.isEmpty()
            || (!action.equals("approve")
            && !action.equals("decline")
            && !action.equals("keep_review"))) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"A valid ideaId and action (approve, decline, keep_review) are required\"}");
        return;
    }

    try {

        JSONObject result =
                AdminService.moderateIdea(ideaId, action);

        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write(result.toString());

    } catch (AdminService.AdminServiceException ex) {

        response.setStatus(ex.getStatusCode());

        JSONObject error = new JSONObject();
        error.put("error", ex.getMessage());

        response.getWriter().write(error.toString());
    }
}
// POST /admin/update-status
else if (path.endsWith("/admin/update-status")
        && method.equals("POST")) {
AdminService.verifyAdmin();
    String requestBody = request.getReader()
            .lines()
            .collect(Collectors.joining());

    if (requestBody == null || requestBody.trim().isEmpty()) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"Request body is required\"}");
        return;
    }

    JSONObject body = new JSONObject(requestBody);

    String ideaId = body.optString("ideaId", "").trim();
    String newStatus = body.optString("status", "").trim();

    ArrayList<String> allowedStatuses = new ArrayList<>(
            java.util.Arrays.asList(
                    "New",
                    "Under Review",
                    "Planned",
                    "In Progress",
                    "Shipped",
                    "Declined"
            )
    );

    if (ideaId.isEmpty() || !allowedStatuses.contains(newStatus)) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"Valid ideaId and status are required\"}");
        return;
    }

    try {

        JSONObject result =
                AdminService.updateIdeaStatus(ideaId, newStatus);

        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write(result.toString());

    } catch (AdminService.AdminServiceException ex) {

        response.setStatus(ex.getStatusCode());

        JSONObject error = new JSONObject();
        error.put("error", ex.getMessage());

        response.getWriter().write(error.toString());
    }
}

         // POST /votes
else if (path.endsWith("/votes")
        && method.equals("POST")) {

    String requestBody = request.getReader()
            .lines()
            .collect(Collectors.joining());

    if (requestBody == null || requestBody.trim().isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"Request body is required and must be JSON\"}"
        );
        return;
    }

    JSONObject body = new JSONObject(requestBody);

    String userId = body.optString("userId", "").trim();
    String ideaId = body.optString("ideaId", "").trim();

    if (userId.isEmpty() || ideaId.isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"userId and ideaId are required\"}"
        );
        return;
    }

    boolean added = VoteService.addVote(userId, ideaId);

    if (!added) {

        response.setStatus(HttpServletResponse.SC_CONFLICT);
        response.getWriter().write(
                "{\"error\":\"You have already voted for this idea\"}"
        );
        return;
    }

    response.setStatus(HttpServletResponse.SC_CREATED);
    response.getWriter().write(
            "{\"message\":\"Vote added successfully\"}"
    );
}

           // POST /comments
else if (path.endsWith("/comments")
        && method.equals("POST")) {

    String requestBody = request.getReader()
            .lines()
            .collect(Collectors.joining());

    if (requestBody == null || requestBody.trim().isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"Request body is required and must be JSON\"}"
        );
        return;
    }

    JSONObject body = new JSONObject(requestBody);

    String userId = body.optString("userId", "").trim();
    String ideaId = body.optString("ideaId", "").trim();
    String commentText = body.optString("text", "").trim();

    if (userId.isEmpty() || ideaId.isEmpty()
            || commentText.isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"userId, ideaId, and text are required\"}"
        );
        return;
    }

    CommentService.addComment(userId, ideaId, commentText);

    response.setStatus(HttpServletResponse.SC_CREATED);
    response.getWriter().write(
            "{\"message\":\"Comment added successfully\"}"
    );
}
             // GET /comments
else if (path.endsWith("/comments")
        && method.equals("GET")) {

    String ideaId = request.getParameter("ideaId");

    if (ideaId == null || ideaId.trim().isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"ideaId is required\"}"
        );
        return;
    }

    JSONArray comments = CommentService.getComments(ideaId);

    response.setStatus(HttpServletResponse.SC_OK);
    response.getWriter().write(comments.toString());
}

            // DELETE /votes
else if (path.endsWith("/votes")
        && method.equals("DELETE")) {

    String userId = request.getParameter("userId");
    String ideaId = request.getParameter("ideaId");

    if (userId == null || userId.trim().isEmpty()
            || ideaId == null || ideaId.trim().isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"userId and ideaId are required\"}"
        );
        return;
    }

    boolean removed = VoteService.removeVote(userId, ideaId);

    if (!removed) {

        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        response.getWriter().write(
                "{\"error\":\"Vote not found\"}"
        );
        return;
    }

    response.setStatus(HttpServletResponse.SC_OK);
    response.getWriter().write(
            "{\"message\":\"Vote removed successfully\"}"
    );
}
// GET /votes
else if (path.endsWith("/votes")
        && method.equals("GET")) {

    String ideaId = request.getParameter("ideaId");
    String userId = request.getParameter("userId");

    if (ideaId == null || ideaId.trim().isEmpty()) {

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(
                "{\"error\":\"ideaId is required\"}"
        );
        return;
    }

    JSONObject responseBody =
            VoteService.getVoteDetails(ideaId, userId);

    response.setStatus(HttpServletResponse.SC_OK);
    response.getWriter().write(responseBody.toString());
}

            // Unknown endpoint
            else {

                response.setStatus(
                        HttpServletResponse.SC_NOT_FOUND);

                response.getWriter().write(
                        "{\"error\":\"Endpoint not found\"}"
                );
            }

        } catch (Exception e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Exception in IdeaBoard_api",
                    e
            );

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            response.getWriter().write(
                    "{\"error\":\"Internal server error\"}"
            );
        }
 
    }
    // Save each development summary in Catalyst.
 
private static int saveDevelopmentSummaries(
        JSONArray summaries,
        String moduleId,
        String fileId) throws Exception {

    ZCTable table = ZCObject.getInstance()
            .getTableInstance(DEVELOPMENT_SUMMARIES_TABLE_ID);

    int savedCount = 0;

    for (int i = 0; i < summaries.length(); i++) {

        JSONObject item = summaries.getJSONObject(i);

        String ideaId = item.getString("idea_id");
        JSONObject summary = item.getJSONObject("summary");

if (summary == null) {
    summary = item.optJSONObject("development_summaries");
}

if (summary == null) {
    System.out.println("Summary object not found for item: " + item);
    throw new Exception(
        "Neither 'summary' nor 'development_summary' found for idea: " + ideaId
    );
}
        ZCRowObject row = ZCRowObject.getInstance();

        row.set("ideaId", ideaId);
        row.set("moduleId", moduleId);
        row.set("summary", summary.toString());
        row.set("fileId", fileId);
        row.set("updatedAt",
                String.valueOf(System.currentTimeMillis()));

        // Check whether this idea already has a summary
        ZCRowPagedResponse existingRows =
                table.getPagedRows(null, 200);

        ZCRowObject existingRow = null;

        for (ZCRowObject existing : existingRows.getRows()) {

            if (ideaId.equals(String.valueOf(existing.get("ideaId")))) {
                existingRow = existing;
                break;
            }
        }

        if (existingRow != null) {

            // Update the existing record using its ROWID
            row.set("ROWID",
                    Long.parseLong(String.valueOf(existingRow.get("ROWID"))));

            ArrayList<ZCRowObject> rowsToUpdate = new ArrayList<>();
            rowsToUpdate.add(row);

            table.updateRows(rowsToUpdate);

        } else {

            // No previous summary: insert a new record
            table.insertRow(row);
        }

        savedCount++;
    }

    return savedCount;
}

   public static JSONArray extractDevelopmentSummaries(
        JSONObject agentResult) throws Exception {

    JSONObject data = agentResult.getJSONObject("data");

    String responseText = data.getString("response").trim();

    responseText = responseText
            .replaceAll("(?s)^.*?```json\\s*", "")
            .replaceAll("\\s*```.*$", "")
            .trim();

    JSONObject summaryResult = new JSONObject(responseText);

    JSONArray summaries = new JSONArray();

    // Agent returns one idea object.
    if (summaryResult.has("idea_id")
            && summaryResult.has("development_summary")) {

        JSONObject item = new JSONObject();

        item.put("idea_id", summaryResult.getString("idea_id"));
        item.put("summary",
                summaryResult.getJSONObject("development_summary"));

        summaries.put(item);
    }

    // Also support an array response if the agent returns one later.
    else if (summaryResult.has("development_summaries")) {

        JSONArray existingSummaries =
                summaryResult.getJSONArray("development_summaries");

        for (int i = 0; i < existingSummaries.length(); i++) {
            summaries.put(existingSummaries.getJSONObject(i));
        }
    } else {
        throw new Exception(
                "Unexpected Development Summary Agent response format");
    }

    return summaries;
}
 
}
