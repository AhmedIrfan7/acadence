package com.acadence.db;

import com.acadence.db.dao.AcademyDAO;
import com.acadence.db.dao.AttendanceDAO;
import com.acadence.db.dao.BatchDAO;
import com.acadence.db.dao.BranchDAO;
import com.acadence.db.dao.CourseDAO;
import com.acadence.db.dao.FeeVoucherDAO;
import com.acadence.db.dao.MarksDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.PaymentDAO;
import com.acadence.db.dao.ReportDAO;
import com.acadence.db.dao.ResultCardDAO;
import com.acadence.db.dao.StaffAccountDAO;
import com.acadence.db.dao.StudentDAO;
import com.acadence.db.dao.TestDAO;
import com.acadence.db.oracle.OracleAcademyDAO;
import com.acadence.db.oracle.OracleAttendanceDAO;
import com.acadence.db.oracle.OracleBatchDAO;
import com.acadence.db.oracle.OracleBranchDAO;
import com.acadence.db.oracle.OracleCourseDAO;
import com.acadence.db.oracle.OracleFeeVoucherDAO;
import com.acadence.db.oracle.OracleMarksDAO;
import com.acadence.db.oracle.OracleNotificationDAO;
import com.acadence.db.oracle.OraclePaymentDAO;
import com.acadence.db.oracle.OracleReportDAO;
import com.acadence.db.oracle.OracleResultCardDAO;
import com.acadence.db.oracle.OracleStaffAccountDAO;
import com.acadence.db.oracle.OracleStudentDAO;
import com.acadence.db.oracle.OracleTestDAO;

public class DAOFactory {

    public static AcademyDAO getAcademyDAO() {
        return new OracleAcademyDAO();
    }

    public static BranchDAO getBranchDAO() {
        return new OracleBranchDAO();
    }

    public static StaffAccountDAO getStaffAccountDAO() {
        return new OracleStaffAccountDAO();
    }

    public static CourseDAO getCourseDAO() {
        return new OracleCourseDAO();
    }

    public static BatchDAO getBatchDAO() {
        return new OracleBatchDAO();
    }

    public static StudentDAO getStudentDAO() {
        return new OracleStudentDAO();
    }

    public static AttendanceDAO getAttendanceDAO() {
        return new OracleAttendanceDAO();
    }

    public static TestDAO getTestDAO() {
        return new OracleTestDAO();
    }

    public static MarksDAO getMarksDAO() {
        return new OracleMarksDAO();
    }

    public static ResultCardDAO getResultCardDAO() {
        return new OracleResultCardDAO();
    }

    public static FeeVoucherDAO getFeeVoucherDAO() {
        return new OracleFeeVoucherDAO();
    }

    public static PaymentDAO getPaymentDAO() {
        return new OraclePaymentDAO();
    }

    public static NotificationDAO getNotificationDAO() {
        return new OracleNotificationDAO();
    }

    public static ReportDAO getReportDAO() {
        return new OracleReportDAO();
    }
}
