package com.acadence.db.dao;

import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import java.time.LocalDate;
import java.util.List;

public interface TestDAO {

    Test find(int testId);

    List<Test> findReadyForMarks(String username, LocalDate date);

    List<Test> findTestsOfBranch(String branchCode);

    boolean hasClash(List<String> batchCodes, LocalDate date);

    void save(Test test);

    void update(Test test);

    void finalizeTest(int testId);

    List<TestResult> getMeritList(int testId);
}
