package com.sie.snest.cloudedge.model;

import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.constant.EnumLogActionType;
import com.sie.snest.cloudedge.constant.EnumLogRecordType;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.Model;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @Description 安装记录
 * @Author kinven
 * @Date 2024/3/8 9:24
 */
@Model(name = "ops_log_install_vm",type  = Model.ModelType.Data, displayName = "安装记录视图模型",description = "安装记录视图模型" ,isAbstract = Bool.True)
public class LogInstallVm extends BaseModel<LogInstallVm> {

    public static LogInstallVm instance() {
        return new LogInstallVm();
    }

    /**
     * 同步多个边端的记录，根据AppilicationId进行分解。
     * @param logBatchInstall 通过云端的记录，同步更新边端的记录
     */
    public String syncEdgeLog(LogBatchInstall logBatchInstall, List<LogEdgeInstall> edgeLogList) {
        //可能是逗号分割的多个至
        List<String> applicationIds = Arrays.asList(StringUtils.split(logBatchInstall.getApplicationId(), Constants.COMMA));
        List<EdgeRegistration> edgeList = (new EdgeRegistration()).findListByApplicationIds(applicationIds);
//        List<LogEdgeInstall> edgeLogRemoteList = (new LogEdgeInstall()).findAllByTraceIdAndApplicationIds(logBatchInstall.getTraceId(),applicationIds);
        for (EdgeRegistration edge : edgeList) {
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxyAndCheck(edge.getEdgeAddress(), new LogEdgeInstall());
            if (edgeProxy.connect()) {
                //边端的记录
                List<Map<String, Object>> remoteLogList = edgeProxy.updateAndGetBytTraceIdProxy(logBatchInstall.getTraceId(), edge.getApplicationId());
                //比对记录进行更新
                for(LogEdgeInstall edgeLog : edgeLogList) {
                    Optional<Map<String, Object>> remoteLogOptional = remoteLogList.stream().filter(remoteLog ->
                            StringUtils.equals(edgeLog.getTraceId(), MapUtils.getString(remoteLog, "traceId"))
                            && StringUtils.equals(edgeLog.getApplicationId(), MapUtils.getString(remoteLog, "applicationId"))
                            && StringUtils.equals(edgeLog.getAppName(), MapUtils.getString(remoteLog, "appName"))
                    ).findAny();
                    if(remoteLogOptional.isPresent()) {
                        (new LogEdgeInstall()).updateStatus(edgeLog.getId(),
                                MapUtils.getString(remoteLogOptional.get(), "status"),
                                MapUtils.getString(remoteLogOptional.get(), "errorMsg"));
                            edgeLog.setStatus(MapUtils.getString(remoteLogOptional.get(), "status"));
                        edgeLog.setErrorMsg(MapUtils.getString(remoteLogOptional.get(), "errorMsg"));
                    }
                }
            }
        }
        return summaryBatchStatus(edgeLogList);
    }

    /**
     * 通过边端记录汇总已经安装的汇总记录状态
     * @param logList 边端安装记录
     * @return 实时计算安装状态。
     */
    public String summaryBatchStatus(List<LogEdgeInstall> logList) {
        if(CollectionUtils.isEmpty(logList)) {
            return EnumLogStatus.installing.name();
        }
        //如果边端任何的应用出现失败，过期，取消安装，则返回安装失败
        Optional<LogEdgeInstall> failOptional = logList.stream().filter(item ->
                StringUtils.equals(item.getStatus(), EnumLogStatus.failed.name())
                        || StringUtils.equals(item.getStatus(), EnumLogStatus.timeout.name())
                        || StringUtils.equals(item.getStatus(), EnumLogStatus.canceled.name())
        ).findAny();
        if(failOptional.isPresent()) {
            return EnumLogStatus.failed.name();
        }
        //如果边端所有的应用都是安装完毕,则安装完毕
        long installedCount = logList.stream().filter(
                item -> StringUtils.equals(item.getStatus(), getFinishedStatusByActionType(item.getActionType()))
        ).count();
        if(installedCount == logList.size()) {
            return getFinishedStatusByActionType(logList.get(0).getActionType());
        }
        //默认是安装中
        return getRunningStatusByActionType(logList.get(0).getActionType());
    }

