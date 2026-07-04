package com.contextvault.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public final class VaultStore {
    private static final String FILE_NAME = "context_vault_data.json";
    private final File file;

    public final ArrayList<VaultProject> projects = new ArrayList<>();
    public final ArrayList<QuickCapture> quickCaptures = new ArrayList<>();

    public VaultStore(Context context) {
        file = new File(context.getFilesDir(), FILE_NAME);
    }

    public void load() throws IOException, JSONException {
        projects.clear();
        quickCaptures.clear();
        if (!file.exists()) {
            return;
        }
        readFromJson(new JSONObject(readFile(file)));
    }

    public void save() throws IOException, JSONException {
        JSONObject object = toJson();
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write(object.toString(2));
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("schemaVersion", 1);
        object.put("appName", "Context Vault");
        object.put("exportedAt", System.currentTimeMillis());

        JSONArray projectArray = new JSONArray();
        for (VaultProject project : projects) {
            projectArray.put(project.toJson());
        }
        object.put("projects", projectArray);

        JSONArray captureArray = new JSONArray();
        for (QuickCapture capture : quickCaptures) {
            captureArray.put(capture.toJson());
        }
        object.put("quickCaptures", captureArray);
        return object;
    }

    public int mergeBackup(String json) throws JSONException {
        JSONObject object = new JSONObject(json);
        JSONArray importedProjects = object.optJSONArray("projects");
        JSONArray importedCaptures = object.optJSONArray("quickCaptures");
        int count = 0;

        if (importedProjects != null) {
            for (int i = 0; i < importedProjects.length(); i++) {
                JSONObject projectObject = importedProjects.optJSONObject(i);
                if (projectObject != null) {
                    VaultProject incoming = VaultProject.fromJson(projectObject);
                    VaultProject existing = findProject(incoming.id);
                    if (existing == null) {
                        projects.add(incoming);
                    } else {
                        projects.remove(existing);
                        projects.add(incoming);
                    }
                    count++;
                }
            }
        }

        if (importedCaptures != null) {
            for (int i = 0; i < importedCaptures.length(); i++) {
                JSONObject captureObject = importedCaptures.optJSONObject(i);
                if (captureObject != null) {
                    QuickCapture incoming = QuickCapture.fromJson(captureObject);
                    QuickCapture existing = findCapture(incoming.id);
                    if (existing == null) {
                        quickCaptures.add(incoming);
                    } else {
                        quickCaptures.remove(existing);
                        quickCaptures.add(incoming);
                    }
                }
            }
        }
        sortProjects();
        return count;
    }

    public VaultProject createProject(String title) {
        VaultProject project = new VaultProject();
        project.title = title == null || title.trim().isEmpty() ? "New Project" : title.trim();
        project.platformTarget = "Gemini Free";
        PromptBuilder.ensureFields(project);
        project.currentStatePrompt = PromptBuilder.generate(project);
        projects.add(0, project);
        return project;
    }

    public VaultProject createProjectFromText(String title, String text) {
        VaultProject project = createProject(title);
        project.rawNotes = text == null ? "" : text;
        project.currentStatePrompt = project.rawNotes;
        project.manualPromptEdited = true;
        project.updatedAt = System.currentTimeMillis();
        return project;
    }

    public VaultProject duplicateProject(VaultProject source) {
        VaultProject copy = VaultProject.fromJson(sourceJson(source));
        copy.id = java.util.UUID.randomUUID().toString();
        copy.title = source.title + " Copy";
        copy.createdAt = System.currentTimeMillis();
        copy.updatedAt = copy.createdAt;
        for (VaultVersion version : copy.versions) {
            version.projectId = copy.id;
        }
        projects.add(0, copy);
        return copy;
    }

    public VaultProject findProject(String id) {
        if (id == null) {
            return null;
        }
        for (VaultProject project : projects) {
            if (id.equals(project.id)) {
                return project;
            }
        }
        return null;
    }

    public QuickCapture findCapture(String id) {
        if (id == null) {
            return null;
        }
        for (QuickCapture capture : quickCaptures) {
            if (id.equals(capture.id)) {
                return capture;
            }
        }
        return null;
    }

    public void sortProjects() {
        Collections.sort(projects, new Comparator<VaultProject>() {
            @Override
            public int compare(VaultProject left, VaultProject right) {
                if (left.isFavorite != right.isFavorite) {
                    return left.isFavorite ? -1 : 1;
                }
                return Long.compare(right.updatedAt, left.updatedAt);
            }
        });
    }

    public String combinedVersionsText() {
        StringBuilder builder = new StringBuilder();
        builder.append("CONTEXT VAULT VERSION EXPORT\n\n");
        for (VaultProject project : projects) {
            builder.append("PROJECT: ").append(project.title).append("\n");
            builder.append("ID: ").append(project.id).append("\n\n");
            if (project.versions.isEmpty()) {
                builder.append("No versions saved.\n\n");
            }
            for (VaultVersion version : project.versions) {
                builder.append("VERSION ").append(version.versionNumber).append(": ");
                builder.append(version.title == null || version.title.trim().isEmpty() ? "Untitled" : version.title.trim()).append("\n");
                builder.append("CREATED: ").append(version.createdAt).append("\n\n");
                builder.append(version.statePrompt == null ? "" : version.statePrompt).append("\n");
                builder.append("\n---\n\n");
            }
            builder.append("========================================\n\n");
        }
        return builder.toString();
    }

    private void readFromJson(JSONObject object) {
        JSONArray projectArray = object.optJSONArray("projects");
        if (projectArray != null) {
            for (int i = 0; i < projectArray.length(); i++) {
                JSONObject projectObject = projectArray.optJSONObject(i);
                if (projectObject != null) {
                    projects.add(VaultProject.fromJson(projectObject));
                }
            }
        }

        JSONArray captureArray = object.optJSONArray("quickCaptures");
        if (captureArray != null) {
            for (int i = 0; i < captureArray.length(); i++) {
                JSONObject captureObject = captureArray.optJSONObject(i);
                if (captureObject != null) {
                    quickCaptures.add(QuickCapture.fromJson(captureObject));
                }
            }
        }
        sortProjects();
    }

    private static String readFile(File file) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
        }
        return builder.toString();
    }

    private static JSONObject sourceJson(VaultProject project) {
        try {
            return project.toJson();
        } catch (JSONException error) {
            return new JSONObject();
        }
    }
}
