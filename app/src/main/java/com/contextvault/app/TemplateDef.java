package com.contextvault.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class TemplateDef {
    public final String name;
    public final String description;
    public final List<FieldDef> fields;

    public TemplateDef(String name, String description, FieldDef... fields) {
        this.name = name;
        this.description = description;
        this.fields = new ArrayList<>(Arrays.asList(fields));
    }
}
