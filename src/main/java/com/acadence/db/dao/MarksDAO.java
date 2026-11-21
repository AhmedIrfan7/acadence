package com.acadence.db.dao;

import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.TestResult;
import java.util.List;

public interface MarksDAO {

    MarksSheet findSheet(int testId, String batchCode);

    List<MarksSheet> findSheets(int testId);

    void saveSheet(MarksSheet sheet);

    List<TestResult> findResultsOfStudent(String rollNo);

    TestResult findResult(int testId, String rollNo);
}
