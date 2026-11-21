package com.acadence.bl.util;

import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Gender;
import com.acadence.bl.model.PaymentMethod;
import com.acadence.bl.model.Role;
import java.time.LocalDate;
import java.time.LocalTime;

public class Validator {

    private static final String PERSON_NAME = "[A-Za-z][A-Za-z .]{1,59}";

    public static void validateBranch(String name, String branchCode, String city, String address,
                                      String phone, LocalDate openingDate) {
        required("name", name, 60);
        if (branchCode == null || !branchCode.matches("[A-Z0-9]{2,5}")) {
            throw new ValidationException("branchCode", "Branch code must be 2 to 5 capital letters or digits (e.g. ISB, RWP2).");
        }
        required("city", city, 40);
        required("address", address, 150);
        if (normalizePhone(phone) == null) {
            throw new ValidationException("phone", "Enter a valid phone number, e.g. 051-1234567 or 0300-1234567.");
        }
        if (openingDate == null) {
            throw new ValidationException("openingDate", "Select the opening date.");
        }
    }

    public static void validateStaff(String fullName, String cnic, String mobile, Role role) {
        personName("fullName", fullName, "Full name");
        if (normalizeCnic(cnic) == null) {
            throw new ValidationException("cnic", "CNIC must have 13 digits (dashes are optional).");
        }
        String phone = normalizePhone(mobile);
        if (phone == null || !phone.startsWith("+923")) {
            throw new ValidationException("mobile", "Enter a valid mobile number, e.g. 0300-1234567.");
        }
        if (role == null) {
            throw new ValidationException("role", "Select a role.");
        }
    }

    public static void validateBatch(String name, LocalDate startDate, LocalDate endDate, int capacity,
                                     int admissionFee, int monthlyFee) {
        required("name", name, 60);
        if (startDate == null) {
            throw new ValidationException("startDate", "Select the start date.");
        }
        if (endDate == null || !endDate.isAfter(startDate)) {
            throw new ValidationException("endDate", "The end date must be after the start date.");
        }
        range("capacity", capacity, 1, 500, "Capacity");
        range("admissionFee", admissionFee, 0, 1000000, "Admission fee");
        range("monthlyFee", monthlyFee, 0, 1000000, "Monthly fee");
    }

    public static void validateSlot(LocalTime startTime, LocalTime endTime, String room) {
        if (startTime == null) {
            throw new ValidationException("startTime", "Enter the start time, e.g. 16:00.");
        }
        if (endTime == null || !startTime.isBefore(endTime)) {
            throw new ValidationException("endTime", "The end time must be after the start time.");
        }
        required("room", room, 20);
    }

    public static void validateStudent(String name, String fatherName, LocalDate dateOfBirth, Gender gender,
                                       String address, String previousQualification, String targetTest,
                                       String bFormOrCnic) {
        personName("name", name, "Name");
        personName("fatherName", fatherName, "Father's name");
        if (dateOfBirth == null || !dateOfBirth.isBefore(LocalDate.now().minusYears(10))
                || dateOfBirth.isBefore(LocalDate.now().minusYears(40))) {
            throw new ValidationException("dateOfBirth", "Enter a date of birth in the past (age 10 to 40).");
        }
        if (gender == null) {
            throw new ValidationException("gender", "Select the gender.");
        }
        required("address", address, 150);
        required("previousQualification", previousQualification, 60);
        required("targetTest", targetTest, 20);
        if (bFormOrCnic != null && !bFormOrCnic.isBlank() && normalizeCnic(bFormOrCnic) == null) {
            throw new ValidationException("bFormOrCnic", "B-Form or CNIC must have 13 digits (dashes are optional).");
        }
    }

    public static void validateGuardian(String name, String relationship, String phone) {
        personName("guardianName", name, "Guardian name");
        required("relationship", relationship, 20);
        if (normalizePhone(phone) == null) {
            throw new ValidationException("guardianPhone", "Enter a valid phone number, e.g. 0300-1234567.");
        }
    }

