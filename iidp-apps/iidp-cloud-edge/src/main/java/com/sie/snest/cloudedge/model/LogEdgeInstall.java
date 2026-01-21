package com.sie.snest.cloudedge.model;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.constant.EnumLogActionType;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.container.load.WebMode;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.ConfigUtils;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import com.sie.snest.sdk.utils.TypeKit;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * @Description 边端安装记录，在云端存在边端安装记录，在边端也存在边端安装记录，在查询的时候会进行同步操作。
 * @Author kinven
 * @Date 2024/3/8 9:24
 */
@Model(name = "ops_log_edge_install", tableName = "ops_log_edge_install", type = Model.ModelType.Buss, displayName = "边端安装记录",description = "边端安装记录" , isAutoLog = Bool.True)
public class LogEdgeInstall extends BaseModel<LogEdgeInstall> {

    private static final Logger log = LoggerFactory.getLogger(LogEdgeInstall.class);

    /**
     * 边端详情
     */
    @Property(displayName = "边端项目")
    private String projectName;

    @Property(displayName = "边端别名")
    private String edgeAlias;

    @Property(displayName = "边端注册ID")
    private String applicationId;

    /**
     * 边端部署方式, 由于统计需求，直接由边端记录下来，不进行反查操作了。
     */
    @Property(displayName = "边端部署方式")
    @Selection(values = {
            @Option(label = "开发模式", value = "DEV"),
            @Option(label = "单机模式", value = "SINGLE"),
            @Option(label = "分布式模式", value = "DISTRIBUTED"),
            @Option(label = "高可用模式", value = "HIGHAVAILABLE"),
    })
    private String edgeDeployType;

    @Property(displayName = "动作类型")
    @Selection(values = {
            @Option(label = "安装", value = "install"),
            @Option(label = "更新", value = "update"),
            @Option(label = "卸载", value = "uninstall")
    })
    private String actionType;


    @Property(displayName = "应用")
    private String appName;
    @Property(displayName = "版本详情")
    private String appVersion;

    @Property(displayName = "应用md5")
    private String appMd5;

    @Property(displayName = "安装状态")
    @Selection(values = {
            @Option(label = "安装中", value = "installing"),
            @Option(label = "安装成功", value = "installed"),
            @Option(label = "更新中", value = "updating"),
            @Option(label = "更新成功", value = "updated"),
            @Option(label = "安装失败", value = "failed"),
    })
    private String status;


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

    public String getEdgeAlias() {
        return this.getStr("edgeAlias");
    }

