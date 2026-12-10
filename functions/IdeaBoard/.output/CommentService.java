import com.zc.component.object.ZCObject;
import com.zc.component.object.ZCRowObject;
import com.zc.component.object.ZCRowPagedResponse;
import com.zc.component.object.ZCTable;

import org.json.JSONArray;
import org.json.JSONObject;

public class CommentService {

    private static final String COMMENTS_TABLE_ID =
            "103948000000127498";

    // Add a comment
    public static void addComment(
            String userId,
            String ideaId,
            String commentText
    ) throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(COMMENTS_TABLE_ID);

        ZCRowObject row = ZCRowObject.getInstance();

        row.set("userId", userId);
        row.set("ideaId", ideaId);
        row.set("text", commentText);

        table.insertRow(row);
    }

    // Get comments for an idea
    public static JSONArray getComments(String ideaId)
            throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(COMMENTS_TABLE_ID);

        ZCRowPagedResponse result =
                table.getPagedRows(null, 200);

        JSONArray comments = new JSONArray();

        for (ZCRowObject row : result.getRows()) {

            if (ideaId.equals(
                    String.valueOf(row.get("ideaId")))) {

                JSONObject comment = new JSONObject();

                comment.put("ROWID", row.get("ROWID"));
                comment.put("userId", row.get("userId"));
                comment.put("ideaId", row.get("ideaId"));
                comment.put("text", row.get("text"));
                comment.put("createdAt", row.get("createdAt"));

                comments.put(comment);
            }
        }

        return comments;
    }
}