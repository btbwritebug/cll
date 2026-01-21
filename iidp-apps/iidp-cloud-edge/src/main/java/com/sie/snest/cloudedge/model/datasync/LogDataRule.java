package com.sie.snest.cloudedge.model.datasync;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.cloudedge.dag.ExecutionContext;
import com.sie.snest.engine.constant.MetaConstant;
import com.sie.snest.engine.data.access.BussModelDataAccess;
import com.sie.snest.engine.data.access.ModelDataAccessFactory;
import com.sie.snest.engine.data.access.ModelTypeEnum;
import com.sie.snest.engine.db.relationdb.RelationDBAccessor;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.Options;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.DataType;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @Description
 * @Author kinven
 * @Date 2024/5/10 14:47
 */
@Model(name = "ops_log_data_rule",tableName = "ops_log_data_rule" ,type=Model.ModelType.Buss, displayName = "DAG日志记录",description = "DAG日志记录",isAutoLog = Bool.True)
public class LogDataRule extends BaseModel<LogDataRule> {
    @Property(displayName = "跟踪ID", dataType = DataType.STRING, length = 64)
    private String traceId;

    @Property(displayName = "运行图ID", dataType = DataType.STRING, length = 64)
    private String dagId;

    @Property(displayName = "任务ID", dataType = DataType.STRING, length = 64,store = false,computeMethod="genViewTaskId")
    private String viewTaskId;

    @Property(displayName = "规则编码", dataType = DataType.STRING, length = 64)
    private String ruleCode;

    @Property(displayName = "规则名称", dataType = DataType.STRING, length = 64)
    private String ruleName;
    @Property(displayName = "应用", dataType = DataType.STRING, length = 100)
    @Selection(method = "selectAppName")
    private String appName;

    @Property(displayName = "模型", dataType = DataType.STRING, length = 255)
    @Selection(method = "selectModelName")
    private String modelName;

    @Property(displayName = "接收端ID", dataType = DataType.STRING, length = 64)
    private String receiverId;

    @Property(displayName = "接收端", dataType = DataType.STRING, length = 100)
    @Selection(method = "selectReceiverName")
    private String receiverName;

