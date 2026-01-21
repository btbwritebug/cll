package com.sie.snest.cloudedge.utils;

import com.sie.snest.engine.utils.ArrayUtils;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @Description
 * @Author kinven
 * @Date 2024/3/11 11:46
 */
@Slf4j
class JsonConvertTest {

    @Test
    void toJavaList() {
    }

    @Test
    void toJavaObject() {
    }

    @Test
    void isJsonArray() {
    }

    @Test
    void isJsonObject() {
    }

    @Test
    void toMap() {
        Map<String,Object> map = new HashMap<>();
        map.put("name","kinven");
        map.put("age",20);
        map.put("sex","male");
        map.put("address","beijing");
        Map<String,Object> result = JsonConvert.toMap(map);
        log.info("to map result: {}",result);
        assertEquals(map.get("name"),result.get("name"));
    }

    @Test
    void parrallList() {
        List<Map<String,Object>> list = new ArrayList<>();
        Map<String,Object> map = new HashMap<>();
        map.put("name","kinven");
        map.put("age",20);
        map.put("sex","male");
        map.put("address","beijing");
        list.add(map);
        Map<String,Object> map2 = new HashMap<>();
        map.put("name","kinven2");
        map.put("age",204);
        map.put("sex","male2");
        map.put("address","beijing2");
        list.add(map2);
        Map<String,Object> map3= new HashMap<>();
        map.put("name","kinven3");
        map.put("age",204);
        map.put("sex","male3");
        map.put("address","beijing3");
        list.add(map3);

        list.parallelStream().forEach(item -> {
            try {
                Thread.sleep(5000);
                log.info("item: {}",item);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        final List<Integer> list2 = Arrays.asList(0,1,2);
        list2.parallelStream().forEach(index -> {
            try {
                Map<String,Object> item = list.get(index);
                Thread.sleep(2000);
                log.info("index: {},item: {}",index,item);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    void testListToArray() {
        List<String> ids = new ArrayList<>();
        ids.add("a1");
        ids.add("b2");
        ids.add("c3");
        ids.add("D5");
        ids.add("e6");
        String[] idsArray = ids.toArray(ArrayUtils.EMPTY_STRING_ARRAY);
        log.info("idsArray: {}",idsArray);
    }
}