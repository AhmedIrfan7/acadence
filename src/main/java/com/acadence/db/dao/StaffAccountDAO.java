package com.acadence.db.dao;

import com.acadence.bl.model.Role;
import com.acadence.bl.model.StaffAccount;
import java.util.List;

public interface StaffAccountDAO {

    List<StaffAccount> findAll();

    StaffAccount find(String username);

    boolean existsCnic(String cnic);

    List<String> findUsernamesLike(String base);

    List<StaffAccount> findTeachers(String branchCode);

    List<String> findPermissions(Role role);

    void save(StaffAccount account);

    void update(StaffAccount account);
}
