package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.engine.exception.ValidationException;
import com.sie.snest.engine.utils.IdGenerator;
import org.apache.commons.collections.MapUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Description 解析器来解析用户输入的DAG描述文件，将其转换为内部数据结构。
 * {
 *   "nodes": [
 *     {
 *       "id": "node1",
 *       "code": "check",
 *       "name": "校验节点",
 *       "type": "model",
 *       "config": {
 *         "modelName": "ops_meta_model_vm"
 *         "serviceName": "checkModel"
 *       }
 *     },
 *     {
 *       "id": "node2",
 *       "name": "分页节点",
 *       "code": "page",
 *       "type": "model",
 *       "config": {
 *         "modelName": "ops_data_synchronizer"
 *         "serviceName": "page"
 *         "subDag": "loadDataDag"
 *       }
 *     }
 *   ],
 *   "edges": [
 *     {
 *       "source": "node1",
 *       "target": "node2"
 *     }
 *   ]
 * }
 * @Author kinven
 * @Date 2024/5/12 16:33
 */
public class DagParser {

    public DagGraph parseDag(String dag) {
        return parseDag(JSONObject.parseObject(dag));
    }

    public DagGraph parseDag(JSONObject dagTemplate) {
        Map<String,ExecutionNode> mappings = new HashMap<>();
        DagGraph dag = new DagGraph();
        dag.setId(dagTemplate.getString("id"));
        dag.setCode(dagTemplate.getString("code"));
        dag.setName(dagTemplate.getString("name"));
        dag.setDescription(dagTemplate.getString("description"));
        dag.setDagType(dagTemplate.getString("dagType"));
        dag.setStatus(dagTemplate.getString("status"));
        List<JSONObject> nodeList = dagTemplate.getJSONArray("nodes").toJavaList(JSONObject.class);
        //增加节点
        for (JSONObject node : nodeList) {
            ExecutionNode executionNode = new ExecutionNode();
            executionNode.setId(node.getString("id"));
            executionNode.setCode(node.getString("code"));
            executionNode.setName(node.getString("name"));
            executionNode.setType(node.getString("type"));
            executionNode.setConfig(node.getJSONObject("config"));
            dag.addVertex(executionNode);
            mappings.put(node.getString("id"), executionNode);
        }
        //增加边
        List<JSONObject> edgeList = dagTemplate.getJSONArray("edges").toJavaList(JSONObject.class);
        for (JSONObject edge : edgeList) {
            dag.addEdge(mappings.get(edge.getString("source")),mappings.get(edge.getString("target")));
        }
        return dag;
    }

    public void initDagFromContext(ExecutionContext context) {
        if (MapUtils.isEmpty(context.getDagTemplate())) {
            throw new ValidationException("dag in context is empty");
        }
        DagGraph dag = createDagFromTemplate(context.getDagTemplate()) ;
        context.setDagTemplate(dag.toJson());
    }

    public DagGraph createDagFromContext(ExecutionContext context) {
        if (MapUtils.isEmpty(context.getDagTemplate())) {
            throw new ValidationException("dag in context is empty");
        }
        DagGraph dag = createDagFromTemplate(context.getDagTemplate()) ;
        context.setDagTemplate(dag.toJson());
        return dag;
    }

    public DagGraph createDagFromTemplate(Map<String,Object> dagTemplate) {
        if (MapUtils.isEmpty(dagTemplate)) {
            throw new ValidationException("dagTemplate is empty");
        }
        Map<String,String> mappings = new HashMap<>();
        JSONObject jsonTemplate = new JSONObject(dagTemplate);
        //处理Id的事宜，给每一个dag的模版转换为新的Id
        String dagId = IdGenerator.nextId();
        jsonTemplate.put("id", dagId);
        //对每一个节点，也是对应的调整其ID，变成新的实例
        List<JSONObject> nodeList = jsonTemplate.getJSONArray("nodes").toJavaList(JSONObject.class);
        for (JSONObject node : nodeList) {
            String nodeId = IdGenerator.nextId();
            mappings.put(node.getString("id"), nodeId);
            node.put("id", nodeId);
        }
        //对每一个边，也是对应的调整其ID，变成新的实例
        List<JSONObject> edgeList = jsonTemplate.getJSONArray("edges").toJavaList(JSONObject.class);
        for (JSONObject edge : edgeList) {
            String sourceId = edge.getString("source");
            String targetId = edge.getString("target");
            edge.put("source", mappings.get(sourceId));
            edge.put("target", mappings.get(targetId));
        }
        return parseDag(jsonTemplate);
    }

}