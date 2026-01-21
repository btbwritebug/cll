package com.sie.snest.cloudedge.model.datasync;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.dag.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

/**
 * @Description 全量备份过程的中的各个方法测试，请使用引擎进行测试
 * @Author kinven
 * @Date 2024/5/14 8:45
 */
@Slf4j
class DataSynchronizerTest {

    private static final String DEFAULT_MODEL_NAME = "ops_data_synchronizer";
    private DagParser dagParser ;
    private DagScheduler dagScheduler;

    private ExecutionContext context;

    @BeforeEach
    public void setUp() {
        dagParser = DagEngine.me().getDagParser();
        dagScheduler = DagEngine.me().getDagScheduler();
        context = DagEngine.me().createContext();
        context.setAppName("iidp-cloud-edge-demo-a");
        context.setModelName("demo_order");
        JSONObject rule = new JSONObject();

        // 填充字段值
        rule.put("id", "rule001");
        rule.put("rule_name", "规则1");
        rule.put("rule_description", "这是一个测试规则");
        rule.put("rule_code", "RC_001");
        rule.put("receivers", "[\"user1@example.com\", \"user2@example.com\"]");
        rule.put("is_enable", "true");
        rule.put("manual_sync", "Y");
        rule.put("scheduled_sync", "N");
        rule.put("real_time_sync", "Y");
        rule.put("distribution_range", "所有");
        rule.put("issue_method", "邮件");
        rule.put("sync_field", "");
        rule.put("scope", "生产环境");
        rule.put("limited", "2023-01-01 00:00:00");
        rule.put("start_time", "2022-12-01 00:00:00");
        rule.put("end_time", "2023-01-31 23:59:59");
        rule.put("receiver_strategy", "轮询");
        rule.put("conflict_resolution", "保留最新");
        rule.put("exception_handling", "记录日志并重试");
        rule.put("backup_setting", "每天凌晨0点备份");
        rule.put("retry_times", 3);
        rule.put("retry_interval", 60); // 单位为秒
        rule.put("version", 1);
        rule.put("audit_config", "只允许管理员查看");
        rule.put("model_ids", "[{'id': 'model001', 'name': '模型1'}, {'id': 'model002', 'name': '模型2'}]");
        context.setDataRule(rule);
        JSONObject receiver = new JSONObject();
        // 填充字段值
        receiver.put("id", "receiver001");
        receiver.put("name", "接收者1");
        receiver.put("alias", "接收者A");
        receiver.put("type", "cloud");
        receiver.put("application_id", "app001");
        receiver.put("address", "user1@example.com");
        receiver.put("myAddress", "user1@example.com");
        context.setDataReceiver(receiver);
    }

    private JSONObject singleDagTemplate(String name,String modelName,String serviceName) {
        JSONObject jsonObject = new JSONObject();

        // 填充 JSON 数据
        jsonObject.put("id", "singleNode01");
        jsonObject.put("name", "单个节点Dag");
        jsonObject.put("description", "单个节点Dag测试DAG");
        jsonObject.put("dagType", "auto");

        // 创建 nodes 数组
        JSONArray nodesArray = new JSONArray();
        JSONObject node1 = new JSONObject();
        node1.put("id", "node1");
        node1.put("code", serviceName);
        node1.put("name", name);
        node1.put("description", "");
        node1.put("type", "model");
        JSONObject configNode1 = new JSONObject();
        configNode1.put("modelName", modelName);
        configNode1.put("serviceName", serviceName);
        node1.put("config", configNode1);
        nodesArray.add(node1);
        jsonObject.put("nodes", nodesArray);
        jsonObject.put("edges", new JSONArray());
        return jsonObject;
    }

    private JSONObject subDagTemplate(String name,String modelName,String serviceName,String subDagCode) {
        JSONObject jsonObject = new JSONObject();

        // 填充 JSON 数据
        jsonObject.put("id", "subDagNode01");
        jsonObject.put("name", "子Dag节点");
        jsonObject.put("description", "子图Dag测试DAG");
        jsonObject.put("dagType", "auto");

        // 创建 nodes 数组
        JSONArray nodesArray = new JSONArray();
        JSONObject node1 = new JSONObject();
        node1.put("id", "node1");
        node1.put("code", serviceName);
        node1.put("name", name);
        node1.put("description", "");
        node1.put("type", "model");
        JSONObject configNode1 = new JSONObject();
        configNode1.put("modelName", modelName);
        configNode1.put("serviceName", serviceName);
        configNode1.put("subDagCode", "backUpAll");
        node1.put("config", configNode1);
        nodesArray.add(node1);
        jsonObject.put("nodes", nodesArray);
        jsonObject.put("edges", new JSONArray());
        return jsonObject;
    }
    @Test
    void checkModel() {
        JSONObject dagTemplate = singleDagTemplate("校验任务",DEFAULT_MODEL_NAME,"checkModel");
        context.setDagTemplate(dagTemplate);
        context.setDataRule(new JSONObject());
        context.setDataReceiver(new JSONObject());
        //给context的赋值
        DagGraph dag = dagParser.createDagFromTemplate(dagTemplate);
        dagScheduler.schedule(dag,context);
        //执行结果后取人结果值

    }

    @Test
    void countPage() {
        JSONObject dagTemplate  = singleDagTemplate("计算页数",DEFAULT_MODEL_NAME,"countPage");
        context.setDagTemplate(dagTemplate);
        context.setCurrentDag(dagTemplate);
        //给context的变量和配置赋值，影响其测试结果和用例
        DagGraph dag = dagParser.createDagFromTemplate(dagTemplate);
        dagScheduler.schedule(dag,context);
        //执行结果后取人结果值
    }

    @Test
    void exportAvroByPage() {
        JSONObject dagTemplate  = singleDagTemplate("按页导出Avro文件",DEFAULT_MODEL_NAME,"exportAvroByPage");
        context.setDagTemplate(dagTemplate);
        context.setCurrentDag(dagTemplate);
        //给context的变量和配置赋值，影响其测试结果和用例
        context.mergeVariable("pages.totalRecord",99);
        context.mergeVariable("pages.totalPage",5);
        context.mergeVariable("pages.pageSize",20);
        context.mergeVariable("pages.currentPage",1);
        context.mergeVariable("pages.offset",0);
        DagGraph dag = dagParser.createDagFromTemplate(dagTemplate);
        dagScheduler.schedule(dag,context);
        //输出校验
        //context.mergeVariable("avro.files", Arrays.asList("1.avro","2.avro"));
        JSONObject jsonObject = context.getJsonVariables("avro");
        log.info("avro.files:{}",jsonObject.getJSONArray("files"));

    }

    @Test
    void zipAvro() {
        JSONObject dagTemplate  = singleDagTemplate("压缩avro文件",DEFAULT_MODEL_NAME,"zipAvro");
        context.setDagTemplate(dagTemplate);
        context.setCurrentDag(dagTemplate);
        //给context的变量和配置赋值，影响其测试结果和用例
        context.mergeVariable("avro.files", Arrays.asList("1.avro","2.avro"));
        context.mergeVariable("avro.zipFile","1.zip");
        context.mergeVariable("avro.zipMd5","");
        DagGraph dag = dagParser.createDagFromTemplate(dagTemplate);
        dagScheduler.schedule(dag,context);
    }
}