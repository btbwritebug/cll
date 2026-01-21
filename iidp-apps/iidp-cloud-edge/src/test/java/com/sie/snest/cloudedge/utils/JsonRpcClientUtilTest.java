package com.sie.snest.cloudedge.utils;

import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @Description
 * @Author kinven
 * @Date 2024/2/1 17:10
 */
public class JsonRpcClientUtilTest {
    private static final Logger logger = LoggerFactory.getLogger(JsonRpcClientUtilTest.class);

    @BeforeAll
    public void init() {

    }

    @Test
    public void testCallServicePositive() {
        String hostUrl = "http://192.168.168.25:30694/api"; //开发机器地址,
        String app = "apiadapt";
        String model = "ops_cloud_registration";
        String service = "pub_findOnlyOne"; //不需要权限控制
        String tag = "master";
        JSONObject args = new JSONObject();
        Map<String, Object> context = new HashMap<>();
        JSONObject result = JsonRpcClientUtil.callService(hostUrl, app, model, service, tag, args, context);
        assertNotNull(result);
        assertFalse(result.containsKey("error"));
    }

    @Test
    public void testCallServiceNegative() {
        String hostUrl = "http://192.168.168.25:30694/api";
        String app = "apiadapt";
        String model = "ops_cloud_registration";
        String service = "findOnlyOne";
        String tag = "master";
        JSONObject args = new JSONObject();
        Map<String, Object> context = new HashMap<>();

        assertThrows(RuntimeException.class, () -> {
            JsonRpcClientUtil.callService(hostUrl, app, model, service, tag, args, context);
        });
    }

    @Test
    public void checkHealth() {
        String hostUrl = "http://192.168.168.25:30694/api";
        assertTrue(JsonRpcClientUtil.checkHealth(hostUrl));
    }

    @Test
    public void testCheckHealthNegative() {
        assertFalse(JsonRpcClientUtil.checkHealth("invalidUrl"));
    }
}