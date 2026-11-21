package com.acadence.db.dao;

import com.acadence.bl.model.Course;
import java.util.List;

public interface CourseDAO {

    List<Course> findAll();

    Course find(String courseCode);
}
