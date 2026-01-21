package com.sie.snest.cloudedge.model.dag;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.cloudedge.dag.DagEngine;
import com.sie.snest.cloudedge.dag.ExecutionContext;
import com.sie.snest.cloudedge.dag.ExecutionNode;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.IdGenerator;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.DataType;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static com.sie.snest.cloudedge.dag.DagConstants.*;

/**
 * @Description
 * @Author kinven
 * @Date 2024/5/10 14:04
 */
@Model(name = "dag_execution_node",tableName = "dag_execution_node" ,type=Model.ModelType.Buss, displayName = "节点运行记录",description = "节点运行记录",isAutoLog = Bool.True)
public class DagExecutionNode extends BaseModel<DagExecutionNode>{

    private static final Logger log = LoggerFactory.getLogger(DagExecutionNode.class);

    /**
     * 运行实例
     */
    @Property(displayName = "运行实例dagId", dataType = DataType.STRING, length = 100)
    private String dagId;

    @Property(displayName = "DAG编码", dataType = DataType.STRING, length = 100)
    private String dagCode;

    /**
     * 跨越多层的Dag调用，默认为自己的dagId
     */
    @Property(displayName = "顶层DagId", dataType = DataType.STRING, length = 100)
    private String topDagId;

    @Property(displayName = "顶层DagCode", dataType = DataType.STRING, length = 100)
    private String topDagCode;

    @Property(displayName = "节点Id", dataType = DataType.STRING, length = 100)
    private String nodeId;

    @Property(displayName = "节点编码", dataType = DataType.STRING, length = 100)
    private String nodeCode;

    @Property(displayName = "节点名称", dataType = DataType.STRING, length = 100)
    private String nodeName;

    @Property(displayName = "节点类型", dataType = DataType.STRING, length = 50)
    private String nodeType;

