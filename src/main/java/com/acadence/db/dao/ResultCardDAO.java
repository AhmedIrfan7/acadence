package com.acadence.db.dao;

import com.acadence.bl.model.ResultCardIssue;

public interface ResultCardDAO {

    void save(ResultCardIssue issue);

    void markSuperseded(int testId);
}
