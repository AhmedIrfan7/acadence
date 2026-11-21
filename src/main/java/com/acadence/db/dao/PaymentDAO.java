package com.acadence.db.dao;

import com.acadence.bl.model.Payment;

public interface PaymentDAO {

    boolean isReferenceUsed(String reference);

    String save(Payment payment);
}
