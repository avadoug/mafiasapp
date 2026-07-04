package com.contextvault.app;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class VaultVersion {
    public String id = UUID.randomUUID().toString();
    public String projectId = "";
    public int versionNumber = 1;
    public String title = "";
    public long createdAt = System.currentTimeMillis();
    public String statePrompt = "";
    public String rawNotesSnapshot = "";
    public LinkedHashMap<String, String> structuredFieldsSnapshot = new LinkedHashMap<>();

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("projectId", projectId);
        object.put("versionNumber", versionNumber);
        object.put("title", title);
        object.put("createdAt", createdAt);
        object.put("statePrompt", statePrompt);
        object.put("rawNotesSnapshot", rawNotesSnapshot);

        JSONObject fields = new JSONObject();
        for (Map.Entry<String, String> entry : structuredFieldsSnapshot.entrySet()) {
            fields.put(entry.getKey(), entry.getValue());
        }
        object.put("structuredFieldsSnapshot", fields);
        return object;
    }

    public static VaultVersion fromJson(JSONObject object) {
        VaultVersion version = new VaultVersion();
        version.id = object.optString("id", version.id);
        version.projectId = object.optString("projectId", "");
        version.versionNumber = object.optInt("versionNumber", 1);
        version.title = object.optString("title", "");
        version.createdAt = object.optLong("createdAt", System.currentTimeMillis());
        version.statePrompt = object.optString("statePrompt", "");
        version.rawNotesSnapshot = object.optString("rawNotesSnapshot", "");

        JSONObject fields = object.optJSONObject("structuredFieldsSnapshot");
        if (fields != null) {
            String[] names = JSONObject.getNames(fields);
            if (names != null) {
                for (String name : names) {
                    version.structuredFieldsSnapshot.put(name, fields.optString(name, ""));
                }
            }
        }
        return version;
    }
}
