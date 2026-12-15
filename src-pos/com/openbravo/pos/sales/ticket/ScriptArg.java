package com.openbravo.pos.sales.ticket;

public class ScriptArg {
    private final String key;
    private final Object value;

    public ScriptArg(String key, Object value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public Object getValue() {
        return value;
    }
}
