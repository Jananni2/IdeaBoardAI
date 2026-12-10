import com.zc.component.object.ZCObject;
import com.zc.component.object.ZCRowObject;
import com.zc.component.object.ZCRowPagedResponse;
import com.zc.component.object.ZCTable;

import org.json.JSONObject;

public class VoteService {

    private static final String VOTES_TABLE_ID =
            "103948000000127133";

    // Add a vote
    public static boolean addVote(
            String userId,
            String ideaId
    ) throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(VOTES_TABLE_ID);

        ZCRowPagedResponse result =
                table.getPagedRows(null, 200);

        for (ZCRowObject existingVote : result.getRows()) {

            if (userId.equals(
                    String.valueOf(existingVote.get("userId")))
                    && ideaId.equals(
                    String.valueOf(existingVote.get("ideaId")))) {

                return false;
            }
        }

        ZCRowObject row = ZCRowObject.getInstance();

        row.set("userId", userId);
        row.set("ideaId", ideaId);

        table.insertRow(row);

        return true;
    }

    // Remove a vote
    public static boolean removeVote(
            String userId,
            String ideaId
    ) throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(VOTES_TABLE_ID);

        String nextToken = null;

        do {

            ZCRowPagedResponse result =
                    table.getPagedRows(nextToken, 200);

            for (ZCRowObject vote : result.getRows()) {

                String storedUserId =
                        String.valueOf(vote.get("userId"));

                String storedIdeaId =
                        String.valueOf(vote.get("ideaId"));

                if (userId.equals(storedUserId)
                        && ideaId.equals(storedIdeaId)) {

                    long voteRowId = Long.parseLong(
                            String.valueOf(vote.get("ROWID"))
                    );

                    table.deleteRow(voteRowId);

                    return true;
                }
            }

            if (result.moreRecordsAvailable()) {
                nextToken = result.getNextToken();
            } else {
                break;
            }

        } while (true);

        return false;
    }

    // Get vote count and check whether the user has voted
    public static JSONObject getVoteDetails(
            String ideaId,
            String userId
    ) throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(VOTES_TABLE_ID);

        ZCRowPagedResponse result =
                table.getPagedRows(null, 200);

        int voteCount = 0;
        boolean hasVoted = false;

        for (ZCRowObject vote : result.getRows()) {

            if (ideaId.equals(
                    String.valueOf(vote.get("ideaId")))) {

                voteCount++;

                if (userId != null
                        && userId.equals(
                        String.valueOf(vote.get("userId")))) {

                    hasVoted = true;
                }
            }
        }

        JSONObject responseBody = new JSONObject();

        responseBody.put("ideaId", ideaId);
        responseBody.put("voteCount", voteCount);
        responseBody.put("hasVoted", hasVoted);

        return responseBody;
    }
}