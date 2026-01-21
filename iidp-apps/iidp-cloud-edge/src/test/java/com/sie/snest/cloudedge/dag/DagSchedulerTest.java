package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sie.snest.extension.IidpEngineExtension;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * @Description 测试安排模型，全程均使用DagEngine进行场景的构建
 * @Author kinven
 * @Date 2024/5/13 0:06
 */
@Slf4j
@ExtendWith(IidpEngineExtension.class)
class DagSchedulerTest {

    private DagGraph dag;
    private ExecutionContext context;

    @BeforeEach
    void setUp() {
    }

    public JSONObject initSubDag() {
        //首先通过json定义出来一个Dag图
        JSONObject jsonObject = new JSONObject();

        // 填充 JSON 数据
        jsonObject.put("id", "test001");
        jsonObject.put("name", "测试DAG");
        jsonObject.put("description", "测试DAG");
        jsonObject.put("dagType", "auto");

        // 创建 nodes 数组
        JSONArray nodesArray = new JSONArray();
        JSONObject node1 = new JSONObject();
        node1.put("id", "node1");
        node1.put("code", "checkModel");
        node1.put("name", "校验任务");
        node1.put("description", "校验模型");
        node1.put("type", "model");
        JSONObject configNode1 = new JSONObject();
        configNode1.put("modelName", "ops_data_synchronizer");
        configNode1.put("serviceName", "checkModel");
        node1.put("config", configNode1);
        nodesArray.add(node1);

        JSONObject node2 = new JSONObject();
        node2.put("id", "node2");
        node2.put("name", "分页任务");
        node2.put("description", "分页模型");
        node2.put("type", "model");
        configNode1 = new JSONObject();
        configNode1.put("modelName", "ops_data_synchronizer");
        configNode1.put("serviceName", "countPage");
        configNode1.put("subDagCode", "exportDag01");
        node2.put("config", configNode1);
        nodesArray.add(node2);

        jsonObject.put("nodes", nodesArray);

        // 创建 edges 数组
        JSONArray edgesArray = new JSONArray();
        JSONObject edge1 = new JSONObject();
        edge1.put("source", "node1");
        edge1.put("target", "node2");
        edgesArray.add(edge1);
        jsonObject.put("edges", edgesArray);

        // 创建 subDags 数组
        JSONArray subDagsArray = new JSONArray();
        JSONObject subDag1 = new JSONObject();
        subDag1.put("id", "exportDag01");
        subDag1.put("name", "导出数据");
        subDag1.put("description", "导出数据");
        subDag1.put("dagType", "auto");

        JSONObject node11 = new JSONObject();
        node11.put("id", "node11");
        node11.put("code", "searchByPage");
        node11.put("name", "分页导出");
        node11.put("description", "分页导出");
        node11.put("type", "model");
        configNode1 = new JSONObject();
        configNode1.put("modelName", "ops_data_synchronizer");
        configNode1.put("serviceName", "exportAvroByPage");
        node11.put("config", configNode1);
        subDagsArray.add(subDag1);
        JSONArray nodesArray10 = new JSONArray();
        JSONObject node12 = new JSONObject();
        node12.put("id", "node12");
        node12.put("name", "压缩Avro");
        node12.put("description", "压缩Avro模型");
        node12.put("type", "model");
        configNode1 = new JSONObject();
        configNode1.put("modelName", "ops_data_synchronizer");
        configNode1.put("serviceName", "zipAvro");
        node12.put("config", configNode1);
        nodesArray10.add(node12);
        subDag1.put("nodes", nodesArray10);
        subDag1.put("edges", new JSONArray());
        jsonObject.put("subDags", subDagsArray);
        return jsonObject;
    }

    public JSONObject initSimple() {
        //首先通过json定义出来一个Dag图
        JSONObject jsonObject = new JSONObject();

        // 填充 JSON 数据
        jsonObject.put("id", "singleNode01");
        jsonObject.put("name", "单个节点Dag");
        jsonObject.put("description", "测试DAG");
        jsonObject.put("dagType", "auto");

        // 创建 nodes 数组
        JSONArray nodesArray = new JSONArray();
        JSONObject node1 = new JSONObject();
        node1.put("id", "node1");
        node1.put("code", "checkModel");
        node1.put("name", "校验任务");
        node1.put("description", "校验模型");
        node1.put("type", "model");
        JSONObject configNode1 = new JSONObject();
        configNode1.put("modelName", "ops_data_synchronizer");
        configNode1.put("serviceName", "checkModel");
        node1.put("config", configNode1);
        nodesArray.add(node1);
        jsonObject.put("nodes", nodesArray);
        jsonObject.put("edges", new JSONArray());
        return jsonObject;

    }


    @Test
    void testScheduleSingleNode() {
        JSONObject dagTemplae = initSimple();
        //更改引擎的配置
        dag = DagEngine.me().getDagParser().createDagFromTemplate(dagTemplae);
        context = new ExecutionContext();
        context.setDagTemplate(dag.toJson());
        DagEngine.me().getDagScheduler().schedule(dag,context);
    }

    @Test
    void testScheduleSubDag() {
        //首先通过json定义出来一个Dag图，其中config配置中含有子图
        JSONObject dagTemplae = initSubDag();
        dag = DagEngine.me().getDagParser().createDagFromTemplate(dagTemplae);
        //然后初始化上下文
        context = new ExecutionContext();
        context.setDagTemplate(dag.toJson());
        DagEngine.me().getDagScheduler().schedule(dag,context);
    }

    @Test
    void testScheduleD() {
    }

    @Test
    void validate() {
    }
}