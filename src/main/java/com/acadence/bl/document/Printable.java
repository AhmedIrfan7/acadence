package com.acadence.bl.document;

import java.util.List;

public interface Printable {

    String getTitle();

    String[] getHeaders();

    List<String[]> getRows();
}
