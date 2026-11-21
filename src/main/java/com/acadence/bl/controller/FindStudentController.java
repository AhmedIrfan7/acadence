package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.Student;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.StudentDAO;
import java.util.ArrayList;
import java.util.List;

public class FindStudentController {
    private StudentDAO studentDAO = DAOFactory.getStudentDAO();

    public FindStudentController() {
        UserSession.getInstance().checkPermission("UC-14");
    }

    public List<Student> searchStudent(String searchText) {
        Validator.validateSearchText(searchText);
        String text = searchText.trim().toUpperCase();
        if (text.matches("[A-Z0-9]{2,5}-[0-9]{2}-[0-9]{5}")) {
            List<Student> exact = new ArrayList<>();
            Student student = studentDAO.find(text);
            if (student != null && isInScope(student)) {
                exact.add(student);
            }
            return exact;
        }
        List<Student> students = studentDAO.search(searchText, UserSession.getInstance().getBranchCodes());
        if (students.size() > 50) {
            throw new BusinessRuleException("More than 50 students match. Please narrow the search.");
        }
        return students;
    }

    public Student selectStudent(String rollNo) {
        if (rollNo == null) {
            throw new BusinessRuleException("Select a student in the list.");
        }
        Student student = studentDAO.find(rollNo);
        if (student == null || !isInScope(student)) {
            throw new BusinessRuleException("Student " + rollNo + " was not found in your branches.");
        }
        return student;
    }

    private boolean isInScope(Student student) {
        List<String> branches = UserSession.getInstance().getBranchCodes();
        for (Enrollment enrollment : student.getEnrollments()) {
            if (branches.contains(enrollment.getBatch().getBranch().getBranchCode())) {
                return true;
            }
        }
        return false;
    }
}
