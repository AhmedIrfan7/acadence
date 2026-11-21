package com.acadence.bl.document;

import com.acadence.bl.exception.BusinessRuleException;
import java.io.File;
import java.io.PrintWriter;
import java.util.List;

public class CsvExporter implements DocumentExporter {

    @Override
    public void export(List<Printable> documents, File file) {
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
            for (Printable document : documents) {
                out.println(quote(document.getTitle()));
                out.println(line(document.getHeaders()));
                for (String[] row : document.getRows()) {
                    out.println(line(row));
                }
                out.println();
            }
        } catch (Exception e) {
            throw new BusinessRuleException("The CSV file could not be saved: " + e.getMessage());
        }
    }

    private String line(String[] values) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                text.append(",");
            }
            text.append(quote(values[i]));
        }
        return text.toString();
    }

    private String quote(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
