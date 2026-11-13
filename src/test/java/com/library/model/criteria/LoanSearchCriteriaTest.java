package com.library.model.criteria;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LoanSearchCriteriaTest {

    @Test
    void todayIsNullUntilTheCallerSetsItExplicitly() {
        LoanSearchCriteria criteria = new LoanSearchCriteria();
        LocalDate today = LocalDate.of(2026, 11, 13);

        assertNull(criteria.getToday());
        criteria.setToday(today);
        assertEquals(today, criteria.getToday());
        criteria.setToday(null);
        assertNull(criteria.getToday());
    }
}
