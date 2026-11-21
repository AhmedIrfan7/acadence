package com.acadence.db.dao;

import com.acadence.bl.model.Academy;

public interface AcademyDAO {

    Academy getAcademy();

    void updateAcademy(Academy academy);
}
