package com.acadence.db.dao;

import com.acadence.bl.model.Branch;
import java.util.List;

public interface BranchDAO {

    List<Branch> findAll();

    List<Branch> findActive();

    Branch find(String branchCode);

    boolean existsCode(String branchCode);

    int[] countOpenItems(String branchCode);

    void save(Branch branch);

    void update(Branch branch);
}
