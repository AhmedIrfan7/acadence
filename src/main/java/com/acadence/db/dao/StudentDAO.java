package com.acadence.db.dao;

import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Guardian;
import com.acadence.bl.model.Student;
import java.time.LocalDate;
import java.util.List;

public interface StudentDAO {

    Guardian findGuardianByPhone(String phone);

    List<Student> findPossibleDuplicates(Student student);

    String register(Student student, Enrollment enrollment, FeeVoucher voucher);

    List<Student> findRoster(String batchCode);

    List<Student> search(String text, List<String> branchCodes);

    Student find(String rollNo);

    List<Student> findStudentsDue(LocalDate month, List<String> batchCodes);

    String getStudentSummary(String rollNo);

    void updateEnrollment(Enrollment enrollment);
}
