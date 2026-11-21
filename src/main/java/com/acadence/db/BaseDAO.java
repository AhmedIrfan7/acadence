package com.acadence.db;

import com.acadence.bl.exception.DataAccessException;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.security.UserSession;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public abstract class BaseDAO {

    protected Connection getConnection() {
        try {
            Connection connection = DBConnection.getInstance().getConnection();
            StaffAccount user = UserSession.getInstance().getCurrentUser();
            String username = "";
            if (user != null) {
                username = user.getUsername();
            }
            connection.setClientInfo("OCSID.CLIENTID", username);
            return connection;
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    protected void rollback(Connection connection) {
        if (connection != null) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    protected void close(Connection connection) {
        if (connection != null) {
            try {
                if (!connection.getAutoCommit()) {
                    connection.rollback();
                    connection.setAutoCommit(true);
                }
                connection.close();
            } catch (SQLException ignored) {
            }
        }
    }

    protected DataAccessException translate(SQLException e) {
        int code = e.getErrorCode();
        String state = e.getSQLState();
        String text = String.valueOf(e.getMessage());
        if (code == 1) {
            return new DataAccessException("This record already exists (a unique value is already used).", e);
        }
        if (code == 2291) {
            return new DataAccessException("A related record is missing.", e);
        }
        if (code == 2292) {
            return new DataAccessException("This record is in use by other records and cannot be removed.", e);
        }
        if (code == 2290) {
            return new DataAccessException("A value is outside the allowed range.", e);
        }
        if (code == 1400) {
            return new DataAccessException("A required value is missing.", e);
        }
        if (code == 12899) {
            return new DataAccessException("A value is too long for its field.", e);
        }
        if ((state != null && state.startsWith("08")) || code == 17002 || code == 17008 || code == 17410
                || code == 12541 || code == 12514 || code == 1033 || code == 1034 || code == 1089
                || text.contains("UCP-") || text.contains("IO Error")) {
            return new DataAccessException("The database is not reachable. Check that Oracle is running, then try again.", e);
        }
        return new DataAccessException("Database error: " + text, e);
    }

    protected Date toSqlDate(LocalDate date) {
        if (date == null) {
            return null;
        }
        return Date.valueOf(date);
    }

    protected LocalDate toLocalDate(Date date) {
        if (date == null) {
            return null;
        }
        return date.toLocalDate();
    }

    protected Timestamp toTimestamp(LocalDateTime time) {
        if (time == null) {
            return null;
        }
        return Timestamp.valueOf(time);
    }

    protected LocalDateTime toLocalDateTime(Timestamp time) {
        if (time == null) {
            return null;
        }
        return time.toLocalDateTime();
    }

    protected String yesNo(boolean value) {
        if (value) {
            return "Y";
        }
        return "N";
    }

    protected String placeholders(List<?> values) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append("?");
        }
        return text.toString();
    }
}