    public void setEdgeAlias(String edgeAlias) {
        this.set("edgeAlias", edgeAlias);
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


    public String getEdgeDeployType() {
        return this.getStr("edgeDeployType");
    }

    public void setEdgeDeployType(String edgeDeployType) {
        this.set("edgeDeployType", edgeDeployType);
    }

    public String getActionType() {
        return this.getStr("actionType");
    }

    public void setActionType(String actionType) {
        this.set("actionType", actionType);
    }
    public String getAppMd5() {
        return this.getStr("appMd5");
    }
    public void setAppMd5(String appMd5) {
        this.set("appMd5", appMd5);
    }
    public List<LogEdgeInstall> findAllByTraceIdAndApplicationId(String traceId,String applicationId) {
        return super.search(Filter.AND(Filter.equal("traceId",traceId),Filter.equal("applicationId",applicationId)),Collections.singletonList("*"),0,0,null);
    }

    public List<LogEdgeInstall> findAllByTraceIdAndApplicationIds(String traceId,List<String> applicationIds) {
        return super.search(Filter.AND(Filter.equal("traceId",traceId),Filter.in("applicationId",applicationIds)),Collections.singletonList("*"),0,0,null);
    }

    /**
     * 更新日志状态
     * @param logId 日志ID
     * @param status 状态
     * @param message 消息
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
        getMeta().get(this.getModelName()).callAsync("updateStatus",logId,status,message);
    }

    /**
     * 把安装记录进行拆分，traceId作为其最重要的更新途径。
     * @param traceId 跟踪ID
     * @param edgeList 边端
     * @param dependencyList 依赖列表
     */
    public List<LogEdgeInstall> logRecord(String traceId, List<Map<String,Object>> edgeList, List<Map<String,Object>> dependencyList,String actionType) {
        List<LogEdgeInstall> resultList = new ArrayList<>();
        if(CollectionUtils.isNotEmpty(dependencyList) && CollectionUtils.isNotEmpty(edgeList)) {
            for(Map<String,Object> edge : edgeList) {
                //一次创建所有安装的记录
                for (Map<String,Object> appDataInfo : dependencyList) {
                    // 如果是分布式,并且不是主应用, 或者 边端是已经安装的，均跳过
                    if((StringUtils.equalsIgnoreCase(MapUtils.getString(edge,"edgeDeployType"), WebMode.DISTRIBUTED.name())
                            && !MapUtils.getBoolean(appDataInfo,"installing",true))
                            || StringUtils.contains(MapUtils.getString(appDataInfo,"applicationIds"),MapUtils.getString(edge,"applicationId"))
                    ) {
                        continue;
                    }
                    JSONObject appInfo = new JSONObject(appDataInfo);
                    String appName = appInfo.getString("name");
                    LogEdgeInstall installLog = new LogEdgeInstall();
                    installLog.setStatus(getStatusIngByActionType(actionType));
                    installLog.setActionType(actionType);
                    installLog.setTraceId(traceId);
                    JSONObject appJson = Optional.ofNullable(appInfo.getJSONObject("appConfig")).orElse(new JSONObject());
                    installLog.setAppVersion(String.format("%s%s%s",appName,Constants.COLON,Optional.ofNullable(appJson.getString("version")).orElse(appInfo.getString("tag"))));
                    installLog.setAppName(appName);
                    installLog.setProjectName(MapUtils.getString(edge,"projectName"));
                    installLog.setEdgeAlias(MapUtils.getString(edge,"edgeAlias"));
                    installLog.setApplicationId(MapUtils.getString(edge,"applicationId"));
                    installLog.setEdgeDeployType(MapUtils.getString(edge,"edgeDeployType"));
                    installLog.setAppMd5(appInfo.getString("md5"));
                    installLog.create();
                    resultList.add(installLog);
                }
            }
        }
        return resultList;
    }

    /**
     * 根据
     * @param actionType
     * @return
     */
    private String getStatusIngByActionType(String actionType) {
        if(StringUtils.equals(actionType, EnumLogActionType.install.name())) {
            return EnumLogStatus.installing.name();
        } else if(StringUtils.equals(actionType, EnumLogActionType.update.name())) {
            return EnumLogStatus.updating.name();
        } else if(StringUtils.equals(actionType, EnumLogActionType.uninstall.name())) {
            return EnumLogStatus.uninstalling.name();
        }
        return EnumLogStatus.installing.name();
    }

    public void updateAllStatus(List<LogEdgeInstall> logList,String status,String message) {
        for(LogEdgeInstall log : logList) {
            updateStatus(log.getId(),status,message);
        }
    }

    /**
     * 更新边端日志的状态，并返回对应的边端日志结果，用于同步处理
     * @param traceId 跟踪ID
     * @param applicationId 应用ID
     */
    @MethodService(name = "pub_updateAndGetBytTraceId", description = "更新边端日志状态(代理)",auth="search")
    public List<LogEdgeInstall> pubUpdateAndGetBytTraceId(String traceId,String applicationId) {
        return updateAndGetBytTraceId(traceId,applicationId);
    }
    /**
     * 查找所有的日志应用，并更新应用的状态
     * @param traceId 跟踪ID
     * @param applicationId 应用状态
     */
    public List<LogEdgeInstall> updateAndGetBytTraceId(String traceId,String applicationId) {
        //查找边端所有的应用列表
        List<LogEdgeInstall> installingList = findAllByTraceIdAndApplicationId(traceId,applicationId);
        //边端已经安装的应用列表
        Object installedObject = getMeta().get("ops_meta_app_vm").call("findInstalledAppList");
        List<Map<String,Object>> installedList = JsonConvert.toMapList(installedObject);
        for(LogEdgeInstall installLog : installingList) {
            //只对安装中的记录进行处理。
            if(StringUtils.equals(installLog.getStatus(), EnumLogStatus.installing.name())) {
                Optional<Map<String, Object>> optional = installedList.stream().filter(item ->
                        StringUtils.equals(installLog.getAppName(), MapUtils.getString(item, "app_name"))
                ).findAny();
                if (optional.isPresent()) {
                    Map<String,Object> installedApp = optional.get();
                    //已经安装的应用是否超过30分钟
                    boolean flag = updateTimeoutStatus(installLog, Optional.ofNullable(installedApp.get("create_date")).map(TypeKit::toLocalDateTime).orElse(LocalDateTime.now()));
                    if(!flag) {
                        //更新数据库中的状态为已经安装
                        installLog.setStatus(EnumLogStatus.installed.name());
                        //异步更新数据库中的状态
                        installLog.asyncUpdateStatus(installLog.getId(), EnumLogStatus.installed.name(), null);
                    }
                } else {
                    //直接已经超时30分钟，则更新为安装超时失败
                    updateTimeoutStatus(installLog,LocalDateTime.now());
                }
            } else if(StringUtils.equals(installLog.getStatus(), EnumLogStatus.updating.name())) {
                //如果是更新中的应用，比对Md5码的情况
                Optional<Map<String, Object>> optional = installedList.stream().filter(item ->
                        StringUtils.equals(installLog.getAppName(), MapUtils.getString(item, "app_name")) && StringUtils.equals(installLog.getAppMd5(), MapUtils.getString(item, "md5"))
                ).findAny();
                if (optional.isPresent()) {
                    Map<String,Object> installedApp = optional.get();
                    boolean flag = updateTimeoutStatus(installLog, Optional.ofNullable(installedApp.get("update_date")).map(TypeKit::toLocalDateTime).orElse(LocalDateTime.now()));
                    if(!flag) {
                        installLog.setStatus(EnumLogStatus.updated.name());
                        //异步更新数据库中的状态
                        installLog.asyncUpdateStatus(installLog.getId(), EnumLogStatus.updating.name(), null);
                    }
                } else {
                    //超时30分钟，则更新为取消状态。 安装超时失败
                    updateTimeoutStatus(installLog,LocalDateTime.now());
                }
            } else if(StringUtils.equals(installLog.getStatus(), EnumLogStatus.uninstalling.name())) {
                //如果是更新中的应用，比对Md5码的情况
                Optional<Map<String, Object>> optional = installedList.stream().filter(item ->
                        StringUtils.equals(installLog.getAppName(), MapUtils.getString(item, "app_name"))).findAny();
                if (!optional.isPresent()) {
                    installLog.setStatus(EnumLogStatus.uninstalled.name());
                    //异步更新数据库中的状态
                    installLog.asyncUpdateStatus(installLog.getId(), EnumLogStatus.uninstalled.name(), null);
                } else {
                    //超时30分钟，则更新为取消状态。 安装超时失败
                    updateTimeoutStatus(installLog,LocalDateTime.now());
                }
            }
        }
        return installingList;
    }

    public boolean updateTimeoutStatus(LogEdgeInstall installLog,LocalDateTime updateDate) {
        long diffMinutes = Duration.between(installLog.getLocalDateTime("create_date"), updateDate).toMinutes();
        Integer timeout = ConfigUtils.getInt(Constants.KEY_INSTALL_TIMEOUT, Constants.INSTALL_TIMEOUT_MINUTES);
        if(diffMinutes > timeout) {
            installLog.setStatus(EnumLogStatus.failed.name());
            installLog.setErrorMsg(EnumLogStatus.timeout.getMessage());
            //异步更新数据库中的状态
            installLog.asyncUpdateStatus(installLog.getId(), EnumLogStatus.failed.name(), EnumLogStatus.timeout.getMessage());
            return true;
        }
        return false;
    }

}
