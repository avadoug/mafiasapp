package com.contextvault.app;

public final class FieldDef {
    public final String key;
    public final String label;
    public final String hint;
    public final int minLines;

    public FieldDef(String key, String label, String hint, int minLines) {
        this.key = key;
        this.label = label;
        this.hint = hint;
        this.minLines = minLines;
    }
}
