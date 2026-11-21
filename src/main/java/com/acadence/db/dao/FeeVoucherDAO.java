package com.acadence.db.dao;

import com.acadence.bl.model.FeeVoucher;
import java.util.List;

public interface FeeVoucherDAO {

    List<FeeVoucher> findOutstanding(String rollNo);

    void saveAll(List<FeeVoucher> vouchers);
}
