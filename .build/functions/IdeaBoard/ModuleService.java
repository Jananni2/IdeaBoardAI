import com.zc.component.object.ZCObject;
import com.zc.component.object.ZCRowObject;
import com.zc.component.object.ZCRowPagedResponse;
import com.zc.component.object.ZCTable;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;

public class ModuleService {

    private static final String MODULES_TABLE_ID =
            "103948000000110037";

    // GET modules: retrieve all modules
    public static JSONArray getModules() throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(MODULES_TABLE_ID);

        ZCRowPagedResponse result =
                table.getPagedRows(null, 200);

        JSONArray modules = new JSONArray();

        for (ZCRowObject row : result.getRows()) {

            JSONObject module = new JSONObject();

           module.put("id", row.get("ROWID"));
            module.put("name", row.get("name"));
            module.put("description", row.get("description"));

            modules.put(module);
        }

        return modules;
    }

    // POST modules: create a new module
    public static JSONObject createModule(
            String name,
            String description
    ) throws Exception {

        ZCTable table = ZCObject.getInstance()
                .getTableInstance(MODULES_TABLE_ID);

        ZCRowObject row = ZCRowObject.getInstance();

        row.set("name", name);
        row.set("description", description);

        ZCRowObject createdRow = table.insertRow(row);

        JSONObject result = new JSONObject();

        result.put("message", "Module created successfully");
        result.put("moduleId", createdRow.get("ROWID").toString());
        result.put("moduleName", name);

        return result;
    }

// DELETE module while preserving its ideas
public static JSONObject deleteModule(String moduleId)
        throws Exception {

    if (moduleId == null || !moduleId.matches("\\d+")) {
        throw new IllegalArgumentException("Invalid module ID");
    }

    long targetId = Long.parseLong(moduleId);

    ZCTable modulesTable = ZCObject.getInstance()
            .getTableInstance(MODULES_TABLE_ID);

    // First, verify that the module exists
    boolean moduleExists = false;
    String nextToken = null;

    do {
        ZCRowPagedResponse page =
                modulesTable.getPagedRows(nextToken, 200);

        for (ZCRowObject module : page.getRows()) {
            if (targetId == Long.parseLong(
                    String.valueOf(module.get("ROWID")))) {
                moduleExists = true;
                break;
            }
        }

        if (moduleExists || !page.moreRecordsAvailable()) {
            break;
        }

        nextToken = page.getNextToken();

    } while (true);

    if (!moduleExists) {
        throw new IllegalArgumentException("Module not found");
    }

    // Find all ideas belonging to this module
    String ideasTableId = "103948000000110762";

    ZCTable ideasTable = ZCObject.getInstance()
            .getTableInstance(ideasTableId);

    ArrayList<ZCRowObject> affectedIdeas = new ArrayList<>();

    nextToken = null;

    do {
        ZCRowPagedResponse page =
                ideasTable.getPagedRows(nextToken, 200);

        for (ZCRowObject idea : page.getRows()) {

            if (moduleId.equals(
                    String.valueOf(idea.get("moduleId")))) {

                idea.set("moduleId", null);
                affectedIdeas.add(idea);
            }
        }

        if (page.moreRecordsAvailable()) {
            nextToken = page.getNextToken();
        } else {
            break;
        }

    } while (true);

    // Update affected ideas before deleting the module
    if (!affectedIdeas.isEmpty()) {
        ideasTable.updateRows(affectedIdeas);
    }

    // Finally, delete the module
    modulesTable.deleteRow(targetId);

    JSONObject result = new JSONObject();
    result.put("message", "Module deleted successfully");
    result.put("moduleId", moduleId);
    result.put("unassignedIdeas", affectedIdeas.size());

    return result;
}

}