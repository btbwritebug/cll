package com.sie.snest.cloudedge.model;

import com.google.common.collect.ImmutableMap;
import com.sie.snest.engine.rule.Filter;
import org.apache.commons.collections.MapUtils;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @Description
 * @Author kinven
 * @Date 2024/2/20 10:35
 */
public class CloudEdgeProxyTest {

    private String proxyAddress = "http://192.168.168.25:30694/api";
    private String appName = "apiadapt";
    private String cloudModelName = "ops_cloud_registration";

    private String edgeModelName = "ops_edge_registration";

    private String edgeMetaApp = "ops_edge_meta_app";
    private String appTag = "master";

    @Test
    public void proxy() {
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        assertTrue(proxy.connect());
    }

    @Test
    public void searchProxy() {
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        List<Map<String,Object>> list = proxy.searchProxy(Filter.EMPTY_FILTER, Collections.singletonList("*"),1,0,null);
        assertNotNull(list);
    }

    @Test
    public void searchProxySecond() {
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        List<Map<String,Object>> list = proxy.searchProxy(Filter.EMPTY_FILTER, Collections.singletonList("*"),1,0,null);
        assertNotNull(list);
    }

    @Test
    public void createProxy() {
        // 应该都要失败
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        assertThrows(RuntimeException.class,() ->
            proxy.createProxy(Collections.singletonList(
                    MapUtils.putAll( new HashMap<String,Object>(), new Object[] {
                            "cloudAddress",proxyAddress,
                            "myAddress","http://localhost:33094/api",
                            "projectName","测试项目",
                            "projectDescription","测试描述",
                            "contact","test13888888888",
                            "contactPhone","13888888888",
                            })))
        );

    }

    @Test
    public void updateProxy() {
        // 应该都要失败
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        assertThrows(RuntimeException.class,() -> {
            proxy.updateProxy(new ImmutableMap.Builder<String,Object>()
                    .put("id","abc123")
                    .put("cloudAddress",proxyAddress)
                    .put("myAddress","http://localhost:33094/api")
                    .put("projectName","测试项目")
                    .put("projectDescription","测试描述")
                    .put("contact","test13888888888")
                    .put("contactPhone","13888888888")
                    .build());
        });
    }

    @Test
    public void deleteProxy() {
        // 应该都要失败
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        assertThrows(RuntimeException.class,() -> {
            proxy.deleteProxy(Collections.singletonList("abc123"));
        });
    }

    @Test
    public void connect() {
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        assertTrue(proxy.connect());
    }

    @Test
    public void registerProxy() {
    }

    @Test
    public void applyStatusProxy() {
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        Map<String,Object> cloudRecord = proxy.findOnlyOneProxy();
        Boolean result = proxy.applyStatusProxy(new ImmutableMap.Builder<String,Object>()
                .put("id", Optional.ofNullable(cloudRecord.get("id")).orElse(""))
                .put("status",1)
                .build());
        assertTrue(result);
        result = proxy.applyStatusProxy(new ImmutableMap.Builder<String,Object>()
                .put("id", "abc")
                .put("status",1)
                .build());
        assertFalse(result);
    }

    @Test
    public void findOnlyOneProxy() {
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress);
        proxy.setAppName(appName);
        proxy.setApiName(cloudModelName);
        proxy.setAppTag(appTag);
        proxy.setProxyModel(new CloudRegistration());
        Map<String,Object> cloudRecord = proxy.findOnlyOneProxy();
        assertNotNull(cloudRecord.get("id"));
    }
}