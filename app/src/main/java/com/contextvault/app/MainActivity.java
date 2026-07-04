package com.contextvault.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(16, 19, 24);
    private static final int SURFACE = Color.rgb(25, 32, 42);
    private static final int SURFACE_2 = Color.rgb(33, 42, 53);
    private static final int BORDER = Color.rgb(59, 72, 88);
    private static final int TEXT = Color.rgb(238, 244, 248);
    private static final int MUTED = Color.rgb(163, 176, 190);
    private static final int ACCENT = Color.rgb(79, 209, 197);
    private static final int ACCENT_2 = Color.rgb(192, 132, 252);
    private static final int WARN = Color.rgb(246, 196, 83);
    private static final int DANGER = Color.rgb(240, 105, 105);

    private static final int REQ_EXPORT_TEXT = 2001;
    private static final int REQ_EXPORT_JSON = 2002;
    private static final int REQ_IMPORT_TEXT = 2003;
    private static final int REQ_IMPORT_JSON = 2004;

    private final Handler autosaveHandler = new Handler(Looper.getMainLooper());
    private VaultStore store;
    private SharedPreferences prefs;
    private VaultProject currentProject;
    private TextView autosaveStatus;
    private String pendingExportText = "";
    private boolean bigText;
    private boolean showArchived;
    private String activeTab = "Fields";

    private interface ValueSetter {
        void set(String value);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(BG);
        window.setNavigationBarColor(BG);

        prefs = getSharedPreferences("context_vault_prefs", MODE_PRIVATE);
        bigText = prefs.getBoolean("bigText", false);
        store = new VaultStore(this);
        try {
            store.load();
        } catch (Exception error) {
            toast("Could not load local vault: " + error.getMessage());
        }
        showHome();
    }

    @Override
    public void onBackPressed() {
        if (currentProject != null) {
            saveNow();
            showHome();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveNow();
    }

    private void showHome() {
        currentProject = null;
        activeTab = "Fields";
        LinearLayout root = screen("Context Vault", "Portable save-states for Gemini and other AI chats.");

        LinearLayout actions = actionRow(root);
        addButton(actions, "New Project", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showNewProjectDialog();
            }
        });
        addButton(actions, "Quick Capture", ACCENT_2, Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showQuickCapture();
            }
        });
        addButton(actions, "Import Backup", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                importJsonBackup();
            }
        });
        addButton(actions, bigText ? "Big Text: On" : "Big Text: Off", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                bigText = !bigText;
                prefs.edit().putBoolean("bigText", bigText).apply();
                showHome();
            }
        });

        EditText search = editText("", "Search projects, tags, or notes", 1);
        root.addView(search, matchWrap());

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list, matchWrap());
        renderProjectList(list, "");
        watch(search, new ValueSetter() {
            @Override
            public void set(String value) {
                renderProjectList(list, value);
            }
        });

        renderQuickCapturePreview(root);
    }

    private void renderProjectList(LinearLayout list, String query) {
        list.removeAllViews();

        LinearLayout row = actionRow(list);
        addButton(row, showArchived ? "Hide Archived" : "Show Archived", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showArchived = !showArchived;
                renderProjectList(list, query);
            }
        });

        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.US);
        int shown = 0;
        store.sortProjects();
        for (final VaultProject project : store.projects) {
            if (!showArchived && project.isArchived) {
                continue;
            }
            if (!matches(project, normalizedQuery)) {
                continue;
            }
            shown++;
            LinearLayout card = card(list);
            String prefix = project.isFavorite ? "Favorite: " : "";
            addText(card, prefix + project.title, 20, TEXT, Typeface.BOLD);
            addText(card, project.description.trim().isEmpty() ? "No description yet." : project.description, 14, MUTED, Typeface.NORMAL);
            addText(card, "Target: " + project.platformTarget + "   Updated: " + formatTime(project.updatedAt), 12, MUTED, Typeface.NORMAL);
            if (!project.tags.isEmpty()) {
                addText(card, "Tags: " + join(project.tags, ", "), 12, ACCENT, Typeface.NORMAL);
            }
            if (project.isArchived) {
                addText(card, "Archived", 12, WARN, Typeface.BOLD);
            }

            LinearLayout actions = actionRow(card);
            addButton(actions, "Open", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showProject(project, "Fields");
                }
            });
            addButton(actions, "Copy State", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    copyText("Context Vault Save State", currentPrompt(project));
                }
            });
            addButton(actions, project.isFavorite ? "Unstar" : "Star", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    project.isFavorite = !project.isFavorite;
                    project.updatedAt = System.currentTimeMillis();
                    saveNow();
                    renderProjectList(list, query);
                }
            });
            addButton(actions, project.isArchived ? "Unarchive" : "Archive", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    project.isArchived = !project.isArchived;
                    project.updatedAt = System.currentTimeMillis();
                    saveNow();
                    renderProjectList(list, query);
                }
            });
            addButton(actions, "Duplicate", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    VaultProject copy = store.duplicateProject(project);
                    saveNow();
                    showProject(copy, "Fields");
                }
            });
        }

        if (shown == 0) {
            LinearLayout empty = card(list);
            addText(empty, "No projects found.", 18, TEXT, Typeface.BOLD);
            addText(empty, "Create a project, paste notes, generate a save-state, then copy it into Gemini.", 14, MUTED, Typeface.NORMAL);
        }
    }

    private void renderQuickCapturePreview(LinearLayout root) {
        int openCount = 0;
        for (QuickCapture capture : store.quickCaptures) {
            if (!"deleted".equals(capture.status) && (capture.attachedProjectId == null || capture.attachedProjectId.trim().isEmpty())) {
                openCount++;
            }
        }
        if (openCount == 0) {
            return;
        }
        LinearLayout card = card(root);
        addText(card, "Open Quick Captures: " + openCount, 16, TEXT, Typeface.BOLD);
        addText(card, "Small notes waiting to be attached to a project.", 13, MUTED, Typeface.NORMAL);
        LinearLayout row = actionRow(card);
        addButton(row, "Review Captures", ACCENT_2, Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showQuickCapture();
            }
        });
    }

    private void showProject(final VaultProject project, String tab) {
        currentProject = project;
        activeTab = tab;
        PromptBuilder.ensureFields(project);
        if (!project.manualPromptEdited || project.currentStatePrompt.trim().isEmpty()) {
            project.currentStatePrompt = PromptBuilder.generate(project);
        }

        LinearLayout root = screen(project.title, project.platformTarget + " save-state");
        LinearLayout topActions = actionRow(root);
        addButton(topActions, "Back", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveNow();
                showHome();
            }
        });
        addButton(topActions, "Copy State Prompt", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                copyText("Context Vault Save State", currentPrompt(project));
            }
        });
        addButton(topActions, "Open Gemini", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openGemini();
            }
        });

        autosaveStatus = addText(root, "Saved locally", 12, MUTED, Typeface.NORMAL);
        renderProjectMeta(root, project);
        renderTabs(root, project);

        if ("Fields".equals(activeTab)) {
            renderFields(root, project);
        } else if ("Raw Notes".equals(activeTab)) {
            renderRawNotes(root, project);
        } else if ("Generated Prompt".equals(activeTab)) {
            renderGeneratedPrompt(root, project);
        } else if ("Versions".equals(activeTab)) {
            renderVersions(root, project);
        } else {
            renderExport(root, project);
        }
    }

    private void renderProjectMeta(LinearLayout root, final VaultProject project) {
        LinearLayout card = card(root);
        addText(card, "Project Details", 16, TEXT, Typeface.BOLD);

        final EditText title = editText(project.title, "Project title", 1);
        card.addView(title, matchWrap());
        watch(title, new ValueSetter() {
            @Override
            public void set(String value) {
                project.title = value.trim().isEmpty() ? "Untitled Project" : value;
                markProjectChanged(project, true);
            }
        });

        final EditText description = editText(project.description, "Description", 2);
        card.addView(description, matchWrap());
        watch(description, new ValueSetter() {
            @Override
            public void set(String value) {
                project.description = value;
                markProjectChanged(project, false);
            }
        });

        final EditText tags = editText(join(project.tags, ", "), "Tags: business, coding, Gemini", 1);
        card.addView(tags, matchWrap());
        watch(tags, new ValueSetter() {
            @Override
            public void set(String value) {
                project.tags = parseTags(value);
                markProjectChanged(project, false);
            }
        });

        final EditText platform = editText(project.platformTarget, "Platform target, default Gemini Free", 1);
        card.addView(platform, matchWrap());
        watch(platform, new ValueSetter() {
            @Override
            public void set(String value) {
                project.platformTarget = value.trim().isEmpty() ? "Gemini Free" : value;
                markProjectChanged(project, true);
            }
        });

        LinearLayout row = actionRow(card);
        addButton(row, "Template: " + project.activeTemplate, SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showTemplateDialog(project);
            }
        });
        addButton(row, project.isFavorite ? "Unstar" : "Star", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                project.isFavorite = !project.isFavorite;
                markProjectChanged(project, false);
                showProject(project, activeTab);
            }
        });
        addButton(row, project.isArchived ? "Unarchive" : "Archive", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                project.isArchived = !project.isArchived;
                markProjectChanged(project, false);
                showProject(project, activeTab);
            }
        });
    }

    private void renderTabs(LinearLayout root, final VaultProject project) {
        LinearLayout tabs = actionRow(root);
        addTab(tabs, project, "Fields");
        addTab(tabs, project, "Raw Notes");
        addTab(tabs, project, "Generated Prompt");
        addTab(tabs, project, "Versions");
        addTab(tabs, project, "Export");
    }

    private void addTab(LinearLayout row, final VaultProject project, final String tab) {
        int bg = activeTab.equals(tab) ? ACCENT : SURFACE_2;
        int color = activeTab.equals(tab) ? Color.rgb(7, 28, 30) : TEXT;
        addButton(row, tab, bg, color, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveNow();
                showProject(project, tab);
            }
        });
    }

    private void renderFields(LinearLayout root, final VaultProject project) {
        LinearLayout scoreCard = card(root);
        addText(scoreCard, "Memory Strength: " + PromptBuilder.memoryLabel(project), 18, scoreColor(project), Typeface.BOLD);
        addText(scoreCard, PromptBuilder.checklistText(project), 13, MUTED, Typeface.NORMAL);

        TemplateDef template = PromptBuilder.getTemplate(project.activeTemplate);
        addText(scoreCard, "Template: " + template.name, 13, ACCENT, Typeface.BOLD);
        addText(scoreCard, template.description, 13, MUTED, Typeface.NORMAL);

        LinearLayout form = card(root);
        addText(form, "Save-State Builder", 18, TEXT, Typeface.BOLD);
        for (final FieldDef field : PromptBuilder.fieldsForTemplate(project.activeTemplate)) {
            addText(form, field.label, 14, TEXT, Typeface.BOLD);
            EditText edit = editText(project.fields.get(field.key), field.hint, field.minLines);
            form.addView(edit, matchWrap());
            watch(edit, new ValueSetter() {
                @Override
                public void set(String value) {
                    project.fields.put(field.key, value);
                    markProjectChanged(project, true);
                }
            });
        }
    }

    private void renderRawNotes(LinearLayout root, final VaultProject project) {
        LinearLayout card = card(root);
        addText(card, "Raw Conversation Notes", 18, TEXT, Typeface.BOLD);
        addText(card, "Paste messy transcripts, AI responses, decisions, screenshots you typed out, or anything the next chat should not lose.", 13, MUTED, Typeface.NORMAL);

        EditText raw = editText(project.rawNotes, "Paste raw notes here", 10);
        card.addView(raw, matchWrap());
        watch(raw, new ValueSetter() {
            @Override
            public void set(String value) {
                project.rawNotes = value;
                markProjectChanged(project, true);
            }
        });

        LinearLayout row = actionRow(card);
        addButton(row, "Copy Gemini Summarizer Prompt", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                copyText("Gemini Summarizer Prompt", PromptBuilder.summarizerPrompt(project));
            }
        });
        addButton(row, "Share Summarizer", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                shareText("Gemini Summarizer Prompt", PromptBuilder.summarizerPrompt(project));
            }
        });
        addButton(row, "Append Open Captures", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                appendOpenCaptures(project);
            }
        });
        addButton(row, "Open Gemini", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openGemini();
            }
        });
    }

    private void renderGeneratedPrompt(LinearLayout root, final VaultProject project) {
        LinearLayout card = card(root);
        addText(card, "Generated Prompt", 18, TEXT, Typeface.BOLD);
        addText(card, "This is the text to paste into a new Gemini chat.", 13, MUTED, Typeface.NORMAL);

        EditText prompt = editText(currentPrompt(project), "Generated save-state prompt", 14);
        card.addView(prompt, matchWrap());
        watch(prompt, new ValueSetter() {
            @Override
            public void set(String value) {
                project.currentStatePrompt = value;
                project.manualPromptEdited = true;
                markProjectChanged(project, false);
            }
        });

        LinearLayout row = actionRow(card);
        addButton(row, "Copy", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                copyText("Context Vault Save State", project.currentStatePrompt);
            }
        });
        addButton(row, "Share", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                shareText(project.title + " Save State", project.currentStatePrompt);
            }
        });
        addButton(row, "Export TXT", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                exportText(safeFileName(project.title, "txt"), project.currentStatePrompt);
            }
        });
        addButton(row, "Save Version", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showCreateVersionDialog(project);
            }
        });
        addButton(row, "Regenerate", WARN, Color.rgb(45, 32, 4), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                project.manualPromptEdited = false;
                project.currentStatePrompt = PromptBuilder.generate(project);
                markProjectChanged(project, false);
                showProject(project, "Generated Prompt");
            }
        });
        addButton(row, "Open Gemini", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openGemini();
            }
        });
    }

    private void renderVersions(LinearLayout root, final VaultProject project) {
        LinearLayout card = card(root);
        addText(card, "Version History", 18, TEXT, Typeface.BOLD);
        addText(card, "Save important checkpoints before major edits or before pasting into Gemini.", 13, MUTED, Typeface.NORMAL);
        LinearLayout row = actionRow(card);
        addButton(row, "Create Version", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showCreateVersionDialog(project);
            }
        });

        if (project.versions.isEmpty()) {
            addText(card, "No versions yet.", 14, MUTED, Typeface.NORMAL);
            return;
        }

        for (int i = project.versions.size() - 1; i >= 0; i--) {
            final VaultVersion version = project.versions.get(i);
            LinearLayout item = card(root);
            addText(item, "Version " + version.versionNumber + ": " + blank(version.title, "Untitled"), 16, TEXT, Typeface.BOLD);
            addText(item, "Saved: " + formatTime(version.createdAt), 12, MUTED, Typeface.NORMAL);
            addText(item, preview(version.statePrompt, 220), 13, MUTED, Typeface.NORMAL);
            LinearLayout actions = actionRow(item);
            addButton(actions, "View", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showTextDialog("Version " + version.versionNumber, version.statePrompt);
                }
            });
            addButton(actions, "Copy", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    copyText("Context Vault Version", version.statePrompt);
                }
            });
            addButton(actions, "Restore", WARN, Color.rgb(45, 32, 4), new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmRestore(project, version);
                }
            });
            addButton(actions, "Duplicate", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    duplicateVersion(project, version);
                }
            });
            addButton(actions, "Export TXT", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    exportText(safeFileName(project.title + "_v" + version.versionNumber, "txt"), version.statePrompt);
                }
            });
        }
    }

    private void renderExport(LinearLayout root, final VaultProject project) {
        LinearLayout card = card(root);
        addText(card, "Export, Import, and Gemini Handoff", 18, TEXT, Typeface.BOLD);
        addText(card, "Everything stays local unless you copy, share, export, or paste it into Gemini yourself.", 13, MUTED, Typeface.NORMAL);

        LinearLayout row1 = actionRow(card);
        addButton(row1, "Copy Current State", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                copyText("Context Vault Save State", currentPrompt(project));
            }
        });
        addButton(row1, "Share Current State", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                shareText(project.title + " Save State", currentPrompt(project));
            }
        });
        addButton(row1, "Open Gemini Website", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openGemini();
            }
        });

        LinearLayout row2 = actionRow(card);
        addButton(row2, "Export Current TXT", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                exportText(safeFileName(project.title, "txt"), currentPrompt(project));
            }
        });
        addButton(row2, "Export JSON Backup", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                exportJsonBackup();
            }
        });
        addButton(row2, "Export All Versions TXT", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                exportText("context_vault_versions.txt", store.combinedVersionsText());
            }
        });

        LinearLayout row3 = actionRow(card);
        addButton(row3, "Import TXT Save-State", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                importTextSaveState();
            }
        });
        addButton(row3, "Import JSON Backup", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                importJsonBackup();
            }
        });
        addButton(row3, "Paste From Clipboard", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pasteClipboardAsProject();
            }
        });
    }

    private void showQuickCapture() {
        currentProject = null;
        LinearLayout root = screen("Quick Capture", "Grab important context before it slips away.");
        LinearLayout top = actionRow(root);
        addButton(top, "Back", SURFACE_2, TEXT, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveNow();
                showHome();
            }
        });

        LinearLayout compose = card(root);
        addText(compose, "New Quick Capture", 18, TEXT, Typeface.BOLD);
        final EditText input = editText("", "Paste or type a note, decision, quote, or next step", 5);
        compose.addView(input, matchWrap());
        LinearLayout row = actionRow(compose);
        addButton(row, "Save Capture", ACCENT, Color.rgb(7, 28, 30), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String text = input.getText().toString().trim();
                if (text.isEmpty()) {
                    toast("Capture is empty.");
                    return;
                }
                QuickCapture capture = new QuickCapture();
                capture.text = text;
                store.quickCaptures.add(0, capture);
                saveNow();
                showQuickCapture();
            }
        });

        addText(root, "Saved Captures", 18, TEXT, Typeface.BOLD);
        boolean any = false;
        for (final QuickCapture capture : new ArrayList<>(store.quickCaptures)) {
            if ("deleted".equals(capture.status)) {
                continue;
            }
            any = true;
            LinearLayout item = card(root);
            addText(item, preview(capture.text, 260), 14, TEXT, Typeface.NORMAL);
            String status = capture.attachedProjectId == null || capture.attachedProjectId.trim().isEmpty() ? "Open" : "Attached";
            addText(item, status + "   " + formatTime(capture.createdAt), 12, MUTED, Typeface.NORMAL);
            LinearLayout actions = actionRow(item);
            addButton(actions, "Attach", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showAttachCaptureDialog(capture);
                }
            });
            addButton(actions, "Copy", SURFACE_2, TEXT, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    copyText("Context Vault Quick Capture", capture.text);
                }
            });
            addButton(actions, "Delete", DANGER, Color.WHITE, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    capture.status = "deleted";
                    saveNow();
                    showQuickCapture();
                }
            });
        }
        if (!any) {
            LinearLayout empty = card(root);
            addText(empty, "No quick captures yet.", 14, MUTED, Typeface.NORMAL);
        }
    }

    private void showNewProjectDialog() {
        final EditText input = dialogEditText("Project title");
        input.setText("New Conversation Save-State");
        new AlertDialog.Builder(this)
                .setTitle("New Project")
                .setView(input)
                .setPositiveButton("Create", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int which) {
                        VaultProject project = store.createProject(input.getText().toString());
                        saveNow();
                        showProject(project, "Fields");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showTemplateDialog(final VaultProject project) {
        final List<TemplateDef> templates = PromptBuilder.templates();
        String[] names = new String[templates.size()];
        int selected = 0;
        for (int i = 0; i < templates.size(); i++) {
            names[i] = templates.get(i).name;
            if (templates.get(i).name.equals(project.activeTemplate)) {
                selected = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Choose Template")
                .setSingleChoiceItems(names, selected, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        project.activeTemplate = templates.get(which).name;
                        PromptBuilder.ensureFields(project);
                        project.manualPromptEdited = false;
                        project.currentStatePrompt = PromptBuilder.generate(project);
                        markProjectChanged(project, false);
                        dialog.dismiss();
                        showProject(project, "Fields");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showCreateVersionDialog(final VaultProject project) {
        final EditText input = dialogEditText("Version note");
        input.setText("Checkpoint " + project.nextVersionNumber());
        new AlertDialog.Builder(this)
                .setTitle("Save Version")
                .setView(input)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int which) {
                        createVersion(project, input.getText().toString());
                        showProject(project, "Versions");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAttachCaptureDialog(final QuickCapture capture) {
        if (store.projects.isEmpty()) {
            toast("Create a project first.");
            return;
        }
        final List<VaultProject> candidates = new ArrayList<>();
        for (VaultProject project : store.projects) {
            if (!project.isArchived) {
                candidates.add(project);
            }
        }
        if (candidates.isEmpty()) {
            toast("No active projects to attach to.");
            return;
        }
        String[] names = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            names[i] = candidates.get(i).title;
        }
        new AlertDialog.Builder(this)
                .setTitle("Attach Capture")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int which) {
                        attachCapture(capture, candidates.get(which));
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createVersion(VaultProject project, String title) {
        VaultVersion version = new VaultVersion();
        version.projectId = project.id;
        version.versionNumber = project.nextVersionNumber();
        version.title = title == null ? "" : title.trim();
        version.createdAt = System.currentTimeMillis();
        version.statePrompt = currentPrompt(project);
        version.rawNotesSnapshot = project.rawNotes;
        version.structuredFieldsSnapshot = new LinkedHashMap<>(project.fields);
        project.versions.add(version);
        project.updatedAt = System.currentTimeMillis();
        saveNow();
        toast("Version saved.");
    }

    private void duplicateVersion(VaultProject project, VaultVersion source) {
        VaultVersion copy = new VaultVersion();
        copy.projectId = project.id;
        copy.versionNumber = project.nextVersionNumber();
        copy.title = blank(source.title, "Untitled") + " Copy";
        copy.createdAt = System.currentTimeMillis();
        copy.statePrompt = source.statePrompt;
        copy.rawNotesSnapshot = source.rawNotesSnapshot;
        copy.structuredFieldsSnapshot = new LinkedHashMap<>(source.structuredFieldsSnapshot);
        project.versions.add(copy);
        markProjectChanged(project, false);
        showProject(project, "Versions");
    }

    private void confirmRestore(final VaultProject project, final VaultVersion version) {
        new AlertDialog.Builder(this)
                .setTitle("Restore Version " + version.versionNumber + "?")
                .setMessage("This will replace the current fields, raw notes, and prompt with that saved checkpoint.")
                .setPositiveButton("Restore", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int which) {
                        project.fields = new LinkedHashMap<>(version.structuredFieldsSnapshot);
                        PromptBuilder.ensureFields(project);
                        project.rawNotes = version.rawNotesSnapshot == null ? "" : version.rawNotesSnapshot;
                        project.currentStatePrompt = version.statePrompt == null ? "" : version.statePrompt;
                        project.manualPromptEdited = true;
                        project.updatedAt = System.currentTimeMillis();
                        saveNow();
                        showProject(project, "Generated Prompt");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void attachCapture(QuickCapture capture, VaultProject project) {
        StringBuilder builder = new StringBuilder(project.rawNotes == null ? "" : project.rawNotes.trim());
        if (builder.length() > 0) {
            builder.append("\n\n");
        }
        builder.append("QUICK CAPTURE - ").append(formatTime(capture.createdAt)).append("\n");
        builder.append(capture.text.trim());
        project.rawNotes = builder.toString();
        capture.attachedProjectId = project.id;
        capture.status = "attached";
        markProjectChanged(project, true);
        saveNow();
        toast("Capture attached to " + project.title + ".");
        showQuickCapture();
    }

    private void appendOpenCaptures(VaultProject project) {
        int count = 0;
        StringBuilder builder = new StringBuilder(project.rawNotes == null ? "" : project.rawNotes.trim());
        for (QuickCapture capture : store.quickCaptures) {
            boolean open = !"deleted".equals(capture.status) && (capture.attachedProjectId == null || capture.attachedProjectId.trim().isEmpty());
            if (!open) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append("\n\n");
            }
            builder.append("QUICK CAPTURE - ").append(formatTime(capture.createdAt)).append("\n");
            builder.append(capture.text.trim());
            capture.attachedProjectId = project.id;
            capture.status = "attached";
            count++;
        }
        if (count == 0) {
            toast("No open captures to append.");
            return;
        }
        project.rawNotes = builder.toString();
        markProjectChanged(project, true);
        saveNow();
        showProject(project, "Raw Notes");
    }

    private void pasteClipboardAsProject() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip() || clipboard.getPrimaryClip() == null || clipboard.getPrimaryClip().getItemCount() == 0) {
            toast("Clipboard is empty.");
            return;
        }
        CharSequence clipText = clipboard.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (clipText == null || clipText.toString().trim().isEmpty()) {
            toast("Clipboard has no text.");
            return;
        }
        VaultProject project = store.createProjectFromText("Imported Clipboard Save-State", clipText.toString());
        saveNow();
        showProject(project, "Generated Prompt");
    }

    private void exportText(String fileName, String text) {
        pendingExportText = text == null ? "" : text;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, fileName);
        try {
            startActivityForResult(intent, REQ_EXPORT_TEXT);
        } catch (ActivityNotFoundException error) {
            shareText(fileName, pendingExportText);
        }
    }

    private void exportJsonBackup() {
        try {
            pendingExportText = store.toJson().toString(2);
        } catch (JSONException error) {
            toast("Could not create backup: " + error.getMessage());
            return;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "context_vault_backup.json");
        try {
            startActivityForResult(intent, REQ_EXPORT_JSON);
        } catch (ActivityNotFoundException error) {
            shareText("context_vault_backup.json", pendingExportText);
        }
    }

    private void importTextSaveState() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/*");
        try {
            startActivityForResult(intent, REQ_IMPORT_TEXT);
        } catch (ActivityNotFoundException error) {
            toast("No file picker available.");
        }
    }

    private void importJsonBackup() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQ_IMPORT_JSON);
        } catch (ActivityNotFoundException error) {
            toast("No file picker available.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        try {
            if (requestCode == REQ_EXPORT_TEXT || requestCode == REQ_EXPORT_JSON) {
                writeUri(uri, pendingExportText);
                toast("Export saved.");
            } else if (requestCode == REQ_IMPORT_TEXT) {
                String text = readUri(uri);
                VaultProject project = store.createProjectFromText("Imported Save-State", text);
                saveNow();
                showProject(project, "Generated Prompt");
            } else if (requestCode == REQ_IMPORT_JSON) {
                int count = store.mergeBackup(readUri(uri));
                saveNow();
                toast("Imported " + count + " project(s).");
                showHome();
            }
        } catch (Exception error) {
            toast("File action failed: " + error.getMessage());
        }
    }

    private void copyText(String label, String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            toast("Clipboard unavailable.");
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text == null ? "" : text));
        toast("Copied.");
    }

    private void shareText(String title, String text) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, title);
        intent.putExtra(Intent.EXTRA_TEXT, text == null ? "" : text);
        try {
            startActivity(Intent.createChooser(intent, title));
        } catch (ActivityNotFoundException error) {
            toast("No app available to share text.");
        }
    }

    private void openGemini() {
        Intent appIntent = getPackageManager().getLaunchIntentForPackage("com.google.android.apps.bard");
        if (appIntent != null) {
            try {
                startActivity(appIntent);
                return;
            } catch (ActivityNotFoundException ignored) {
                // Fall through to the browser link.
            }
        }
        openUrl("https://gemini.google.com/app");
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException error) {
            toast("No browser available.");
        }
    }

    private String currentPrompt(VaultProject project) {
        if (project == null) {
            return "";
        }
        if (!project.manualPromptEdited || project.currentStatePrompt.trim().isEmpty()) {
            project.currentStatePrompt = PromptBuilder.generate(project);
        }
        return project.currentStatePrompt;
    }

    private void markProjectChanged(VaultProject project, boolean regeneratePrompt) {
        if (project != null) {
            project.updatedAt = System.currentTimeMillis();
            if (regeneratePrompt && !project.manualPromptEdited) {
                project.currentStatePrompt = PromptBuilder.generate(project);
            }
        }
        scheduleSave();
    }

    private void scheduleSave() {
        if (autosaveStatus != null) {
            autosaveStatus.setText("Saving...");
            autosaveStatus.setTextColor(WARN);
        }
        autosaveHandler.removeCallbacksAndMessages(null);
        autosaveHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                saveNow();
            }
        }, 700);
    }

    private void saveNow() {
        try {
            store.save();
            if (autosaveStatus != null) {
                autosaveStatus.setText("Saved locally at " + timeOnly(System.currentTimeMillis()));
                autosaveStatus.setTextColor(MUTED);
            }
        } catch (IOException | JSONException error) {
            if (autosaveStatus != null) {
                autosaveStatus.setText("Save failed: " + error.getMessage());
                autosaveStatus.setTextColor(DANGER);
            }
        }
    }

    private LinearLayout screen(String title, String subtitle) {
        autosaveStatus = null;
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, dp(32));
        scroll.addView(root, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addText(root, title, 28, TEXT, Typeface.BOLD);
        addText(root, subtitle, 14, MUTED, Typeface.NORMAL);
        setContentView(scroll);
        return root;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(rounded(SURFACE, BORDER, 8));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(10), 0, dp(10));
        parent.addView(card, params);
        return card;
    }

    private TextView addText(LinearLayout parent, String text, int sp, int color, int style) {
        TextView view = new TextView(this);
        view.setText(text == null ? "" : text);
        view.setTextColor(color);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, scaledSp(sp));
        view.setTypeface(Typeface.DEFAULT, style);
        view.setLineSpacing(0, 1.12f);
        view.setPadding(0, dp(3), 0, dp(3));
        parent.addView(view, matchWrap());
        return view;
    }

    private EditText editText(String value, String hint, int minLines) {
        EditText edit = new EditText(this);
        edit.setText(value == null ? "" : value);
        edit.setHint(hint == null ? "" : hint);
        edit.setTextColor(TEXT);
        edit.setHintTextColor(MUTED);
        edit.setTextSize(TypedValue.COMPLEX_UNIT_SP, scaledSp(15));
        edit.setGravity(Gravity.TOP | Gravity.START);
        edit.setMinLines(minLines);
        edit.setSingleLine(minLines <= 1);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        edit.setPadding(dp(10), dp(8), dp(10), dp(8));
        edit.setBackground(rounded(SURFACE_2, BORDER, 8));
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(6), 0, dp(12));
        edit.setLayoutParams(params);
        return edit;
    }

    private EditText dialogEditText(String hint) {
        EditText edit = editText("", hint, 1);
        int pad = dp(18);
        edit.setPadding(pad, dp(10), pad, dp(10));
        return edit;
    }

    private LinearLayout actionRow(LinearLayout parent) {
        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        scroller.addView(row, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(6), 0, dp(6));
        parent.addView(scroller, params);
        return row;
    }

    private void addButton(LinearLayout row, String label, int background, int textColor, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(textColor);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, scaledSp(13));
        button.setMinHeight(dp(44));
        button.setMinWidth(0);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setBackground(rounded(background, transparentStroke(background), 8));
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        params.setMargins(0, 0, dp(8), 0);
        row.addView(button, params);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private GradientDrawable rounded(int color, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int transparentStroke(int color) {
        return color == ACCENT || color == WARN ? color : BORDER;
    }

    private void watch(EditText edit, final ValueSetter setter) {
        edit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                setter.set(editable.toString());
            }
        });
    }

    private boolean matches(VaultProject project, String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        StringBuilder haystack = new StringBuilder();
        haystack.append(project.title).append(' ');
        haystack.append(project.description).append(' ');
        haystack.append(project.platformTarget).append(' ');
        haystack.append(join(project.tags, " ")).append(' ');
        haystack.append(project.rawNotes).append(' ');
        for (String value : project.fields.values()) {
            haystack.append(value).append(' ');
        }
        return haystack.toString().toLowerCase(Locale.US).contains(query);
    }

    private int scoreColor(VaultProject project) {
        String label = PromptBuilder.memoryLabel(project);
        if ("Weak".equals(label)) {
            return DANGER;
        }
        if ("Good".equals(label)) {
            return WARN;
        }
        if ("Strong".equals(label)) {
            return ACCENT;
        }
        return ACCENT_2;
    }

    private void writeUri(Uri uri, String text) throws IOException {
        OutputStream stream = getContentResolver().openOutputStream(uri);
        if (stream == null) {
            throw new IOException("Could not open destination.");
        }
        try {
            stream.write((text == null ? "" : text).getBytes(StandardCharsets.UTF_8));
        } finally {
            stream.close();
        }
    }

    private String readUri(Uri uri) throws IOException {
        InputStream stream = getContentResolver().openInputStream(uri);
        if (stream == null) {
            throw new IOException("Could not open source.");
        }
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            stream.close();
        }
    }

    private String safeFileName(String base, String extension) {
        String clean = base == null ? "context_vault" : base.trim();
        if (clean.isEmpty()) {
            clean = "context_vault";
        }
        clean = clean.replaceAll("[^A-Za-z0-9._-]+", "_");
        if (clean.length() > 60) {
            clean = clean.substring(0, 60);
        }
        return clean + "." + extension;
    }

    private ArrayList<String> parseTags(String value) {
        ArrayList<String> tags = new ArrayList<>();
        if (value == null) {
            return tags;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            String tag = part.trim();
            if (!tag.isEmpty()) {
                tags.add(tag);
            }
        }
        return tags;
    }

    private String preview(String value, int limit) {
        if (value == null) {
            return "";
        }
        String clean = value.trim().replace('\n', ' ');
        if (clean.length() <= limit) {
            return clean;
        }
        return clean.substring(0, limit) + "...";
    }

    private String join(List<String> values, String separator) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (builder.length() > 0) {
                builder.append(separator);
            }
            builder.append(value);
        }
        return builder.toString();
    }

    private String blank(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private String formatTime(long time) {
        return new SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(new Date(time));
    }

    private String timeOnly(long time) {
        return new SimpleDateFormat("h:mm a", Locale.US).format(new Date(time));
    }

    private int scaledSp(int sp) {
        return bigText ? sp + 3 : sp;
    }

    private int dp(float value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void showTextDialog(String title, String body) {
        ScrollView scroll = new ScrollView(this);
        TextView text = new TextView(this);
        text.setText(body == null ? "" : body);
        text.setTextColor(TEXT);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, scaledSp(14));
        text.setPadding(dp(18), dp(18), dp(18), dp(18));
        text.setBackgroundColor(SURFACE);
        scroll.addView(text);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton("Close", null)
                .show();
    }
}