    @Property(displayName = "开始时间", dataType = DataType.DATE_TIME,dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    @Property(displayName = "结束时间", dataType = DataType.DATE_TIME,dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    @Property(displayName = "持续时间", dataType = DataType.LONG)
    private Long duration;

    @Property(displayName = "优先级", dataType = DataType.INTEGER,defaultValue = "0")
    private Integer priority;

    @Property(displayName = "截止日期", dataType = DataType.DATE_TIME, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date dueDate;

    /**
     * 应用的名称
     */
    @Property(displayName = "应用的名称",dataType = DataType.STRING)
    private String appName;

    @Property(displayName = "状态", dataType = DataType.STRING, length = 20)
    private String status;

    @Property(displayName = "消息体", dataType = DataType.TEXT)
    private String message;

    /**
     * 模型的名称
     */
    @Property(displayName = "模型的名称",dataType = DataType.STRING)
    private String modelName;

    @Property(displayName = "配置",dataType = DataType.TEXT)
    private String config;

    /**
     * 跟踪的ID
     */
    @Property(displayName = "跟踪的ID",dataType = DataType.TEXT)
    private String traceId;


    /**
     * 数据规则,产生的内容为dataRule的内容
     */
    @Property(displayName = "数据规则",dataType = DataType.TEXT)
    private String dataRule;

    /**
     * 数据接收端，这里智能是单个接收端
     */
    @Property(displayName = "数据接收端",dataType = DataType.TEXT)
    private String dataReceiver;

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
    @Property(displayName = "dag模版",dataType = DataType.TEXT)
    private String dagTemplate;

    /**
     * 运行时的dag
     */
    @Property(displayName = "当前执行",dataType = DataType.TEXT)
    private String currentDag;

    /**
     * 运行时的节点
     */
    @Property(displayName = "运行时的节点",dataType = DataType.TEXT)
    private String currentNode;


    /**
     * 执行过程中的变量
     */
    @Property(displayName = "执行过程中的变量",dataType = DataType.TEXT)
    private String variables;


    @MethodService(name = "createRecord",description = "创建记录",auth = "create")
    public void createRecord(ExecutionNode node, ExecutionContext context, String status) {
        //当前运行的子实例
        if(!Optional.ofNullable(context.getCurrentNode()).isPresent()) {
            ExecutionNode.initCurrentNode(node,context);
        }
        createExecutionRecord(context,status);
    }

    @MethodService(name = "pub_createRecord",description = "创建记录(代理）",auth = "create")
    public void pubCreateRecord(ExecutionContext context, String status) {
        //当前运行的子实例
        createExecutionRecord(context,status);
    }

    public void createExecutionRecord(ExecutionContext context, String status) {
        //当前运行的子实例
        JSONObject dag = Optional.ofNullable(context.getCurrentDag()).orElse(new JSONObject());
        if(StringUtils.isBlank(context.getTraceId())) {
            context.setTraceId(IdGenerator.nextId());
        }
        JSONObject node = Optional.ofNullable(context.getCurrentNode()).orElse(new JSONObject());
        Optional<DagExecutionNode> optional = findById(node.getString("recordId"));
        if(!optional.isPresent()) {
            DagExecutionNode value = new DagExecutionNode();
            value.set("dagId", dag.getString("id"));
            value.set("dagCode", dag.getString("code"));
            value.set("topDagId", dag.getString("topDagId"));
            value.set("topDagCode", dag.getString("topDagCode"));
            value.set("nodeId",node.getString("id"));
            value.set("nodeCode", node.getString("code"));
            value.set("nodeName", node.getString("name"));
            value.set("nodeType", node.getString("type"));
            value.set("startTime", new Date());
            value.set("duration", 0L);
            value.set("priority", 0);
            value.set("status", status);
            //以下是context的内容，分开存储，这样字段的压力变小
            value.set("config", JSONObject.toJSONString(context.getConfig()));
            value.set("traceId", JSONObject.toJSONString(context.getTraceId()));
            value.set("dataRule", JSONObject.toJSONString(context.getDataRule()));
            value.set("dataReceiver", JSONObject.toJSONString(context.getDataReceiver()));
            value.set("dagTemplate", JSONObject.toJSONString(context.getDagTemplate()));
            value.set("currentDag", JSONObject.toJSONString(context.getCurrentDag()));
            value.set("currentNode", JSONObject.toJSONString(context.getCurrentNode()));
            value.set("variables", JSONObject.toJSONString(context.getVariables()));
            DagExecutionNode savedValue = value.create();
            node.put("recordId",savedValue.getId());
        }
    }

    @MethodService(name = "updateRecord",description = "更新记录",auth = "update")
    public void updateRecord(ExecutionNode node,ExecutionContext context,String status,String message) {
        //当前运行的主实例
        if(!Optional.ofNullable(context.getCurrentNode()).isPresent()) {
            ExecutionNode.initCurrentNode(node,context);
        }
        updateExecutionRecord(context,status,message);
    }

    @MethodService(name = "pub_updateRecord",description = "更新记录(代理）",auth = "update")
    public void pubUpdateRecord(ExecutionContext context,String status,String message) {
        //当前运行的主实例
        updateExecutionRecord(context,status,message);
    }

    @MethodService(name = "pub_remoteSchedule",description = "引擎调度转移(代理）",auth = "update")
    public ExecutionContext pubRemoteSchedule(ExecutionContext context) {
        //当前运行的主实例
        log.debug("remote call localSchedule ......");
        getMeta().get(getModelName()).callAsync("localSchedule",context);
        return context;
    }

    @MethodService(name = "localSchedule",description = "引擎调度转移",auth = "update")
    public void localSchedule(ExecutionContext context) {
        log.debug("context {}",context.toString());
        String callbackAddressName = Optional.ofNullable(context.getVariables()).map(item -> item.getString("callbackAddressName")).orElse("");
        String type = "model";
        if(StringUtils.isNotBlank(callbackAddressName)) {
            type = "proxy";
        }
        context.mergerConfig(LOG_DAG_NODE_TYPE,type);
        context.mergerConfig(LOG_DAG_CALLBACK_ADDRESS_NAME,callbackAddressName);
        context.mergerConfig(EXECUTION_RECORD_NODE_TYPE,type);
        context.mergerConfig(EXECUTION_RECORD_CALLBACK_ADDRESS_NAME,callbackAddressName);
        String dagCode = Optional.ofNullable(context.getCurrentDag()).map(item -> item.getString("code")).orElse("");
        String currentNodeId = Optional.ofNullable(context.getCurrentNode()).map(item -> item.getString("id")).orElse("");
        DagEngine.me().getDagScheduler().schedule(dagCode,context,currentNodeId,true);
    }

    public void updateExecutionRecord(ExecutionContext context,String status,String message) {
        JSONObject node = Optional.ofNullable(context.getCurrentNode()).orElse(new JSONObject());
        Optional<DagExecutionNode> optional = findById(node.getString("recordId"));
        if(optional.isPresent()) {
            DagExecutionNode value = optional.get();
            if(!StringUtils.equals(status, EnumLogStatus.running.name())) { //非运行中的状态都要给出该值
                value.set("endTime", new Date());
                value.set("message", message);
                // 计算时长
                Duration duration = Duration.between(optional.get().getLocalDateTime("startTime"), LocalDateTime.now());
                //单位是秒
                value.set("duration", duration.toMillis()/1000);
            }
            value.set("status", status);
            value.update();
        }
    }

    public Optional<DagExecutionNode> findById(String id) {
        if(StringUtils.isNotBlank(id)) {
            List<DagExecutionNode> list = search(Filter.equal("id",id), Collections.singletonList("*"),1,0,null);
            if(CollectionUtils.isNotEmpty(list)) {
                return Optional.of(list.get(0));
            }
        }
        return Optional.empty();
    }

}
