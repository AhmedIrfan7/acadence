package com.acadence.db.oracle;

import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Payment;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.PaymentDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class OraclePaymentDAO extends BaseDAO implements PaymentDAO {

    @Override
    public boolean isReferenceUsed(String reference) {
        String sql = "SELECT COUNT(*) FROM PAYMENT WHERE UPPER(REFERENCE) = UPPER(?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, reference.trim());
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public String save(Payment payment) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            String branchCode = payment.getVouchers().get(0).getVoucherNo().split("-")[0];
            String receiptNo = branchCode + "-R-" + String.format("%06d", OracleStudentDAO.nextValue(connection, "RECEIPT_NO_SEQ"));
            String sql = "INSERT INTO PAYMENT (RECEIPT_NO, AMOUNT, METHOD, REFERENCE, PAID_AT, RECEIVED_BY) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, receiptNo);
                statement.setInt(2, payment.getAmount());
                statement.setString(3, payment.getMethod().name());
                statement.setString(4, payment.getReference());
                statement.setTimestamp(5, toTimestamp(payment.getPaidAt()));
                statement.setString(6, payment.getReceivedBy().getUsername());
                statement.executeUpdate();
            }
            String paidSql = "SELECT NVL(SUM(AMOUNT_APPLIED), 0) FROM PAYMENT_VOUCHER WHERE VOUCHER_NO = ?";
            String linkSql = "INSERT INTO PAYMENT_VOUCHER (RECEIPT_NO, VOUCHER_NO, AMOUNT_APPLIED) VALUES (?, ?, ?)";
            String statusSql = "UPDATE FEE_VOUCHER SET STATUS = ? WHERE VOUCHER_NO = ?";
            for (FeeVoucher voucher : payment.getVouchers()) {
                int alreadyPaid = 0;
                try (PreparedStatement statement = connection.prepareStatement(paidSql)) {
                    statement.setString(1, voucher.getVoucherNo());
                    try (ResultSet rs = statement.executeQuery()) {
                        rs.next();
                        alreadyPaid = rs.getInt(1);
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(linkSql)) {
                    statement.setString(1, receiptNo);
                    statement.setString(2, voucher.getVoucherNo());
                    statement.setInt(3, voucher.getAmountPaid() - alreadyPaid);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(statusSql)) {
                    statement.setString(1, voucher.getStatus().name());
                    statement.setString(2, voucher.getVoucherNo());
                    statement.executeUpdate();
                }
            }
            connection.commit();
            payment.setReceiptNo(receiptNo);
            return receiptNo;
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }
}