    @Property(displayName = "执行时间", dataType = DataType.DATE_TIME ,dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    @Property(displayName = "结束时间", dataType = DataType.DATE_TIME ,dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    @Property(displayName = "执行耗时", dataType = DataType.LONG)
    private long duration;

    @Property(displayName = "执行总数", dataType = DataType.LONG)
    private long totalRecords;

    @Property(displayName = "同步方式", dataType = DataType.STRING, length = 50)
    @Selection(values = {
            @Option(label = "手工触发", value = "manualSync"),
            @Option(label = "定时同步", value = "scheduledSync"),
            @Option(label = "实时同步", value = "realTimeSync")
    })
    private String actionType;

    @Property(displayName = "执行结果", dataType = DataType.STRING, length = 50)
    @Selection(values = {
            @Option(label = "成功", value = "success"),
            @Option(label = "进行中", value = "running"),
            @Option(label = "失败", value = "failed")
    })
    private String status;

    @Property(displayName = "任务内容", dataType = DataType.STRING, length = 1000)
    private String taskContent;

    @Property(displayName = "执行日志", dataType = DataType.TEXT)
    private String message;

    public String getTraceId() {
        return this.getStr("traceId");
    }

    public void setTraceId(String traceId) {
        this.set("traceId",traceId);
    }

    public String getDagId() {
        return this.getStr("dagId");
    }

    public void setDagId(String dagId) {
        this.set("dagId",dagId);
    }
    public String getRuleCode() {
        return this.getStr("ruleCode");
    }
    public void setRuleCode(String ruleCode) {
        this.set("ruleCode",ruleCode);
    }
    public String getRuleName() {
        return this.getStr("ruleName");
    }
    public void setRuleName(String ruleName) {
        this.set("ruleName",ruleName);
    }
    public String getAppName() {
        return this.getStr("appName");
    }

    public void setAppName(String appName) {
        this.set("appName",appName);
    }

    public String getModelName() {
        return this.getStr("modelName");
    }

    public void setModelName(String modelName) {
        this.set("modelName",modelName);
    }

    public String getReceiverId() {
        return this.getStr("receiverId");
    }

    public void setReceiverId(String receiverId) {
        this.set("receiverId",receiverId);
    }

    public String getReceiverName() {
        return this.getStr("receiverName");
    }

    public void setReceiverName(String receiverName) {
        this.set("receiverName",receiverName);
    }

    public Date getStartTime() {
        return this.getDate("startTime");
    }

    public void setStartTime(Date startTime) {
        this.set("startTime",startTime);
    }

    public Date getEndTime() {
        return this.getDate("endTime");
    }

    public void setEndTime(Date endTime) {
        this.set("endTime",endTime);
    }

    public long getDuration() {
        return this.getLong("duration");
    }

    public void setDuration(long duration) {
        this.set("duration",duration);
    }

    public String getStatus() {
        return this.getStr("status");
    }
    public void setStatus(String status) {
        this.set("status",status);
    }

    public void setMessage(String message) {
        this.set("message",message);
    }

    public String getMessage() {
        return this.getStr("message");
    }


    public long getTotalRecords() {
        return this.getLong("totalRecords");
    }

    public void setTotalRecords(long totalRecords) {
        this.set("totalRecords",totalRecords);
    }

    public String getTaskContent() {
        return this.getStr("taskContent");
    }

    public void setTaskContent(String taskContent) {
        this.set("taskContent",taskContent);
    }

    public String getActionType() {
        return this.getStr("actionType");
    }

    public void setActionType(String actionType) {
        this.set("actionType",actionType);
    }

    public String getViewTaskId() {
        return getStr("viewTaskId");
    }

    public LogDataRule setViewTaskId(String viewTaskId) {
        this.set("viewTaskId", viewTaskId);
        return this;
    }

    @Override
    public List<LogDataRule> search(Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        if(StringUtils.isBlank(order)) {
            order = "startTime desc";
        }
        return super.search(filter, properties, limit, offset, order);
    }

    /**
     * 查看日志
     * @param id 日志ID
     * @return 日志详情
     */
    @MethodService(name = "showLog",description = "查看日志",auth = "search")
    public LogDataRule showLog(String id) {
        List<String> properties = Arrays.asList("id","traceId",
                "dagId",
                "viewTaskId",
                "ruleCode",
                "ruleName",
                "appName",
                "modelName",
                "receiverId",
                "receiverName",
                "startTime",
                "endTime",
                "duration",
                "totalRecords",
                "actionType",
                "status",
                "taskContent",
                "message");
        getMeta().addArgument(MetaConstant.USE_DISPLAY_FOR_MODEL, true);
        List<LogDataRule> list = super.search(Filter.equal("id",id), properties, 1, 0, null);
        if(CollectionUtils.isEmpty(list)) {
            return new LogDataRule();
        }
        //开始计算时长
        LogDataRule logDataRule = list.get(0);

        logDataRule.setViewTaskId(genViewTaskId(logDataRule));

        LocalDateTime startTime = logDataRule.getLocalDateTime("startTime");
        if(null == startTime) {
            return logDataRule;
        }
        LocalDateTime endTime = logDataRule.getLocalDateTime("endTime");
        if(null == endTime) {
            // 没有完成事件的记录
            endTime = LocalDateTime.now();
            Duration duration = Duration.between(startTime,endTime);
            logDataRule.setDuration(duration.toMillis()/1000);
        }
        return logDataRule;
    }



    @MethodService(name = "logDagRecord",description = "创建日志记录",auth = "create")
    public void logDagRecord(ExecutionContext context,String status, String message) {
        if(StringUtils.isEmpty(context.getTraceId())) {
            return;
        }
        Optional<LogDataRule> logDataRuleOptional = this.findByTraceId(context.getTraceId());
        if(logDataRuleOptional.isPresent()) {
            //更新日志操作
            this.updateRecord(logDataRuleOptional.get(),context,status,message);
        } else {
            this.createRecord(context,status,message);
        }
    }

    @MethodService(name = "pub_logDagRecord",description = "创建日志记录",auth = "create")
    public void pubLogDagRecord(ExecutionContext context,String status, String message) {
        logDagRecord(context,status,message);
    }

    @MethodService(name = "logNodeRecord",description = "创建节点日志记录",auth = "create")
    public void logNodeRecord(ExecutionContext context,String status, String message) {
        //暂时不支持
    }

    @MethodService(name = "pub_logNodeRecord",description = "创建节点日志记录",auth = "create")
    public void pubLogNodeRecord(ExecutionContext context,String status, String message) {
        logNodeRecord(context,status,message);
    }

    public void createRecord(ExecutionContext context,String status, String message) {
        LogDataRule logDataRule = new LogDataRule();
//        logDataRule.setId(context.getTraceId());
        logDataRule.setTraceId(context.getTraceId());
        if(null != context.getCurrentDag()) {
            logDataRule.setDagId(context.getCurrentDag().getString("topDagId"));
        }
        if(null != context.getDataRule()) {
            logDataRule.setRuleCode(context.getDataRule().getString("ruleCode"));
            logDataRule.setRuleName(context.getDataRule().getString("ruleName"));
        }
        if(null != context.getDataReceiver()) {
            logDataRule.setReceiverId(context.getDataReceiver().getString("id"));
            logDataRule.setReceiverName(context.getDataReceiver().getString("alias"));
        }
        logDataRule.setAppName(context.getAppName());
        logDataRule.setModelName(context.getModelName());
        logDataRule.setStartTime(new Date());
        logDataRule.setStatus(EnumLogStatus.running.name());
        logDataRule.setActionType(context.getVariables().getString("actionType"));
        if(StringUtils.isNotEmpty(message)) {
            logDataRule.setMessage(message);
        }
        logDataRule.create();
    }

    @MethodService(name = "updateRecord",description = "创建日志记录",auth = "update")
    public void updateRecord(LogDataRule logDataRule,ExecutionContext context, String status,String message) {
        if(logDataRule == null) {
            Optional<LogDataRule> logDataRuleOptional = this.findByTraceId(context.getTraceId());
            if(logDataRuleOptional.isPresent()) {
                logDataRule = logDataRuleOptional.get();
            }
        }
        if(logDataRule  == null ) {
            return ;
        }
        logDataRule.setStatus(status);
        if(StringUtils.equals(status, EnumLogStatus.failed.name())||StringUtils.equals(status, EnumLogStatus.success.name())) {
            logDataRule.setEndTime(new Date());
            //同时计算时长
            Duration duration = Duration.between(logDataRule.getLocalDateTime("startTime"),logDataRule.getLocalDateTime("endTime"));
            logDataRule.setDuration(duration.toMillis()/1000);
        }
        JSONObject pagesVariables = context.getJsonVariables("pages");
        Long totalRecords = Optional.ofNullable(pagesVariables.getLong("totalRecords")).orElse(0L);
        logDataRule.setTotalRecords(totalRecords);
        logDataRule.setTaskContent(String.format("下发%s模型%s条数据至%s接收端", context.getModelName(),totalRecords, logDataRule.getReceiverName()));
        if(StringUtils.equals(status, EnumLogStatus.failed.name()) && StringUtils.isNotBlank(message)) {
            logDataRule.setMessage(message);
        }
        logDataRule.update();
//        getMeta().get(this.getModelName()).browse(logDataRule.getId()).update(logDataRule);
    }

    @MethodService(name = "findByTraceId",description = "查找唯一的ID",auth = "search")
    public Optional<LogDataRule> findByTraceId(String traceId) {
        List<LogDataRule> list = this.search(Filter.equal("traceId",traceId), Collections.singletonList("*"),1,0,null);
        if(CollectionUtils.isEmpty(list)){
            return Optional.empty();
        }
        return Optional.of(list.get(0));
    }

    @MethodService(description = "应用下拉框")
    public List<Options> selectAppName(String value) {
        List<Options> options = new ArrayList<>();
        //用于表格值的回显(value)
        if (StringUtils.isNotEmpty(value)) {
            return Collections.singletonList(Options.of(value, value));
        }
        //执行SQL
        BussModelDataAccess bussModelDataAccess = (BussModelDataAccess) ModelDataAccessFactory.getDataAccess(ModelTypeEnum.Buss);
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        //执行sql
        dataAccessor.execute("SELECT app_name from ops_log_data_rule group by app_name");
        //获取执行结果
        List<Map<String, Object>> list = dataAccessor.fetchMapAll();
        if(CollectionUtils.isNotEmpty(list)) {
            return list.stream().map(item ->
                    Options.of(MapUtils.getString(item,"app_name"), MapUtils.getString(item,"app_name"))
            ).collect(Collectors.toList());
        }
        return options;
    }

    @MethodService(description = "模型下拉框")
    public List<Options> selectModelName(String value) {
        List<Options> options = new ArrayList<>();
        //用于表格值的回显(value)
        if (StringUtils.isNotEmpty(value)) {
            return Collections.singletonList(Options.of(value, value));
        }
        //执行SQL
        BussModelDataAccess bussModelDataAccess = (BussModelDataAccess) ModelDataAccessFactory.getDataAccess(ModelTypeEnum.Buss);
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        //执行sql
        dataAccessor.execute("SELECT model_name from ops_log_data_rule group by model_name");
        //获取执行结果
        List<Map<String, Object>> list = dataAccessor.fetchMapAll();
        if(CollectionUtils.isNotEmpty(list)) {
            return list.stream().map(item ->
                    Options.of(MapUtils.getString(item,"model_name"), MapUtils.getString(item,"model_name"))
            ).collect(Collectors.toList());
        }
        return options;
    }

    @MethodService(description = "接收端下拉框")
    public List<Options> selectReceiverName(String value) {
        List<Options> options = new ArrayList<>();
        //用于表格值的回显(value)
        if (StringUtils.isNotEmpty(value)) {
            return Collections.singletonList(Options.of(value, value));
        }
        //执行SQL
        BussModelDataAccess bussModelDataAccess = (BussModelDataAccess) ModelDataAccessFactory.getDataAccess(ModelTypeEnum.Buss);
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        //执行sql
        dataAccessor.execute("SELECT receiver_name from ops_log_data_rule group by receiver_name");
        //获取执行结果
        List<Map<String, Object>> list = dataAccessor.fetchMapAll();
        if(CollectionUtils.isNotEmpty(list)) {
            return list.stream().map(item ->
                    Options.of(MapUtils.getString(item,"receiver_name"), MapUtils.getString(item,"receiver_name"))
            ).collect(Collectors.toList());
        }
        return options;
    }

    @MethodService(description = "显示任务ID")
    public String genViewTaskId(Map<String, Object> valMap)  {
        Object modelNameObject =  valMap.get("modelName");
        String modelName = "";
        if(modelNameObject instanceof Options) {
            Options modelNameOption = (Options)valMap.get("modelName");
            modelName = modelNameOption.getlabel();
        } else {
            modelName = (String)modelNameObject;
        }
        Object receiverNameObject =  valMap.get("receiverName");
        String receiverName = "";
        if(receiverNameObject instanceof Options) {
            Options receiverNameOption = (Options) valMap.get("receiverName");
            receiverName = receiverNameOption.getlabel();
        } else {
            receiverName = (String)receiverNameObject;
        }
        String startTime = MapUtils.getString(valMap,"startTime");
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

        Date date = new Date();
        try {
            date = dateFormat.parse(startTime);
        } catch (ParseException e) {

        }
        return String.format("%s-%s-%s",modelName,receiverName,date.getTime());
    }


}
