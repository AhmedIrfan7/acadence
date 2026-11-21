package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.BatchStatus;
import com.acadence.bl.model.BatchType;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.BranchStatus;
import com.acadence.bl.model.Course;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.model.Subject;
import com.acadence.bl.model.TimetableSlot;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.BatchDAO;
import com.acadence.db.dao.BranchDAO;
import com.acadence.db.dao.CourseDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.StaffAccountDAO;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class SetUpBatchController {
    private CourseDAO courseDAO = DAOFactory.getCourseDAO();
    private BranchDAO branchDAO = DAOFactory.getBranchDAO();
    private BatchDAO batchDAO = DAOFactory.getBatchDAO();
    private StaffAccountDAO staffAccountDAO = DAOFactory.getStaffAccountDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private Batch batch;
    private String branchCode;
    private boolean editing;

    public SetUpBatchController() {
        UserSession.getInstance().checkPermission("UC-03");
        branchCode = UserSession.getInstance().getBranchCodes().get(0);
    }

    public List<Course> setUpBatch() {
        batch = null;
        editing = false;
        return courseDAO.findAll();
    }

    public void setBranchCode(String branchCode) {
        if (!UserSession.getInstance().getBranchCodes().contains(branchCode)) {
            throw new BusinessRuleException("You can only set up batches in your own branch.");
        }
        this.branchCode = branchCode;
    }

    public Batch selectCourse(String courseCode, BatchType batchType) {
        if (courseCode == null) {
            throw new ValidationException("course", "Select a course.");
        }
        if (batchType == null) {
            throw new ValidationException("batchType", "Select the batch type.");
        }
        Course course = courseDAO.find(courseCode);
        Branch branch = branchDAO.find(branchCode);
        if (branch.getStatus() != BranchStatus.Active) {
            throw new BusinessRuleException("Branch " + branchCode + " is Inactive, so it accepts no new batches.");
        }
        batch = branch.createBatch(course, batchType);
        String code = batch.generateBatchCode();
        if (batchDAO.find(code) != null) {
            batch = null;
            throw new BusinessRuleException("Batch " + code + " already exists. Choose another batch type, or edit that batch.");
        }
        editing = false;
        return batch;
    }

    public void enterBatchDetails(String name, LocalDate startDate, LocalDate endDate, int capacity,
                                  int admissionFee, int monthlyFee) {
        checkStarted();
        Validator.validateBatch(name, startDate, endDate, capacity, admissionFee, monthlyFee);
        boolean sameName = editing && name.trim().equalsIgnoreCase(batch.getName());
        if (!sameName) {
            boolean used = batchDAO.isNameUsed(branchCode, name);
            if (used) {
                throw new ValidationException("name", "The name \"" + name.trim() + "\" is already used in branch " + branchCode + ".");
            }
        }
        if (editing && capacity < batch.getActiveStudents()) {
            throw new ValidationException("capacity", "The batch already has " + batch.getActiveStudents() + " active students.");
        }
        batch.setDetails(name.trim(), startDate, endDate, capacity, admissionFee, monthlyFee);
    }

    public void addTimetableSlot(DayOfWeek day, LocalTime startTime, LocalTime endTime, Subject subject,
                                 StaffAccount teacher, String room) {
        checkStarted();
        if (batch.getStartDate() == null) {
            throw new BusinessRuleException("Enter the batch details first.");
        }
        if (day == null) {
            throw new ValidationException("day", "Select the day.");
        }
        Validator.validateSlot(startTime, endTime, room);
        if (subject == null) {
            throw new ValidationException("subject", "Select the subject.");
        }
        if (teacher == null) {
            throw new ValidationException("teacher", "Select a teacher for " + subject.getName() + ".");
        }
        TimetableSlot slot = batch.addTimetableSlot(day, startTime, endTime, subject, teacher, room.trim());
        List<TimetableSlot> others = batchDAO.findClashCandidates(day, teacher, room.trim(), branchCode);
        for (TimetableSlot own : batch.getSlots()) {
            others.add(own);
        }
        for (TimetableSlot other : others) {
            boolean ownSaved = other.getBatch().getBatchCode().equals(batch.getBatchCode()) && other.getSlotId() != 0
                    && !batch.getSlots().contains(other);
            if (!ownSaved) {
                boolean clash = slot.clashesWith(other);
                if (clash) {
                    batch.getSlots().remove(slot);
                    throw new BusinessRuleException("Clash with batch " + other.getBatch().getBatchCode() + ": "
                            + other.getSubject().getName() + " on " + other.getDay() + " " + other.getStartTime() + "-"
                            + other.getEndTime() + " (" + other.getTeacher().getFullName() + ", " + other.getRoom() + ").");
                }
            }
        }
    }

    public void removeTimetableSlot(TimetableSlot slot) {
        checkStarted();
        batch.getSlots().remove(slot);
    }

    public int endTimetable() {
        checkStarted();
        if (batch.getStartDate() == null) {
            throw new BusinessRuleException("Enter the batch details first.");
        }
        if (batch.getSlots().isEmpty()) {
            throw new BusinessRuleException("Add at least one timetable slot.");
        }
        int count = batch.countSessionsToCreate();
        return count;
    }

    public List<Subject> getUnassignedSubjects() {
        List<Subject> missing = new ArrayList<>();
        for (Subject subject : batch.getCourse().getSubjects()) {
            boolean found = false;
            for (TimetableSlot slot : batch.getSlots()) {
                if (slot.getSubject().getSubjectId() == subject.getSubjectId()) {
                    found = true;
                }
            }
            if (!found) {
                missing.add(subject);
            }
        }
        return missing;
    }

    public Batch confirmBatch() {
        endTimetable();
        List<Subject> missing = getUnassignedSubjects();
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("These subjects have no teacher yet: " + names(missing)
                    + ". Add a slot for them, or save the batch as Draft.");
        }
        batch.generateSessions();
        batch.openForEnrollment();
        if (editing) {
            batchDAO.update(batch);
        } else {
            batchDAO.save(batch);
        }
        notificationDAO.notifyTeachers(batch);
        Batch saved = batch;
        batch = null;
        editing = false;
        return saved;
    }

    public List<StaffAccount> getTeachers() {
        return staffAccountDAO.findTeachers(branchCode);
    }

    public List<Batch> getBatches() {
        return batchDAO.findBatchesOfTeacher(UserSession.getInstance().getCurrentUser().getUsername());
    }

    public void editBatch(String batchCode) {
        if (batchCode == null) {
            throw new BusinessRuleException("Select a batch to edit.");
        }
        Batch found = batchDAO.find(batchCode);
        if (!UserSession.getInstance().getBranchCodes().contains(found.getBranch().getBranchCode())) {
            throw new BusinessRuleException("You can only edit batches of your own branch.");
        }
        if (found.getStatus() == BatchStatus.Closed) {
            throw new BusinessRuleException("Batch " + batchCode + " is Closed.");
        }
        batch = found;
        branchCode = found.getBranch().getBranchCode();
        editing = true;
    }

    public Batch getBatch() {
        return batch;
    }

    public void saveAsDraft() {
        checkStarted();
        if (batch.getStartDate() == null) {
            throw new BusinessRuleException("Enter the batch details first.");
        }
        if (editing && batch.getStatus() != BatchStatus.Draft) {
            throw new BusinessRuleException("Only a new batch can be saved as Draft.");
        }
        if (editing) {
            batchDAO.update(batch);
        } else {
            batchDAO.save(batch);
        }
        batch = null;
        editing = false;
    }

    private void checkStarted() {
        if (batch == null) {
            throw new BusinessRuleException("Select the course and batch type first (or choose a batch to edit).");
        }
    }

    private String names(List<Subject> subjects) {
        List<String> names = new ArrayList<>();
        for (Subject subject : subjects) {
            names.add(subject.getName());
        }
        return String.join(", ", names);
    }
}
