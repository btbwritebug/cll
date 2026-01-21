package com.sie.snest.cloudedge.utils;


import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @Description 利用Json作为中介的转换工具类
 * @Author kinven
 * @Date 2024/3/7 10:04
 */
public class JsonConvert {

    /**
     * 将对象转换为java对象
     *
     * @param obj   待转换对象
     * @param clazz 转换后的java对象类型
     * @param <T>   泛型
     * @return 转换后的java对象
     */
    public static <T> List<T> toJavaList(Object obj, Class<T> clazz) {
        if (ObjectUtils.isEmpty(obj)) {
            return new ArrayList<>();
        }
        if (obj instanceof String) {
            return JSONArray.parseArray((String) obj, clazz);
        }
        String jsonString = JSONArray.toJSONString(obj);
        if (!isJsonArray(jsonString)) {
            return new ArrayList<>();
        }
        return JSONArray.parseArray(jsonString, clazz);
    }

    /**
     * 将对象转换为java对象
     *
     * @param obj   待转换对象
     * @param clazz 转换后的java对象类型
     * @param <T>   泛型
     * @return 转换后的java对象
     */
    public static <T> T toJavaObject(Object obj, Class<T> clazz) {
        if (ObjectUtils.isEmpty(obj)) {
            return null;
        }
        if (obj instanceof String) {
            return JSONObject.parseObject((String) obj, clazz);
        }
        String jsonString = JSONObject.toJSONString(obj);
        if (!isJsonObject(jsonString)) {
            return null;
        }
        return JSONObject.parseObject(jsonString, clazz);
    }

    /**
     * 判断是否是json数组
     *
     * @param jsonString 待判断的json字符串
     * @return 是否是json数组
     */
    public static boolean isJsonArray(String jsonString) {
        if (StringUtils.isBlank(jsonString)) {
            return false;
        }
        return StringUtils.startsWith(jsonString, "[") && StringUtils.endsWith(jsonString, "]");
    }

    /**
     * 判断是否是json对象
     *
     * @param jsonString 待判断的json字符串
     * @return 是否是json对象
     */
    public static boolean isJsonObject(String jsonString) {
        if (StringUtils.isBlank(jsonString)) {
            return false;
        }
        return StringUtils.startsWith(jsonString, "{") && StringUtils.endsWith(jsonString, "}");
    }

    /**
     * 将对象转换为map
     *
     * @param obj 转换对象
     * @return 转换后的map
     */
    public static Map<String, Object> toMap(Object obj) {
        JSONObject jsonObject = toJavaObject(obj, JSONObject.class);
        return Optional.ofNullable(jsonObject).orElse(new JSONObject()).getInnerMap();
    }

    /**
     * 将对象转换为map
     *
     * @param obj 转换对象
     * @return 转换后的对象
     */
    public static List<Map<String, Object>> toMapList(Object obj) {
        List<JSONObject> list = toJavaList(obj, JSONObject.class);
        return list.stream().map(JSONObject::getInnerMap).collect(Collectors.toList());
    }

    public static List<Map<String, Object>> processList(List<Map<String, Object>> dataList, List<String> keysToProcess) {
        return dataList.stream()
                .map(dataMap -> {
                    Map<String, Object> updatedMap = new HashMap<>(dataMap);

                    for (String key : keysToProcess) {
                        if (updatedMap.containsKey(key) && updatedMap.get(key) instanceof Map) {
                            Map<String, Object> innerMap = (Map<String, Object>) updatedMap.get(key);
                            if (innerMap.containsKey("label")) {
                                updatedMap.put(key, innerMap.get("label"));
                            }
                        }
                    }

                    return updatedMap;
                })
                .collect(Collectors.toList());
    }
}
