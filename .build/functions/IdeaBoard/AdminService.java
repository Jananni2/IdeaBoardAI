import java.util.ArrayList;
import java.util.Arrays;

import com.zc.component.object.ZCObject;
import com.zc.component.object.ZCRowObject;
import com.zc.component.object.ZCRowPagedResponse;
import com.zc.component.object.ZCTable;
import com.zc.component.ZCUserDetail;
import com.zc.component.users.ZCUser;
import org.json.JSONObject;

public class AdminService {

    private static final String IDEAS_TABLE_ID =
            "103948000000110762";
private static final String VOTES_TABLE_ID =
        "103948000000127133";

private static final String COMMENTS_TABLE_ID =
        "103948000000127498";
    // Custom exception to communicate HTTP errors to the API handler
    public static class AdminServiceException extends Exception {


        private final int statusCode;

        public AdminServiceException(String message, int statusCode) {
            super(message);
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }

    public static void verifyAdmin() throws Exception {

    ZCUserDetail currentUser =
            ZCUser.getInstance().getCurrentUser();

    long adminRoleId = 103948000000110018L;

    if (currentUser.getRoleId() != adminRoleId) {
        throw new AdminServiceException(
                "Access denied. Admin privileges required.",
                403
        );
    }
}
 
    // Find an idea using its Catalyst ROWID
    private static ZCRowObject findIdea(long targetRowId)
            throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(IDEAS_TABLE_ID);

        String nextToken = null;

        do {

            ZCRowPagedResponse page =
                    table.getPagedRows(nextToken, 200);

            for (ZCRowObject candidate : page.getRows()) {

                Object candidateId = candidate.get("ROWID");

                if (candidateId != null
                        && targetRowId == Long.parseLong(
                                String.valueOf(candidateId))) {

                    return candidate;
                }
            }

            if (page.moreRecordsAvailable()) {
                nextToken = page.getNextToken();
            } else {
                break;
            }

        } while (true);

        return null;
    }

    // Approve, decline, or keep an idea for review
    public static JSONObject moderateIdea(
            String ideaId,
            String action
    ) throws Exception {

        long targetRowId;

        try {
            targetRowId = Long.parseLong(ideaId);
        } catch (NumberFormatException ex) {
            throw new AdminServiceException(
                    "ideaId must be a valid Catalyst ROWID",
                    400
            );
        }

        ZCRowObject targetIdea = findIdea(targetRowId);

        if (targetIdea == null) {
            throw new AdminServiceException("Idea not found", 404);
        }

        String currentModerationStatus =
                String.valueOf(targetIdea.get("moderationStatus"));

        if ("Approved".equalsIgnoreCase(currentModerationStatus)
                && !action.equals("approve")) {

            throw new AdminServiceException(
                    "This idea has already been approved",
                    409
            );
        }

        ZCTable ideasTable = ZCObject.getInstance()
                .getTableInstance(IDEAS_TABLE_ID);

        ZCRowObject updateRow = ZCRowObject.getInstance();
        updateRow.set("ROWID", targetRowId);

        JSONObject result = new JSONObject();
        result.put("ideaId", ideaId);

        if (action.equals("approve")) {

            String title = String.valueOf(targetIdea.get("title"));
            String description =
                    String.valueOf(targetIdea.get("description"));

            JSONObject moduleDecision =
                    IdeaService.classifyIdea(title, description);

            String moduleId = moduleDecision.getString("moduleId");
            String moduleName = moduleDecision.getString("moduleName");

            updateRow.set("moderationStatus", "Approved");
            updateRow.set("moderationCategory", "valid");
            updateRow.set("moderationReason", "Approved by admin");
            updateRow.set("moduleId", moduleId);

            result.put("moderationStatus", "Approved");
            result.put("moduleId", moduleId);
            result.put("moduleName", moduleName);
            result.put(
                    "message",
                    "Idea approved and assigned to a module"
            );

        } else if (action.equals("decline")) {

            updateRow.set("moderationStatus", "Declined");
            updateRow.set("moderationReason", "Declined by admin");

            result.put("moderationStatus", "Declined");
            result.put("message", "Idea declined successfully");

        } else {

            updateRow.set("moderationStatus", "Pending Review");

            result.put("moderationStatus", "Pending Review");
            result.put("message", "Idea kept for admin review");
        }

        ArrayList<ZCRowObject> rowsToUpdate = new ArrayList<>();
        rowsToUpdate.add(updateRow);

        ideasTable.updateRows(rowsToUpdate);

        return result;
    }

