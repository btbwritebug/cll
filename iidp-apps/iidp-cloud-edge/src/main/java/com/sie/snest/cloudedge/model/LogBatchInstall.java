package com.sie.snest.cloudedge.model;

import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.data.service.BaseService;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * @Description 安装记录
 * @Author kinven
 * @Date 2024/3/8 9:24
 */
@Model(name = "ops_log_batch_install", tableName = "ops_log_batch_install" ,type  = Model.ModelType.Buss, displayName = "批量安装记录",description = "批量安装记录" ,isAutoLog = Bool.True)
public class LogBatchInstall extends BaseModel<LogBatchInstall>{

    private static final Logger log = LoggerFactory.getLogger(LogBatchInstall.class);

    /**
     * 边端详情
     */
    @Property(displayName = "边端")
    private String projectName;

    @Property(displayName = "边端别名")
    private String edgeAlias;

    @Property(displayName = "边端注册ID")
    private String applicationId;

    @Property(displayName = "应用")
    private String appName;
    @Property(displayName = "版本详情")
    private String appVersion;
    @Property(displayName = "安装状态")
    @Selection(values = {
            @Option(label = "安装中", value = "installing"),
            @Option(label = "安装成功", value = "installed"),
            @Option(label = "更新中", value = "updating"),
            @Option(label = "更新成功", value = "updated"),
            @Option(label = "安装失败", value = "failed"),
    })
    private String status;
    @Property(displayName = "动作类型")
    @Selection(values = {
            @Option(label = "安装", value = "install"),
            @Option(label = "更新", value = "update"),
            @Option(label = "卸载", value = "uninstall")
    })
    private String actionType;

    /**
     * 跟踪ID，目前使用顶级的父ID，不能为空
     */
    @Property(displayName = "跟踪ID")
    private String traceId;

    @Property(displayName = "失败消息")
    private String errorMsg;

    @Property(displayName = "安装详情")
    private String detailMsg;

    public String getAppName() {
        return this.getStr("appName");
    }

    public void setAppName(String appName) {
        this.set("appName", appName);
    }

    public String getProjectName() {
        return this.getStr("projectName");
    }

    public void setProjectName(String projectName) {
        this.set("projectName", projectName);
    }

    public String getApplicationId() {
        return this.getStr("applicationId");
    }

    public void setApplicationId(String applicationId) {
        this.set("applicationId", applicationId);
    }

    public String getAppVersion() {
        return this.getStr("appVersion");
    }

    public void setAppVersion(String appVersion) {
        this.set("appVersion", appVersion);
    }

    public String getStatus() {
        return this.getStr("status");
    }

    public void setStatus(String status) {
        this.set("status", status);
    }

    public String getActionType() {
        return this.getStr("actionType");
    }

    public void setActionType(String actionType) {
        this.set("actionType", actionType);
    }

    public String getTraceId() {
        return this.getStr("traceId");
    }

    public void setTraceId(String traceId) {
        this.set("traceId", traceId);
    }

    public String getErrorMsg() {
        return this.getStr("errorMsg");
    }

    public void setErrorMsg(String errorMsg) {
        this.set("errorMsg", errorMsg);
    }

    public String getDetailMsg() {
        return this.getStr("detailMsg");
    }

    public void setDetailMsg(String detailMsg) {
        this.set("detailMsg", detailMsg);
    }

    @MethodService(name = "search", description = "查询", auth="search" )
    public List<LogBatchInstall> search(RecordSet rs,
                                        @BaseService.Spec(doc = "过滤器") Filter filter,
                                        @BaseService.Spec(doc = "多个属性") List<String> properties,
                                        @BaseService.Spec(doc = "limit") Integer limit,
                                        @BaseService.Spec(doc = "offset") Integer offset,
                                        @BaseService.Spec(doc = "order") String order) {
        //获取边端请求
        String applicationId = rs.getMeta().getArgumentStr("applicationId",null);
        Filter batchFilter = filter;
        if(StringUtils.isNotBlank(applicationId)) {
            batchFilter = Filter.AND(filter,Filter.equal("applicationId",applicationId));
        }
        if(StringUtils.isEmpty(order)) {
            order = "create_date desc";
        }
        return super.search(batchFilter, properties, limit, offset, order);
    }

    @MethodService(name = "count", description = "统计", auth="search" )
    public long count(RecordSet rs,@BaseService.Spec(doc = "过滤器") Filter filter) {
        //获取边端请求
        String applicationId = rs.getMeta().getArgumentStr("applicationId",null);
        Filter batchFilter = filter;
        if(StringUtils.isNotBlank(applicationId)) {
            batchFilter = Filter.AND(filter,Filter.equal("applicationId",applicationId));
        }
        return super.count(batchFilter);
    }

