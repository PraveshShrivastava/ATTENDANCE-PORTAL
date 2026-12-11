package com.attendance.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class Subject {
    private final String code;
    private final String name;
    private final int iaMax;

    public Subject(String code, String name, int iaMax) {
        this.code = code;
        this.name = name;
        this.iaMax = iaMax;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public int getIaMax() { return iaMax; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("name", name);
        m.put("iaMax", iaMax);
        return m;
    }
}
