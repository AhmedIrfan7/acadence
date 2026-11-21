package com.acadence.bl.document;

import java.io.File;
import java.util.List;

public interface DocumentExporter {

    void export(List<Printable> documents, File file);
}
