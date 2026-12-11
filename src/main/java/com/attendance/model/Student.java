package com.attendance.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class Student {
    private String rollNo;
    private String name;
    private String phone;
    private String parentPhone;
    private String email;
    private int semester;
    private String section;

    public Student() { }

    public Student(String rollNo, String name, String phone, String parentPhone, String email, int semester, String section) {
        this.rollNo = rollNo;
        this.name = name;
        this.phone = phone;
        this.parentPhone = parentPhone;
        this.email = email;
        this.semester = semester;
        this.section = section;
    }

    public String getRollNo() { return rollNo; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getParentPhone() { return parentPhone; }
    public String getEmail() { return email; }
    public int getSemester() { return semester; }
    public String getSection() { return section; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rollNo", rollNo);
        m.put("name", name);
        m.put("phone", phone);
        m.put("parentPhone", parentPhone);
        m.put("email", email);
        m.put("semester", semester);
        m.put("section", section);
        return m;
    }

    @Override
    public String toString() {
        return rollNo + " - " + name;
    }
}
