package com.contextvault.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PromptBuilder {
    public static final String TEMPLATE_GENERAL = "General AI Conversation";
    public static final String TEMPLATE_CODING = "Coding Project";
    public static final String TEMPLATE_WEBSITE = "Website Update";
    public static final String TEMPLATE_BUSINESS = "Business Planning";
    public static final String TEMPLATE_CANNABIS = "Cannabis Breeding";
    public static final String TEMPLATE_CREATIVE = "Creative Writing";

    public static final List<FieldDef> CORE_FIELDS = Arrays.asList(
            new FieldDef("goal", "Conversation Goal", "What are we trying to accomplish?", 3),
            new FieldDef("currentState", "Current State", "What has already happened?", 4),
            new FieldDef("decisions", "Important Decisions", "What decisions have already been made?", 3),
            new FieldDef("preferences", "User Preferences", "How should the AI respond?", 3),
            new FieldDef("tone", "Tone / Style", "What tone should the AI use?", 2),
            new FieldDef("facts", "Important Facts", "What facts must not be forgotten?", 4),
            new FieldDef("tasks", "Ongoing Tasks", "What still needs to be done?", 3),
            new FieldDef("constraints", "Constraints", "What must the AI avoid or obey?", 3),
            new FieldDef("nuances", "Nuances", "What subtle logic, intent, preferences, or context matter?", 3),
            new FieldDef("mistakes", "Known Mistakes to Avoid", "What has gone wrong before?", 3),
            new FieldDef("nextAction", "Next Best Action", "What should the AI do next?", 2)
    );

    private PromptBuilder() {
    }

    public static List<TemplateDef> templates() {
        ArrayList<TemplateDef> list = new ArrayList<>();
        list.add(new TemplateDef(
                TEMPLATE_GENERAL,
                "Reusable save-state for any AI conversation."
        ));
        list.add(new TemplateDef(
                TEMPLATE_CODING,
                "Tracks stack, files, bugs, errors, and next coding work.",
                new FieldDef("projectStack", "Project Stack", "Language, framework, tools, platform, database.", 2),
                new FieldDef("filesChanged", "Files Changed", "Important files touched or likely to touch next.", 3),
                new FieldDef("bugs", "Bugs / Risks", "Known bugs, weird behavior, regressions, or risky areas.", 3),
                new FieldDef("currentError", "Current Error", "Exact error text or failing behavior.", 3),
                new FieldDef("nextCodingTask", "Next Coding Task", "The next implementation or debugging step.", 2),
                new FieldDef("codingConstraints", "Coding Constraints", "Style, architecture, testing, API, or repo rules.", 3)
        ));
        list.add(new TemplateDef(
                TEMPLATE_WEBSITE,
                "Keeps website requests, assets, pages, and visual direction together.",
                new FieldDef("siteName", "Site Name", "Name or URL of the site.", 1),
                new FieldDef("requestedChanges", "Requested Changes", "Exact updates or fixes requested.", 4),
                new FieldDef("assetsNeeded", "Assets Needed", "Images, logos, copy, colors, files, or links needed.", 3),
                new FieldDef("pagesAffected", "Pages Affected", "Home, product, contact, dashboard, etc.", 2),
                new FieldDef("visualRequirements", "Visual Requirements", "Layout, style, mobile behavior, tone, accessibility.", 3)
        ));
        list.add(new TemplateDef(
                TEMPLATE_BUSINESS,
                "Preserves planning context for offers, customers, pricing, and next moves.",
                new FieldDef("businessGoal", "Business Goal", "What the business is trying to achieve.", 3),
                new FieldDef("customer", "Customer", "Who this is for and what they care about.", 3),
                new FieldDef("offer", "Offer", "Product, service, promise, positioning, or package.", 3),
                new FieldDef("pricing", "Pricing", "Prices, options, assumptions, and open questions.", 2),
                new FieldDef("nextMove", "Next Move", "The most useful business action to take next.", 2)
        ));
        list.add(new TemplateDef(
                TEMPLATE_CANNABIS,
                "Tracks strains, lineage, keeper traits, phenos, and breeding steps.",
                new FieldDef("strains", "Strains", "Names, roles, source, and status.", 3),
                new FieldDef("lineage", "Lineage", "Parents, crosses, filial generation, and known background.", 3),
                new FieldDef("selectionGoals", "Selection Goals", "Traits being selected for.", 3),
                new FieldDef("keeperTraits", "Keeper Traits", "Must-have keeper traits and thresholds.", 3),
                new FieldDef("phenosObserved", "Phenos Observed", "Observed expressions, notes, issues, and standouts.", 4),
                new FieldDef("nextBreedingStep", "Next Breeding Step", "Next cross, selection, testing, or documentation task.", 2)
        ));
        list.add(new TemplateDef(
                TEMPLATE_CREATIVE,
                "Protects story premise, characters, tone, threads, themes, and world rules.",
                new FieldDef("premise", "Premise", "What the story or project is about.", 3),
                new FieldDef("characters", "Characters", "Important characters, motives, voices, relationships.", 4),
                new FieldDef("plotThreads", "Plot Threads", "Active unresolved threads, reveals, arcs, and turns.", 4),
                new FieldDef("themes", "Themes", "Ideas, emotional spine, symbols, or questions.", 3),
                new FieldDef("worldRules", "Rules of the World", "Setting rules, magic/tech limits, continuity facts.", 3)
        ));
        return list;
    }

    public static TemplateDef getTemplate(String name) {
        for (TemplateDef template : templates()) {
            if (template.name.equals(name)) {
                return template;
            }
        }
        return templates().get(0);
    }

    public static List<FieldDef> fieldsForTemplate(String name) {
        ArrayList<FieldDef> fields = new ArrayList<>(CORE_FIELDS);
        fields.addAll(getTemplate(name).fields);
        return fields;
    }

    public static void ensureFields(VaultProject project) {
        for (FieldDef field : fieldsForTemplate(project.activeTemplate)) {
            if (!project.fields.containsKey(field.key)) {
                project.fields.put(field.key, "");
            }
        }
    }

    public static String generate(VaultProject project) {
        ensureFields(project);
        StringBuilder builder = new StringBuilder();
        builder.append("CONVERSATION SAVE STATE\n\n");
        builder.append("You are continuing an ongoing conversation. Use the following save-state as the current memory and working context.\n\n");
        builder.append("Do not treat this as a new unrelated chat. Preserve the logic, preferences, decisions, assumptions, and unfinished threads below.\n\n");
        section(builder, "PROJECT", clean(project.title));
        section(builder, "PLATFORM TARGET", clean(project.platformTarget));
        section(builder, "PRIMARY GOAL", value(project, "goal"));
        section(builder, "CURRENT STATE", value(project, "currentState"));
        section(builder, "IMPORTANT DECISIONS ALREADY MADE", value(project, "decisions"));
        section(builder, "USER PREFERENCES", value(project, "preferences"));
        section(builder, "STYLE AND TONE", value(project, "tone"));
        section(builder, "IMPORTANT FACTS", value(project, "facts"));
        section(builder, "ONGOING TASKS", value(project, "tasks"));
        section(builder, "CONSTRAINTS", value(project, "constraints"));
        section(builder, "NUANCES TO PRESERVE", value(project, "nuances"));
        section(builder, "KNOWN MISTAKES TO AVOID", value(project, "mistakes"));
        section(builder, "NEXT BEST ACTION", value(project, "nextAction"));

        LinkedHashMap<String, String> extra = extraValues(project);
        if (!extra.isEmpty()) {
            builder.append("TEMPLATE DETAILS:\n");
            for (Map.Entry<String, String> entry : extra.entrySet()) {
                if (!entry.getValue().trim().isEmpty()) {
                    builder.append(entry.getKey()).append(":\n");
                    builder.append(entry.getValue().trim()).append("\n\n");
                }
            }
        }

        if (!project.rawNotes.trim().isEmpty()) {
            section(builder, "RAW NOTES SNAPSHOT", project.rawNotes.trim());
        }

        section(builder, "INSTRUCTIONS FOR THE AI",
                "Continue from this state. Before answering, silently reconstruct the working context. Preserve the user's intent and do not restart from generic assumptions. If anything is missing, make the most reasonable assumption and continue rather than asking unnecessary questions. Keep the response aligned with the saved state.");
        return builder.toString().trim() + "\n";
    }

    public static String summarizerPrompt(VaultProject project) {
        StringBuilder builder = new StringBuilder();
        builder.append("Please summarize the following conversation into a reusable conversation save-state. ");
        builder.append("Preserve the context, decisions, logic, tone, user preferences, nuances, unresolved tasks, and next best action. ");
        builder.append("Output it in the exact save-state format below.\n\n");
        builder.append(saveStateFormatSkeleton(project)).append("\n\n");
        builder.append("Conversation:\n");
        builder.append(project.rawNotes.trim().isEmpty() ? "[Paste the conversation transcript here]" : project.rawNotes.trim());
        builder.append("\n");
        return builder.toString();
    }

    public static String saveStateFormatSkeleton(VaultProject project) {
        StringBuilder builder = new StringBuilder();
        builder.append("CONVERSATION SAVE STATE\n\n");
        builder.append("PROJECT:\n").append(blank(project.title, "[Project name]")).append("\n\n");
        builder.append("PRIMARY GOAL:\n[Goal]\n\n");
        builder.append("CURRENT STATE:\n[Current state]\n\n");
        builder.append("IMPORTANT DECISIONS ALREADY MADE:\n[Decisions]\n\n");
        builder.append("USER PREFERENCES:\n[Preferences]\n\n");
        builder.append("STYLE AND TONE:\n[Tone]\n\n");
        builder.append("IMPORTANT FACTS:\n[Facts]\n\n");
        builder.append("ONGOING TASKS:\n[Tasks]\n\n");
        builder.append("CONSTRAINTS:\n[Constraints]\n\n");
        builder.append("NUANCES TO PRESERVE:\n[Nuances]\n\n");
        builder.append("KNOWN MISTAKES TO AVOID:\n[Mistakes]\n\n");
        builder.append("NEXT BEST ACTION:\n[Next action]\n\n");
        builder.append("INSTRUCTIONS FOR THE AI:\nContinue from this state. Before answering, silently reconstruct the working context. Preserve the user's intent and do not restart from generic assumptions.\n");
        return builder.toString();
    }

    public static int memoryScore(VaultProject project) {
        int score = 0;
        for (FieldDef field : CORE_FIELDS) {
            if (value(project, field.key).trim().length() >= 8) {
                score++;
            }
        }
        return score;
    }

    public static String memoryLabel(VaultProject project) {
        int score = memoryScore(project);
        if (score <= 3) {
            return "Weak";
        }
        if (score <= 6) {
            return "Good";
        }
        if (score <= 9) {
            return "Strong";
        }
        return "Beast Mode";
    }

    public static String checklistText(VaultProject project) {
        StringBuilder builder = new StringBuilder();
        addCheck(builder, "Clear goal", filled(project, "goal"));
        addCheck(builder, "Current state explained", filled(project, "currentState"));
        addCheck(builder, "Key decisions preserved", filled(project, "decisions"));
        addCheck(builder, "User preferences included", filled(project, "preferences"));
        addCheck(builder, "Next action included", filled(project, "nextAction"));
        addCheck(builder, "Mistakes to avoid included", filled(project, "mistakes"));
        addCheck(builder, "Important nuance included", filled(project, "nuances"));
        addCheck(builder, "Enough detail for a new AI chat to continue", memoryScore(project) >= 8);
        return builder.toString().trim();
    }

    private static void section(StringBuilder builder, String title, String body) {
        builder.append(title).append(":\n");
        builder.append(blank(body, "[Not captured yet]")).append("\n\n");
    }

    private static String value(VaultProject project, String key) {
        String value = project.fields.get(key);
        return value == null ? "" : value;
    }

    private static boolean filled(VaultProject project, String key) {
        return value(project, key).trim().length() >= 8;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static String blank(String value, String fallback) {
        String clean = clean(value);
        return clean.isEmpty() ? fallback : clean;
    }

    private static void addCheck(StringBuilder builder, String label, boolean complete) {
        builder.append(complete ? "[x] " : "[ ] ");
        builder.append(label).append("\n");
    }

    private static LinkedHashMap<String, String> extraValues(VaultProject project) {
        LinkedHashMap<String, String> values = new LinkedHashMap<>();
        TemplateDef template = getTemplate(project.activeTemplate);
        for (FieldDef field : template.fields) {
            String value = project.fields.get(field.key);
            if (value != null && !value.trim().isEmpty()) {
                values.put(field.label, value.trim());
            }
        }
        return values;
    }
}