    /**
     * 记录安装记录
     * @param recordType 记录类型 batch为批量，edge为边端，all为所有
     * @param actionType 操作类型
     * @param traceId 跟踪ID
     * @param installAppNames 安装应用名称
     * @param edgeList 边端信息
     * @param dependList 依赖列表
     */
    public void logRecord(EnumLogRecordType recordType, EnumLogActionType actionType, String traceId, List<String> installAppNames, List<Map<String, Object>> edgeList, List<Map<String, Object>> dependList) {
        if(EnumLogRecordType.all.equals(recordType) || EnumLogRecordType.batch.equals(recordType)) {
            LogBatchInstall batchLog = new LogBatchInstall();
            //批量记录
            batchLog.logRecord(traceId, installAppNames, edgeList, dependList,actionType.name());
        }
        if(EnumLogRecordType.all.equals(recordType) || EnumLogRecordType.edge.equals(recordType)) {
            LogEdgeInstall edgeLog = new LogEdgeInstall();
            edgeLog.logRecord(traceId,edgeList,dependList.stream().map(JsonConvert::toMap).collect(Collectors.toList()),actionType.name());
        }
    }

    /**
     * 异步记录安装记录
     * @param recordType 记录类型 batch为批量，edge为边端，all为所有
     * @param traceId 跟踪ID
     * @param installAppNames 安装应用名称
     * @param edgeList 边端信息
     * @param dependList 依赖列表
     */
    public void asyncLogRecord(EnumLogRecordType recordType, EnumLogActionType actionType, String traceId, List<String> installAppNames, List<Map<String, Object>> edgeList, List<Map<String, Object>> dependList) {
        getMeta().get(getModelName()).callAsync("logRecord", recordType, actionType, traceId, installAppNames, edgeList, dependList);
    }

    /**
     * 异步更新安装状态
     * @param recordType 记录类型 batch为批量，edge为边端
     * @param traceId 跟踪ID
     * @param applicationId 应用ID
     * @param status 状态
     * @param message 错误消息
     */
    public void updateStatus(EnumLogRecordType recordType, String traceId, String applicationId, String status, String message) {
        if(EnumLogRecordType.edge.equals(recordType)) {
            LogEdgeInstall edgeLog = new LogEdgeInstall();
            List<LogEdgeInstall> edgeLogList = edgeLog.findAllByTraceIdAndApplicationId(traceId, applicationId);
            edgeLog.updateAllStatus(edgeLogList, status, message);
        } else if(EnumLogRecordType.batch.equals(recordType)) {
            LogBatchInstall batchLog = new LogBatchInstall();
            batchLog.updateStatus(traceId, status, message);
        }
    }

    /**
     * 异步更新安装状态
     * @param recordType 记录类型 batch为批量，edge为边端
     * @param traceId 跟踪ID
     * @param applicationId 应用ID
     * @param status 状态
     * @param message 错误消息
     */
    public void asyncUpdateStatus(EnumLogRecordType recordType, String traceId, String applicationId, String status, String message) {
        getMeta().get(getModelName()).callAsync("updateStatus", recordType, traceId, applicationId, status, message);
    }

    /**
     * 根据动作类型，获取对应的进行中状态
     * @param actionType 动作类型
     * @return 状态
     */
    public static String getRunningStatusByActionType(String actionType) {
        if(StringUtils.equals(actionType, EnumLogActionType.install.name())) {
            return EnumLogStatus.installing.name();
        } else if(StringUtils.equals(actionType, EnumLogActionType.update.name())) {
            return EnumLogStatus.updating.name();
        } else if(StringUtils.equals(actionType, EnumLogActionType.uninstall.name())) {
            return EnumLogStatus.uninstalling.name();
        }
        return EnumLogStatus.installing.name();
    }

    /**
     * 根据动作类型，获取对应的完成状态
     * @param actionType 动态类型
     * @return 状态
     */
    public static String getFinishedStatusByActionType(String actionType) {
        if(StringUtils.equals(actionType, EnumLogActionType.install.name())) {
            return EnumLogStatus.installed.name();
        } else if(StringUtils.equals(actionType, EnumLogActionType.update.name())) {
            return EnumLogStatus.updated.name();
        } else if(StringUtils.equals(actionType, EnumLogActionType.uninstall.name())) {
            return EnumLogStatus.uninstalled.name();
        }
        return EnumLogStatus.installed.name();
    }
}
