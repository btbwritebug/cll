package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.Constants;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Description 按照内容进行扩充处理
 * @Author kinven
 * @Date 2024/5/9 16:32
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionContext implements Serializable {

    /**
     * 跟踪的ID
     */
    private String traceId;

    /**
     * 状态处理
     */
    private String status;


    /**
     * 数据规则,产生的内容为dataRule的内容
     * 请参考ops_data_rule规则
     */
    private JSONObject dataRule;

    /**
     * 数据接收端，这里智能是单个接收端
     * {
     *     ”id“：”“,
     *     ”name":"",
     *     "type":"",
     *     "address":"",
     *      "myAddress":""
     * }
     */
    private JSONObject dataReceiver;

    /**
     * 产生的Dag图，结构如下
     + "  \"nodes\": [\n"
     + "  { \"id\":\"1\" },\n"
     + "  { \"id\":\"2\" },\n"
     + "  { \"id\":\"3\" },\n"
     + "  { \"id\":\"4\" }\n"
     + "  ],\n"
     + "  \"edges\": [\n"
     + "  { \"source\":\"1\", \"target\":\"2\" },\n"
     + "  { \"source\":\"1\", \"target\":\"3\" }\n"
     + "  ]\n,"
     * "  \"subDags\": []\n"
     */
    private JSONObject dagTemplate = new JSONObject();

    /**
     * 运行时的dag,记录dagId，dagCode，topDagId，topDagCode
     * {
     *      "dagId":1,
     *      "dagCode":"",
     *      "topDagId":1,
     *      "topDagCode":""
     * }
     */
    private JSONObject currentDag = new JSONObject();

    /**
     * 运行时的节点，记录当前运行的node值，以及配置
     * 请参考ExecutionNode结构
     */
    private JSONObject currentNode = new JSONObject();

    /**
     * 应用的名称
     */
    private String appName;

    /**
     * 模型的名称
     */
    private String modelName;

    /**
     * 配置文件必须保持一层结构，不要进行多层结构的key
     * 参考如下结构
     * {
     *     “appName":"",
     *     "modelName":"",
     *     "serviceName":"",
     *     ”subDagCode“:""
     * }
     */
    private Map<String,Object> config = new HashMap<>();
    /**
     * 执行过程中的变量，重开始到结束就存在的变量，可以使用多层结构的key值
     * {
     *     "actionType":"manualSync"
     *      "models":{
     *          "modelId": ""
     *          "modelName": "",
     *          "tableName": "",
     *          "metaProperties": [{"name":"","dataType":"string"}],
     *          "properties": [""],
     *          "filter":[["","",""]]
     *      },
     *      "pages":{
     *          "pageSize": 10000,
     *          "totalRecords": 100,
     *          “totalPages“：1,
     *          "currentPage": 1,
     *          "offset": 0
     *      },
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          “dataFilePath“：""
     *          "current": "";
     *      },
     *     "backupFiles": {
     *         "avroFile":[""],
     *         "zipFile":"",
     *         "running":"1"
     *     }
     * }
     */
    private JSONObject variables = new JSONObject();

    /**
     * 执行过程中的数据（临时存储，完毕之后记得删除）
     */
    private List<Map<String, Object>> data = new ArrayList<>();


    public void mergeVariable(Map<String,Object> variables) {
        for(Map.Entry<String,Object> entry:variables.entrySet()) {
            mergeVariable(entry.getKey(),entry.getValue());
        }
    }


    public void mergeVariable(String key,Object value) {
        if(variables == null) {
            variables = new JSONObject();
        }
        //对key进行分解
        String[] keys = StringUtils.split(key, Constants.DOT);
        JSONObject jsonObject = variables;
        for(int i = 0;i < keys.length - 1;i++) {
            if(jsonObject.containsKey(keys[i])) {
                jsonObject = jsonObject.getJSONObject(keys[i]);
            } else {
                jsonObject.put(keys[i],new JSONObject());
                jsonObject = jsonObject.getJSONObject(keys[i]);
            }
        }
        jsonObject.put(keys[keys.length - 1],value);
    }

    public JSONObject getVariableJsonByKeys(String keys) {
        //对key按.进行分解，获取到keyJSONObject
        String[] keyArray = StringUtils.split(keys, Constants.DOT);
        JSONObject jsonObject = variables;
        for(int i = 0;i < keyArray.length;i++) {
            if(jsonObject.containsKey(keyArray[i])) {
                jsonObject = jsonObject.getJSONObject(keyArray[i]);
            } else {
                return new JSONObject();
            }
        }
        return jsonObject;
    }

    /**
     * 获取变量的json对象，如果不存在，则创建一个
     *
     * @param key 不带.的主键
     * @return 返回json对象
     */
    public JSONObject getJsonVariables(String key) {
        if(null == variables.getJSONObject(key)) {
            variables.put(key,new JSONObject());
        }
        return variables.getJSONObject(key);
    }


    /**
     * 配置文件必须保持一层
     * @param config 配置
     */
    public void mergerConfig(Map<String,Object> config) {
        if(MapUtils.isEmpty(this.config)) {
            this.config = new HashMap<>();
        }
        this.config.putAll(config);
    }

    public void mergerConfig(String key,Object value) {
        if(MapUtils.isEmpty(this.config)) {
            this.config = new HashMap<>();
        }
        this.config.put(key,value);
    }


    public String toString() {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("traceId",traceId);
        jsonObject.put("status",status);
        jsonObject.put("dataRule",dataRule);
        jsonObject.put("dataReceive",dataReceiver);
        jsonObject.put("dag", dagTemplate);
        jsonObject.put("appName",appName);
        jsonObject.put("modelName",modelName);
        jsonObject.put("config",config);
        jsonObject.put("variables",variables);
        return jsonObject.toJSONString();
    }
}