    // Update the progress status of an approved idea
    public static JSONObject updateIdeaStatus(
            String ideaId,
            String newStatus
    ) throws Exception {

        long targetRowId;

        try {
            targetRowId = Long.parseLong(ideaId);
        } catch (NumberFormatException ex) {
            throw new AdminServiceException(
                    "Invalid idea ROWID",
                    400
            );
        }

        ZCRowObject targetIdea = findIdea(targetRowId);

        if (targetIdea == null) {
            throw new AdminServiceException("Idea not found", 404);
        }

        String moderationStatus =
                String.valueOf(targetIdea.get("moderationStatus"));

        if (!"Approved".equalsIgnoreCase(moderationStatus)) {

            throw new AdminServiceException(
                    "Only approved ideas can have their progress updated",
                    409
            );
        }
        

        ZCTable ideasTable = ZCObject.getInstance()
                .getTableInstance(IDEAS_TABLE_ID);

        ZCRowObject updateRow = ZCRowObject.getInstance();
        updateRow.set("ROWID", targetRowId);
        updateRow.set("status", newStatus);

        ArrayList<ZCRowObject> rowsToUpdate = new ArrayList<>();
        rowsToUpdate.add(updateRow);

        ideasTable.updateRows(rowsToUpdate);

        JSONObject result = new JSONObject();

        result.put("ideaId", ideaId);
        result.put("status", newStatus);
        result.put(
                "message",
                "Idea progress updated successfully"
        );

        return result;
    }

public static JSONObject deleteIdea(String ideaId)
        throws Exception {

    long targetRowId;

    try {
        targetRowId = Long.parseLong(ideaId);
    } catch (NumberFormatException ex) {
        throw new AdminServiceException(
                "Invalid idea ROWID", 400
        );
    }

    // Verify that the idea exists
    ZCRowObject targetIdea = findIdea(targetRowId);

    if (targetIdea == null) {
        throw new AdminServiceException("Idea not found", 404);
    }

    // Get the related tables
    ZCTable votesTable = ZCObject.getInstance()
            .getTableInstance(VOTES_TABLE_ID);

    ZCTable commentsTable = ZCObject.getInstance()
            .getTableInstance(COMMENTS_TABLE_ID);

    ZCTable ideasTable = ZCObject.getInstance()
            .getTableInstance(IDEAS_TABLE_ID);

    // Collect all related vote ROWIDs
    ArrayList<Long> voteIds = new ArrayList<>();
    String nextToken = null;

    do {
        ZCRowPagedResponse page =
                votesTable.getPagedRows(nextToken, 200);

        for (ZCRowObject vote : page.getRows()) {
            if (ideaId.equals(String.valueOf(vote.get("ideaId")))) {
                voteIds.add(Long.parseLong(
                        String.valueOf(vote.get("ROWID"))
                ));
            }
        }

        if (page.moreRecordsAvailable()) {
            nextToken = page.getNextToken();
        } else {
            break;
        }

    } while (true);

    // Collect all related comment ROWIDs
    ArrayList<Long> commentIds = new ArrayList<>();
    nextToken = null;

    do {
        ZCRowPagedResponse page =
                commentsTable.getPagedRows(nextToken, 200);

        for (ZCRowObject comment : page.getRows()) {
            if (ideaId.equals(String.valueOf(comment.get("ideaId")))) {
                commentIds.add(Long.parseLong(
                        String.valueOf(comment.get("ROWID"))
                ));
            }
        }

        if (page.moreRecordsAvailable()) {
            nextToken = page.getNextToken();
        } else {
            break;
        }

    } while (true);

    // Delete associated votes
    for (Long voteId : voteIds) {
        votesTable.deleteRow(voteId);
    }

    // Delete associated comments
    for (Long commentId : commentIds) {
        commentsTable.deleteRow(commentId);
    }

    // Finally, delete the idea
    ideasTable.deleteRow(targetRowId);

    JSONObject result = new JSONObject();
    result.put("message", "Idea deleted successfully");
    result.put("ideaId", ideaId);
    result.put("deletedVotes", voteIds.size());
    result.put("deletedComments", commentIds.size());

    return result;
}

}