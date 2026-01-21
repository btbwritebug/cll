package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONObject;
import org.jgrapht.graph.DirectedAcyclicGraph;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * @Description Dag图模型，可以用DagTemplate序列换后转换到这里，
 * DagTemplate是一个数据库模型，可以通过DagParser解析其转换为这个对象
 * @Author kinven
 * @Date 2024/5/12 16:45
 */
public class DagGraph extends DirectedAcyclicGraph<ExecutionNode,ExecutionEdge> implements Serializable {

    private String id;
    //对应出来模版编码
    private String code;

    private String name;

    private String description;

    private Map<String,Object> config;

    private String dagType;

    private String status;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Map<String, Object> getConfig() {
        if(null == config) {
            config = new HashMap<>();
        }
        return config;
    }

    public void setConfig(Map<String, Object> config) {
        this.config = config;
    }

    public String getDagType() {
        return dagType;
    }

    public void setDagType(String dagType) {
        this.dagType = dagType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public DagGraph() {
        super(ExecutionEdge.class);
    }

    public DagGraph(Class<? extends ExecutionEdge> edgeClass) {
        super(edgeClass);
    }

    public DagGraph(Supplier<ExecutionNode> vertexSupplier, Supplier<ExecutionEdge> edgeSupplier, boolean weighted) {
        super(vertexSupplier, edgeSupplier, weighted);
    }

    public DagGraph(Supplier<ExecutionNode> vertexSupplier, Supplier<ExecutionEdge> edgeSupplier, boolean weighted, boolean allowMultipleEdges) {
        super(vertexSupplier, edgeSupplier, weighted, allowMultipleEdges);
    }

    protected DagGraph(Supplier<ExecutionNode> vertexSupplier, Supplier<ExecutionEdge> edgeSupplier, VisitedStrategyFactory visitedStrategyFactory, TopoOrderMap<ExecutionNode> topoOrderMap, boolean weighted) {
        super(vertexSupplier, edgeSupplier, visitedStrategyFactory, topoOrderMap, weighted);
    }

    protected DagGraph(Supplier<ExecutionNode> vertexSupplier, Supplier<ExecutionEdge> edgeSupplier, VisitedStrategyFactory visitedStrategyFactory, TopoOrderMap<ExecutionNode> topoOrderMap, boolean weighted, boolean allowMultipleEdges) {
        super(vertexSupplier, edgeSupplier, visitedStrategyFactory, topoOrderMap, weighted, allowMultipleEdges);
    }

    public JSONObject toJson() {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("id", this.getId());
        jsonObject.put("code", this.getCode());
        jsonObject.put("name", this.getName());
        jsonObject.put("description", this.getDescription());
        jsonObject.put("dagType", this.getDagType());
        jsonObject.put("status", this.getStatus());
        List<ExecutionNode> nodeList = new ArrayList<>(this.vertexSet());
        List<ExecutionEdge> edgeList = new ArrayList<>(this.edgeSet());
        jsonObject.put("nodes", nodeList);
        jsonObject.put("edges", edgeList.stream().map(edge -> {
            JSONObject edgeJson = new JSONObject();
            edge.getSource();
            edgeJson.put("source", ((ExecutionNode)edge.getSource()).getId());
            edgeJson.put("target", ((ExecutionNode)edge.getTarget()).getId());
            return edgeJson;
        }).collect(Collectors.toSet()));
        return jsonObject;
    }

}
