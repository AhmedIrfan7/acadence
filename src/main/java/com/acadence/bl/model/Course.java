package com.acadence.bl.model;

import java.util.ArrayList;
import java.util.List;

public class Course {
    private String code;
    private String name;
    private String targetTest;
    private List<Subject> subjects = new ArrayList<>();

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTargetTest() {
        return targetTest;
    }

    public void setTargetTest(String targetTest) {
        this.targetTest = targetTest;
    }

    public List<Subject> getSubjects() {
        return subjects;
    }

    public void setSubjects(List<Subject> subjects) {
        this.subjects = subjects;
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
