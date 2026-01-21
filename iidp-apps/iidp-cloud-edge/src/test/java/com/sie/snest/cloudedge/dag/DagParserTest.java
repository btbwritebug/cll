package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.graph.DirectedAcyclicGraph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * @Description
 * @Author kinven
 * @Date 2024/5/11 14:26
 */
@Slf4j
class DagParserTest {

    private DagGraph dag;

    private DagParser dagParser = new DagParser();

    @BeforeEach
    public void createDag() {
        String json = "{\n" +
                "  \"id\": \"dag11\",\n" +
                "  \"code\": \"testDag\",\n" +
                "  \"name\": \"测试dag\",\n" +
                "  \"type\": \"custom\",\n" +
                "  \"nodes\": [\n" +
                "    {\n" +
                "      \"id\": \"node1\",\n" +
                "      \"code\": \"check\",\n" +
                "      \"name\": \"校验节点\",\n" +
                "      \"type\": \"model\",\n" +
                "      \"config\": {\n" +
                "        \"modelName\": \"ops_meta_model_vm\",\n" +
                "        \"serviceName\": \"checkModel\"\n" +
                "      }\n" +
                "    },\n" +
                "    {\n" +
                "      \"id\": \"node2\",\n" +
                "      \"name\": \"分页节点\",\n" +
                "      \"code\": \"page\",\n" +
                "      \"type\": \"model\",\n" +
                "      \"config\": {\n" +
                "        \"modelName\": \"ops_data_synchronizer\",\n" +
                "        \"serviceName\": \"page\",\n" +
                "        \"subDag\": \"loadDataDag\"\n" +
                "      }\n" +
                "    }\n" +
                "  ],\n" +
                "  \"edges\": [\n" +
                "    {\n" +
                "      \"source\": \"node1\",\n" +
                "      \"target\": \"node2\"\n" +
                "    }\n" +
                "  ]\n" +
                "}";
        JSONObject jsonObject = JSONObject.parseObject(json);
        dag = dagParser.createDagFromTemplate(jsonObject);
    }
    @Test
    void dagParser2() {
        //测试中使用JSON字符串完成，实际中是DagTemplate中序列化为对应的值。
        String json = "{\n" +
                "  \"nodes\": [\n" +
                "    {\n" +
                "      \"id\": \"node1\",\n" +
                "      \"code\": \"check\",\n" +
                "      \"name\": \"校验节点\",\n" +
                "      \"type\": \"default\",\n" +
                "      \"config\": {\n" +
                "        \"prop1\": \"value1\"\n" +
                "      }\n" +
                "    },\n" +
                "    {\n" +
                "      \"id\": \"node2\",\n" +
                "      \"name\": \"分页节点\",\n" +
                "      \"code\": \"page\",\n" +
                "      \"type\": \"default\",\n" +
                "      \"config\": {\n" +
                "        \"prop2\": \"value2\"\n" +
                "      }\n" +
                "    }\n" +
                "  ],\n" +
                "  \"edges\": [\n" +
                "    {\n" +
                "      \"source\": \"node1\",\n" +
                "      \"target\": \"node2\"\n" +
                "    }\n" +
                "  ]\n" +
                "}";
        JSONObject jsonObject = JSONObject.parseObject(json);
        DirectedAcyclicGraph<ExecutionNode,ExecutionEdge> dag2 = dagParser.parseDag(jsonObject);
        log.info("dag:{}",dag2);
    }

    @Test
    void dagToJson() {
        log.info("json:{}",dag.toJson().toJSONString());
    }
}