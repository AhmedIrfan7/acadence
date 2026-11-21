package com.acadence.db.dao;

import com.acadence.bl.model.Batch;
import com.acadence.bl.model.ClassSession;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.model.TimetableSlot;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

public interface BatchDAO {

    Batch find(String batchCode);

    List<Batch> findByCodes(List<String> batchCodes);

    List<Batch> findOpenBatches(String branchCode, String targetTest);

    List<Batch> findBatchesOfTeacher(String username);

    List<TimetableSlot> findClashCandidates(DayOfWeek day, StaffAccount teacher, String room, String branchCode);

    boolean isNameUsed(String branchCode, String name);

    List<ClassSession> findTodaySessions(String username, LocalDate date);

    ClassSession findSession(int sessionId);

    void save(Batch batch);

    void update(Batch batch);
}
