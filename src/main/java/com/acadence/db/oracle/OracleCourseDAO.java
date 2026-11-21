package com.acadence.db.oracle;

import com.acadence.bl.model.Course;
import com.acadence.bl.model.Subject;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.CourseDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OracleCourseDAO extends BaseDAO implements CourseDAO {

    @Override
    public List<Course> findAll() {
        return query("SELECT CODE, NAME, TARGET_TEST FROM COURSE ORDER BY CODE", null);
    }

    @Override
    public Course find(String courseCode) {
        List<Course> found = query("SELECT CODE, NAME, TARGET_TEST FROM COURSE WHERE CODE = ?", courseCode);
        if (found.isEmpty()) {
            return null;
        }
        return found.get(0);
    }

    private List<Course> query(String sql, String parameter) {
        List<Course> courses = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (parameter != null) {
                    statement.setString(1, parameter);
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        Course course = new Course();
                        course.setCode(rs.getString("CODE"));
                        course.setName(rs.getString("NAME"));
                        course.setTargetTest(rs.getString("TARGET_TEST"));
                        courses.add(course);
                    }
                }
            }
            for (Course course : courses) {
                course.setSubjects(findSubjects(connection, course.getCode()));
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return courses;
    }

    static List<Subject> findSubjects(Connection connection, String courseCode) throws SQLException {
        List<Subject> subjects = new ArrayList<>();
        String sql = "SELECT s.SUBJECT_ID, s.NAME FROM COURSE_SUBJECT cs JOIN SUBJECT s ON s.SUBJECT_ID = cs.SUBJECT_ID "
                + "WHERE cs.COURSE_CODE = ? ORDER BY s.SUBJECT_ID";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, courseCode);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Subject subject = new Subject();
                    subject.setSubjectId(rs.getInt("SUBJECT_ID"));
                    subject.setName(rs.getString("NAME"));
                    subjects.add(subject);
                }
            }
        }
        return subjects;
    }
}
