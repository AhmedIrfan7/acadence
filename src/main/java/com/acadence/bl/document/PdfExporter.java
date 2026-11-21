package com.acadence.bl.document;

import com.acadence.bl.exception.BusinessRuleException;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

public class PdfExporter implements DocumentExporter {

    @Override
    public void export(List<Printable> documents, File file) {
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        Document pdf = new Document(PageSize.A4, 36, 36, 36, 36);
        try (FileOutputStream out = new FileOutputStream(file)) {
            PdfWriter.getInstance(pdf, out);
            pdf.open();
            Font titleFont = new Font(Font.HELVETICA, 14, Font.BOLD);
            Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD);
            Font cellFont = new Font(Font.HELVETICA, 9, Font.NORMAL);
            boolean first = true;
            for (Printable document : documents) {
                if (!first) {
                    pdf.newPage();
                }
                first = false;
                Paragraph title = new Paragraph(document.getTitle(), titleFont);
                title.setAlignment(Element.ALIGN_CENTER);
                title.setSpacingAfter(12);
                pdf.add(title);
                String[] headers = document.getHeaders();
                PdfPTable table = new PdfPTable(headers.length);
                table.setWidthPercentage(100);
                for (String header : headers) {
                    PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                    cell.setPadding(4);
                    table.addCell(cell);
                }
                for (String[] row : document.getRows()) {
                    for (int i = 0; i < headers.length; i++) {
                        String value = "";
                        if (i < row.length && row[i] != null) {
                            value = row[i];
                        }
                        PdfPCell cell = new PdfPCell(new Phrase(value, cellFont));
                        cell.setPadding(4);
                        table.addCell(cell);
                    }
                }
                pdf.add(table);
            }
            pdf.close();
        } catch (Exception e) {
            throw new BusinessRuleException("The PDF file could not be saved: " + e.getMessage());
        }
    }
}
