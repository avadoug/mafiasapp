package com.contextvault.app;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public final class QuickCapture {
    public String id = UUID.randomUUID().toString();
    public String text = "";
    public long createdAt = System.currentTimeMillis();
    public String attachedProjectId = "";
    public String status = "open";

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("text", text);
        object.put("createdAt", createdAt);
        object.put("attachedProjectId", attachedProjectId);
        object.put("status", status);
        return object;
    }

    public static QuickCapture fromJson(JSONObject object) {
        QuickCapture capture = new QuickCapture();
        capture.id = object.optString("id", capture.id);
        capture.text = object.optString("text", "");
        capture.createdAt = object.optLong("createdAt", System.currentTimeMillis());
        capture.attachedProjectId = object.optString("attachedProjectId", "");
        capture.status = object.optString("status", "open");
        return capture;
    }
}
