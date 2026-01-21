package com.sie.snest.cloudedge.model;


import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.extension.IidpEngineExtension;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * @Description
 * @Author kinven
 * @Date 2024/2/20 10:15
 */
@Slf4j
@ExtendWith(IidpEngineExtension.class)
public class CloudRegistrationTest {
    private CloudRegistration mockCloudRegistration;

    @BeforeEach
    public void init() {
        CloudRegistration findOnlyOne = new CloudRegistration();
        findOnlyOne.setId("testId1");
        findOnlyOne.setStatus(1);
        findOnlyOne.setCloudAddress("http://localhost:8080");
        findOnlyOne.setMyAddress("http://localhost:8080");
        findOnlyOne.setProjectName("projectTest");
        findOnlyOne.setProjectDescription("projectDescriptionTest");
        findOnlyOne.setContactPerson("kinven");
        findOnlyOne.setContactPhone("1234567890");
        mockCloudRegistration = mock(CloudRegistration.class);
        when(mockCloudRegistration.findOnlyOne()).thenReturn(findOnlyOne);
    }

    @Test
    public void cloudRegister() {
        // 需要用mockit模拟网络
        CloudRegistration cloudRegistration = new CloudRegistration();
        CloudRegistration lastRegistration = mockCloudRegistration.findOnlyOne();
        assertThrows(IllegalArgumentException.class ,() -> {
            cloudRegistration.cloudRegister(lastRegistration.getRecordSet());
        });
    }

    @Test
    public void findOnlyOne() {
        CloudRegistration cloudRegistration = new CloudRegistration();
        CloudRegistration result = cloudRegistration.findOnlyOne();
        log.info("result:{}",result);
        assertNotNull(result.getId());
    }

    @Test
    public void pubFindOnlyOne() {
        CloudRegistration cloudRegistration = new CloudRegistration();
        CloudRegistration result = cloudRegistration.pubFindOnlyOne();
        assertNotNull(result.getId());
    }

    @Test
    public void applyStatus() {
        CloudRegistration cloudRegistration = new CloudRegistration();
        CloudRegistration lastRegistration = cloudRegistration.findOnlyOne();
        RecordSet recordSet = cloudRegistration.getMeta().get(cloudRegistration.getModelName());
        Map<String,Object> args = new HashMap<>();
        args.put("status", "2");
        args.put("id",lastRegistration.getId());
        recordSet.getMeta().setArguments(args);
        lastRegistration.applyStatus(recordSet);
        CloudRegistration result = cloudRegistration.findOnlyOne();
        assertEquals(2,result.getStatus());
        recordSet.getMeta().setArguments(new HashMap<>()); //必须恢复，否则下次就出错
    }

    @Test
    public void pubSearch() {
        CloudRegistration cloudRegistration = new CloudRegistration();
        cloudRegistration.findOnlyOne();
        List<CloudRegistration> result = cloudRegistration.pubSearch(Filter.EMPTY_FILTER, Collections.singletonList("*"),1, 0,null);
        assertFalse(result.isEmpty());
    }
}