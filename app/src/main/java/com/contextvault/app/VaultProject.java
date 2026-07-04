package com.contextvault.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class VaultProject {
    public String id = UUID.randomUUID().toString();
    public String title = "New Project";
    public String description = "";
    public ArrayList<String> tags = new ArrayList<>();
    public String platformTarget = "Gemini Free";
    public long createdAt = System.currentTimeMillis();
    public long updatedAt = System.currentTimeMillis();
    public boolean isFavorite = false;
    public boolean isArchived = false;
    public String activeTemplate = PromptBuilder.TEMPLATE_GENERAL;
    public LinkedHashMap<String, String> fields = new LinkedHashMap<>();
    public String rawNotes = "";
    public String currentStatePrompt = "";
    public boolean manualPromptEdited = false;
    public ArrayList<VaultVersion> versions = new ArrayList<>();

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("title", title);
        object.put("description", description);
        object.put("platformTarget", platformTarget);
        object.put("createdAt", createdAt);
        object.put("updatedAt", updatedAt);
        object.put("isFavorite", isFavorite);
        object.put("isArchived", isArchived);
        object.put("activeTemplate", activeTemplate);
        object.put("rawNotes", rawNotes);
        object.put("currentStatePrompt", currentStatePrompt);
        object.put("manualPromptEdited", manualPromptEdited);

        JSONArray tagsArray = new JSONArray();
        for (String tag : tags) {
            tagsArray.put(tag);
        }
        object.put("tags", tagsArray);

        JSONObject fieldsObject = new JSONObject();
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            fieldsObject.put(entry.getKey(), entry.getValue());
        }
        object.put("fields", fieldsObject);

        JSONArray versionsArray = new JSONArray();
        for (VaultVersion version : versions) {
            versionsArray.put(version.toJson());
        }
        object.put("versions", versionsArray);
        return object;
    }

    public static VaultProject fromJson(JSONObject object) {
        VaultProject project = new VaultProject();
        project.id = object.optString("id", project.id);
        project.title = object.optString("title", "New Project");
        project.description = object.optString("description", "");
        project.platformTarget = object.optString("platformTarget", "Gemini Free");
        project.createdAt = object.optLong("createdAt", System.currentTimeMillis());
        project.updatedAt = object.optLong("updatedAt", project.createdAt);
        project.isFavorite = object.optBoolean("isFavorite", false);
        project.isArchived = object.optBoolean("isArchived", false);
        project.activeTemplate = object.optString("activeTemplate", PromptBuilder.TEMPLATE_GENERAL);
        project.rawNotes = object.optString("rawNotes", "");
        project.currentStatePrompt = object.optString("currentStatePrompt", "");
        project.manualPromptEdited = object.optBoolean("manualPromptEdited", false);

        JSONArray tagsArray = object.optJSONArray("tags");
        if (tagsArray != null) {
            for (int i = 0; i < tagsArray.length(); i++) {
                String tag = tagsArray.optString(i, "").trim();
                if (!tag.isEmpty()) {
                    project.tags.add(tag);
                }
            }
        }

        JSONObject fieldsObject = object.optJSONObject("fields");
        if (fieldsObject != null) {
            String[] names = JSONObject.getNames(fieldsObject);
            if (names != null) {
                for (String name : names) {
                    project.fields.put(name, fieldsObject.optString(name, ""));
                }
            }
        }

        JSONArray versionsArray = object.optJSONArray("versions");
        if (versionsArray != null) {
            for (int i = 0; i < versionsArray.length(); i++) {
                JSONObject versionObject = versionsArray.optJSONObject(i);
                if (versionObject != null) {
                    project.versions.add(VaultVersion.fromJson(versionObject));
                }
            }
        }
        return project;
    }

    public int nextVersionNumber() {
        int max = 0;
        for (VaultVersion version : versions) {
            if (version.versionNumber > max) {
                max = version.versionNumber;
            }
        }
        return max + 1;
    }
}
