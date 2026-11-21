package com.acadence.bl.util;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestSubject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MarksFileImporter {
    private List<String[]> validRows = new ArrayList<>();

    public List<String> importRows(File file, MarksSheet sheet) {
        validRows = new ArrayList<>();
        List<String> messages = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        List<TestSubject> subjects = sheet.getTest().getSubjects();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int number = 0;
            while ((line = reader.readLine()) != null) {
                number++;
                if (line.isBlank() || line.toLowerCase().startsWith("roll")) {
                    continue;
                }
                String[] cells = line.split(",");
                String rollNo = cells[0].trim().toUpperCase();
                String problem = checkRow(cells, rollNo, seen, sheet, subjects);
                if (problem == null) {
                    validRows.add(cells);
                    seen.add(rollNo);
                    messages.add("Row " + number + " " + rollNo + ": accepted");
                } else {
                    messages.add("Row " + number + " " + rollNo + ": rejected - " + problem);
                }
            }
        } catch (IOException e) {
            throw new BusinessRuleException("The file could not be read: " + e.getMessage());
        }
        messages.add(0, validRows.size() + " valid row(s), " + (messages.size() - validRows.size()) + " rejected.");
        return messages;
    }

    public void applyValidRows(MarksSheet sheet) {
        if (validRows.isEmpty()) {
            throw new BusinessRuleException("There are no valid imported rows to accept.");
        }
        int count = sheet.getTest().getSubjects().size();
        for (String[] cells : validRows) {
            String rollNo = cells[0].trim().toUpperCase();
            if (cells[1].trim().equalsIgnoreCase("ABSENT")) {
                sheet.markAbsent(rollNo);
            } else {
                int[] correct = new int[count];
                int[] wrong = new int[count];
                for (int i = 0; i < count; i++) {
                    correct[i] = Integer.parseInt(cells[1 + i * 2].trim());
                    wrong[i] = Integer.parseInt(cells[2 + i * 2].trim());
                }
                sheet.enterCounts(rollNo, correct, wrong);
            }
        }
        validRows = new ArrayList<>();
    }

    private String checkRow(String[] cells, String rollNo, List<String> seen, MarksSheet sheet, List<TestSubject> subjects) {
        if (!rollNo.matches("[A-Z0-9]{2,5}-[0-9]{2}-[0-9]{5}")) {
            return "unknown roll number";
        }
        if (seen.contains(rollNo)) {
            return "duplicate roll number";
        }
        boolean inSheet = false;
        for (TestResult result : sheet.getResults()) {
            if (result.getStudent().getRollNo().equals(rollNo)) {
                inSheet = true;
            }
        }
        if (!inSheet) {
            return "student not in this batch";
        }
        if (cells.length >= 2 && cells[1].trim().equalsIgnoreCase("ABSENT")) {
            return null;
        }
        if (cells.length != 1 + subjects.size() * 2) {
            return "expected " + subjects.size() * 2 + " counts (correct and wrong for each subject)";
        }
        for (int i = 0; i < subjects.size(); i++) {
            try {
                int correct = Integer.parseInt(cells[1 + i * 2].trim());
                int wrong = Integer.parseInt(cells[2 + i * 2].trim());
                if (!subjects.get(i).isValidCounts(correct, wrong)) {
                    return subjects.get(i).getSubject().getName() + " count too high (" + correct + " + " + wrong
                            + " is more than " + subjects.get(i).getMcqCount() + " MCQs)";
                }
            } catch (NumberFormatException e) {
                return "counts must be whole numbers";
            }
        }
        return null;
    }
}
