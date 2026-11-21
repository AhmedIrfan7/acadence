package com.acadence.bl.document;

public enum ExportFormat {
    PDF {
        @Override
        public DocumentExporter createExporter() {
            return new PdfExporter();
        }
    },
    CSV {
        @Override
        public DocumentExporter createExporter() {
            return new CsvExporter();
        }
    };

    public abstract DocumentExporter createExporter();
}
