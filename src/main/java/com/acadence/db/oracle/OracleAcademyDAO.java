package com.acadence.db.oracle;

import com.acadence.bl.model.Academy;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.AcademyDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class OracleAcademyDAO extends BaseDAO implements AcademyDAO {

    @Override
    public Academy getAcademy() {
        String sql = "SELECT ACADEMY_ID, NAME, FEE_DUE_DAY, LATE_FINE, PARTIAL_PAYMENT_ALLOWED, ATTENDANCE_EDIT_HOURS, "
                + "ABSENCE_ALERT_LIMIT FROM ACADEMY WHERE ACADEMY_ID = 1";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            Academy academy = new Academy();
            if (rs.next()) {
                academy.setAcademyId(rs.getInt("ACADEMY_ID"));
                academy.setName(rs.getString("NAME"));
                academy.setFeeDueDay(rs.getInt("FEE_DUE_DAY"));
                academy.setLateFine(rs.getInt("LATE_FINE"));
                academy.setPartialPaymentAllowed("Y".equals(rs.getString("PARTIAL_PAYMENT_ALLOWED")));
                academy.setAttendanceEditHours(rs.getInt("ATTENDANCE_EDIT_HOURS"));
                academy.setAbsenceAlertLimit(rs.getInt("ABSENCE_ALERT_LIMIT"));
            }
            return academy;
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public void updateAcademy(Academy academy) {
        String sql = "UPDATE ACADEMY SET NAME = ?, FEE_DUE_DAY = ?, LATE_FINE = ?, PARTIAL_PAYMENT_ALLOWED = ?, "
                + "ATTENDANCE_EDIT_HOURS = ?, ABSENCE_ALERT_LIMIT = ? WHERE ACADEMY_ID = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, academy.getName());
            statement.setInt(2, academy.getFeeDueDay());
            statement.setInt(3, academy.getLateFine());
            statement.setString(4, yesNo(academy.isPartialPaymentAllowed()));
            statement.setInt(5, academy.getAttendanceEditHours());
            statement.setInt(6, academy.getAbsenceAlertLimit());
            statement.setInt(7, academy.getAcademyId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }
}
