package com.sie.snest.cloudedge.model;

import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.extension.IidpEngineExtension;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @Description
 * @Author kinven
 * @Date 2024/4/15 16:18
 */
@Slf4j
@ExtendWith(IidpEngineExtension.class)
class LogEdgeInstallTest {

    @Test
    void findAllByTraceIdAndApplicationId() {
    }

    @Test
    void findAllByTraceIdAndApplicationIds() {
    }

    @Test
    void updateTimeoutStatus() {
        LogEdgeInstall logEdgeInstall = new LogEdgeInstall();
        logEdgeInstall.setTraceId("123456");
        logEdgeInstall.setApplicationId("123456");
        logEdgeInstall.setStatus(EnumLogStatus.installing.name());
        logEdgeInstall.set("create_date","2024-04-15 14:18:00");
        logEdgeInstall.set("update_date","2024-04-15 14:18:00");
        logEdgeInstall.create();
        assertTrue(logEdgeInstall.updateTimeoutStatus(logEdgeInstall, LocalDateTime.now()));
    }
}