    public static void validateTest(String title, LocalDate date, LocalTime time, int duration, String syllabus) {
        required("title", title, 80);
        if (date == null) {
            throw new ValidationException("date", "Select the test date.");
        }
        if (time == null) {
            throw new ValidationException("time", "Enter the start time, e.g. 10:00.");
        }
        range("duration", duration, 10, 300, "Duration (minutes)");
        required("syllabus", syllabus, 300);
    }

    public static void validateMarkingScheme(double marksPerCorrect, double deductionPerWrong) {
        if (marksPerCorrect <= 0 || marksPerCorrect > 10 || !twoDecimals(marksPerCorrect)) {
            throw new ValidationException("marksPerCorrect", "Marks per correct answer must be above 0 (at most 10, 2 decimals).");
        }
        if (deductionPerWrong < 0 || deductionPerWrong > marksPerCorrect || !twoDecimals(deductionPerWrong)) {
            throw new ValidationException("deductionPerWrong", "Deduction per wrong answer must be 0 or more, and not more than the marks per correct.");
        }
    }

    public static void validateVoucherDates(LocalDate issueDate, LocalDate dueDate) {
        if (issueDate == null) {
            throw new ValidationException("issueDate", "Select the issue date.");
        }
        if (dueDate == null || dueDate.isBefore(issueDate)) {
            throw new ValidationException("dueDate", "The due date must be on or after the issue date.");
        }
    }

    public static void validatePayment(int amount, PaymentMethod method, String reference) {
        if (amount <= 0) {
            throw new ValidationException("amount", "The amount must be more than zero.");
        }
        if (method == null) {
            throw new ValidationException("method", "Select the payment method.");
        }
        if (method != PaymentMethod.Cash && (reference == null || reference.isBlank())) {
            throw new ValidationException("reference", "A reference is required for bank and mobile wallet payments.");
        }
        if (reference != null && reference.trim().length() > 40) {
            throw new ValidationException("reference", "The reference can have at most 40 characters.");
        }
    }

    public static void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null) {
            throw new ValidationException("fromDate", "Select the start of the date range.");
        }
        if (toDate == null || toDate.isBefore(fromDate)) {
            throw new ValidationException("toDate", "The end of the date range must be on or after its start.");
        }
    }

    public static void validateSearchText(String text) {
        if (text == null || text.trim().length() < 2) {
            throw new ValidationException("searchText", "Enter at least 2 characters to search.");
        }
    }

    public static void validatePassword(String password) {
        if (password == null || password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")) {
            throw new ValidationException("password", "The password must have at least 8 characters, with letters and digits.");
        }
    }

    public static String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("[\\s-]", "");
        if (digits.startsWith("+92")) {
            digits = digits.substring(3);
        } else if (digits.startsWith("92") && digits.length() > 10) {
            digits = digits.substring(2);
        } else if (digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        if (!digits.matches("[1-9][0-9]{8,9}")) {
            return null;
        }
        return "+92" + digits;
    }

    public static String normalizeCnic(String cnic) {
        if (cnic == null) {
            return null;
        }
        String digits = cnic.replace("-", "").trim();
        if (!digits.matches("[0-9]{13}")) {
            return null;
        }
        return digits;
    }

    private static void required(String field, String value, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field, "This field is required.");
        }
        if (value.trim().length() > maxLength) {
            throw new ValidationException(field, "This field can have at most " + maxLength + " characters.");
        }
    }

    private static void personName(String field, String value, String label) {
        if (value == null || !value.trim().matches(PERSON_NAME)) {
            throw new ValidationException(field, label + " must be 2 to 60 letters, spaces or dots.");
        }
    }

    private static void range(String field, int value, int min, int max, String label) {
        if (value < min || value > max) {
            throw new ValidationException(field, label + " must be between " + min + " and " + max + ".");
        }
    }

    private static boolean twoDecimals(double value) {
        return Math.abs(value * 100 - Math.round(value * 100)) < 0.000001;
    }
}
