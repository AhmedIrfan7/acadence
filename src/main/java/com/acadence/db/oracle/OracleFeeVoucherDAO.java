package com.acadence.db.oracle;

import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.VoucherLineItem;
import com.acadence.bl.model.VoucherStatus;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.FeeVoucherDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OracleFeeVoucherDAO extends BaseDAO implements FeeVoucherDAO {

    @Override
    public List<FeeVoucher> findOutstanding(String rollNo) {
        String sql = "SELECT v.VOUCHER_NO, v.BILLING_MONTH, v.ISSUE_DATE, v.DUE_DATE, v.TOTAL_AMOUNT, v.STATUS, "
                + "NVL((SELECT SUM(pv.AMOUNT_APPLIED) FROM PAYMENT_VOUCHER pv WHERE pv.VOUCHER_NO = v.VOUCHER_NO), 0) AS PAID "
                + "FROM FEE_VOUCHER v WHERE v.ROLL_NO = ? AND v.STATUS <> 'Paid' ORDER BY v.BILLING_MONTH, v.VOUCHER_NO";
        List<FeeVoucher> vouchers = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, rollNo);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        FeeVoucher voucher = new FeeVoucher();
                        voucher.setVoucherNo(rs.getString("VOUCHER_NO"));
                        voucher.setBillingMonth(rs.getDate("BILLING_MONTH").toLocalDate());
                        voucher.setIssueDate(rs.getDate("ISSUE_DATE").toLocalDate());
                        voucher.setDueDate(rs.getDate("DUE_DATE").toLocalDate());
                        voucher.setTotalAmount(rs.getInt("TOTAL_AMOUNT"));
                        voucher.setStatus(VoucherStatus.valueOf(rs.getString("STATUS")));
                        voucher.setAmountPaid(rs.getInt("PAID"));
                        Student student = new Student();
                        student.setRollNo(rollNo);
                        voucher.setStudent(student);
                        vouchers.add(voucher);
                    }
                }
            }
            String lineSql = "SELECT LINE_ID, DESCRIPTION, AMOUNT FROM VOUCHER_LINE_ITEM WHERE VOUCHER_NO = ? ORDER BY LINE_ID";
            try (PreparedStatement statement = connection.prepareStatement(lineSql)) {
                for (FeeVoucher voucher : vouchers) {
                    statement.setString(1, voucher.getVoucherNo());
                    try (ResultSet rs = statement.executeQuery()) {
                        while (rs.next()) {
                            VoucherLineItem item = new VoucherLineItem();
                            item.setLineId(rs.getInt("LINE_ID"));
                            item.setDescription(rs.getString("DESCRIPTION"));
                            item.setAmount(rs.getInt("AMOUNT"));
                            voucher.getLineItems().add(item);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return vouchers;
    }

    @Override
    public void saveAll(List<FeeVoucher> vouchers) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            for (FeeVoucher voucher : vouchers) {
                String branchCode = voucher.getStudent().getRollNo().split("-")[0];
                OracleStudentDAO.insertVoucher(connection, voucher, branchCode);
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            for (FeeVoucher voucher : vouchers) {
                voucher.setVoucherNo(null);
            }
            throw translate(e);
        } finally {
            close(connection);
        }
    }
}
