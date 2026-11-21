package com.acadence.db.dao;

import com.acadence.bl.model.Batch;
import com.acadence.bl.model.ContactLog;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.Notification;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.Test;
import java.util.List;

public interface NotificationDAO {

    void notifyTeachers(Batch batch);

    void notifyStaff(Test test);

    void notifyBranchManager(MarksSheet sheet);

    void notifyTeacher(MarksSheet sheet, String comment);

    void createAbsenceNotifications(List<Student> students);

    void createResultNotifications(int testId);

    void createFeeDueNotifications(List<FeeVoucher> vouchers);

    void clearFeeDue(List<FeeVoucher> vouchers);

    List<Notification> findOpen(List<String> branchCodes);

    Notification find(int notificationId);

    void saveContactLog(ContactLog log);

    Notification findNextOpen(List<String> branchCodes);

    int countOpen(String username, List<String> branchCodes);
}