    /**
     * 通过traceId查找指定的记录，并同步边端的状态。
     * @param rs 记录参数
     * @param filter 过滤条件
     * @param properties 属性
     * @param limit 限制
     * @param offset 偏移
     * @param order 排序
     * @return 边端安装记录。
     */
    @MethodService(name = "edgeSearch", description = "查询边端安装详情", auth = "search")
    public List<LogEdgeInstall> edgeSearch(RecordSet rs,
                                           @BaseService.Spec(doc = "过滤器") Filter filter,
                                           @BaseService.Spec(doc = "多个属性") List<String> properties,
                                           @BaseService.Spec(doc = "limit") Integer limit,
                                           @BaseService.Spec(doc = "offset") Integer offset,
                                           @BaseService.Spec(doc = "order") String order) {
        Object traceIdParams = filter.getParameter("traceId");
        if(Objects.isNull(traceIdParams)) {
            throw new IllegalArgumentException("安装跟踪ID不能为空");
        }
        String traceId = String.valueOf(traceIdParams);
        List<LogBatchInstall> seachList = super.search(Filter.equal("id",traceId),Collections.singletonList("*"),1,0,"create_date desc");
        if(CollectionUtils.isEmpty(seachList)) {
            throw new IllegalArgumentException("批量安装记录不存在");
        }
        //查询所有边端的所有记录
        LogEdgeInstall edgeLogInstance = new LogEdgeInstall();
        List<LogEdgeInstall> edgeLogList = edgeLogInstance.search(filter, properties, limit, offset, order);
        //同步边端状态
        LogBatchInstall logBatchInstall = seachList.get(0);
        if(isRunningStatus(logBatchInstall.getStatus())) {
            //同步边端状态
            String batchStatus = LogInstallVm.instance().syncEdgeLog(logBatchInstall,edgeLogList);
            //更新边端总的状态
            logBatchInstall.setStatus(batchStatus);
            //异步更新总状态
            asyncUpdateStatus(traceId, batchStatus, "");
        }
        return edgeLogList;
    }

    public LogBatchInstall getById(String id) {
        List<Map<String,Object>> result = getMeta().get(getModelName()).search(Filter.equal("id",id),Collections.singletonList("*"),1,0,null);
        if(CollectionUtils.isNotEmpty(result)) {
            return JsonConvert.toJavaObject(result.get(0),LogBatchInstall.class);
        }
        return null;
    }

    private boolean isRunningStatus(String status) {
        return StringUtils.equals(status, EnumLogStatus.installing.name())
                || StringUtils.equals(status, EnumLogStatus.updating.name())
                || StringUtils.equals(status, EnumLogStatus.uninstalling.name());
    }



    /**
     * 批量记录日志，只需要调用一次即可
     * @param logId 日志ID
     * @param appList 应用列表
     * @param edgeList 边端
     * @param dependencyList 依赖列表
     */
    public void logRecord(String logId, List<String> appList, List<Map<String,Object>> edgeList, List<Map<String,Object>> dependencyList ,String actionType) {
        //更新日志记录
        RecordSet rs = getMeta().get(this.getModelName()).browse(logId);
        String appNames = StringUtils.join(appList, Constants.COMMA);
        String projectNames = StringUtils.join(edgeList.stream().map(item -> MapUtils.getString(item,"projectName")).iterator(), Constants.COMMA);
        String applicationIds = StringUtils.join(edgeList.stream().map(item -> MapUtils.getString(item,"applicationId")).iterator(), Constants.COMMA);
        String edgeAliasList = StringUtils.join(edgeList.stream().map(item -> MapUtils.getString(item,"edgeAlias")).iterator(), Constants.COMMA);
        String appVersions = StringUtils.join(dependencyList.stream().filter(item ->
                //过滤掉已经安装的应用
                        !StringUtils.equals(MapUtils.getString(item,"applicationIds"),applicationIds)
                ).map(item ->
             String.format("%s%s%s",
                     MapUtils.getString(item,"name"),
                     Constants.COLON,
                     MapUtils.getString(MapUtils.getMap(item,"appConfig"),"version",MapUtils.getString(item,"tag")))
        ).iterator(), Constants.SEMICOLON);
        Map<String, Object> args = new HashMap<>();
        args.put("id",logId);
        args.put("projectName",projectNames);
        args.put("edgeAlias",edgeAliasList);
        args.put("applicationId",applicationIds);
        args.put("appName", appNames);
        args.put("appVersion", appVersions);
        args.put("status", LogInstallVm.getRunningStatusByActionType(actionType));
        args.put("actionType",actionType);
        args.put("traceId",logId);
        args.put("parentId",0);
        rs.call("create",Collections.singletonList(args));
    }


    /**
     * 更新日志状态
     * @param logId 日志ID
     * @param status 状态
     * @param message 失败消息
     */
    public void updateStatus(String logId,String status,String message) {
        RecordSet rs = getMeta().get(this.getModelName()).browse(logId);
        Map<String, Object> args = new HashMap<>();
        args.put("id",logId);
        args.put("status",status);
        if(StringUtils.equals(status, EnumLogStatus.failed.name())) {
            args.put("errorMsg",message);
        }
        rs.update(args);
    }

    public void asyncUpdateStatus(String logId,String status,String message) {
        getMeta().get(getModelName()).callAsync("updateStatus",logId,status,message);
    }



}
