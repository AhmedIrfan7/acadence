package com.acadence.db.dao;

import com.acadence.bl.model.AttendanceRecord;
import com.acadence.bl.model.ClassSession;
import java.time.LocalDate;
import java.util.List;

public interface AttendanceDAO {

    void saveSession(ClassSession session);

    List<AttendanceRecord> findRecords(String rollNo, LocalDate from, LocalDate to);
}
