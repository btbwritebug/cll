package com.sie.snest.cloudedge.model.datasync;

import org.apache.commons.lang3.time.DateUtils;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.text.ParseException;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author Kris
 */
class DataRuleTest {

    @Test
    void testIsWithinEffectiveTime() throws ParseException {
        DataRule dataRule =  new DataRule();
        dataRule.setLimited(DataRule.NOT_TIME_LIMIT);
        assertTrue(dataRule.isWithinEffectiveTime(new Timestamp(new Date().getTime())));

        dataRule.setLimited(DataRule.TIME_LIMIT);
        Timestamp startTime = new Timestamp(DateUtils.parseDate("2024-01-01 00:00:00", "yyyy-MM-dd HH:mm:ss").getTime());
        Timestamp endTime = new Timestamp(DateUtils.parseDate("2024-01-03 00:00:00", "yyyy-MM-dd HH:mm:ss").getTime());
        Timestamp now = new Timestamp(DateUtils.parseDate("2024-01-02 00:00:00", "yyyy-MM-dd HH:mm:ss").getTime());

        dataRule.setStartTime(startTime);
        assertTrue(dataRule.isWithinEffectiveTime(now));

        dataRule.setStartTime(endTime);
        assertFalse(dataRule.isWithinEffectiveTime(now));

        dataRule.setStartTime(null);
        dataRule.setEndTime(startTime);
        assertFalse(dataRule.isWithinEffectiveTime(now));

        dataRule.setStartTime(null);
        dataRule.setEndTime(endTime);
        assertTrue(dataRule.isWithinEffectiveTime(now));

        dataRule.setStartTime(startTime);
        dataRule.setEndTime(endTime);
        assertTrue(dataRule.isWithinEffectiveTime(now));
    }
}