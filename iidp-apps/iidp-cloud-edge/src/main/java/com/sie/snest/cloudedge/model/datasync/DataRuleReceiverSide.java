package com.sie.snest.cloudedge.model.datasync;

import com.sie.snest.cloudedge.constant.DataRuleConfirmStatus;
import com.sie.snest.cloudedge.constant.DataRuleConstants;
import com.sie.snest.cloudedge.constant.DataRuleEnableStatus;
import com.sie.snest.cloudedge.model.CloudRegistration;
import com.sie.snest.cloudedge.model.datasync.dto.QueryReceiverConfirmStatusRequest;
import com.sie.snest.cloudedge.model.datasync.dto.QuerySenderInfoResponse;
import com.sie.snest.cloudedge.model.datasync.dto.ReceivedRuleRequest;
import com.sie.snest.cloudedge.model.datasync.dto.UpdateConfirmStatusRequest;
import com.sie.snest.cloudedge.model.datasync.proxy.DataRuleReceiverRecordProxy;
import com.sie.snest.cloudedge.model.datasync.proxy.DataRuleReceiverSideProxy;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.DataType;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import com.sie.snest.sdk.db.DbUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;

import java.sql.Timestamp;
import java.util.*;

/**
 * @author Kris
 */
@Model(name = "ops_data_rule_receiver_side", tableName = "ops_data_rule_receiver_side",
        displayName = "数据同步规则", description = "数据同步规则", isAutoLog = Bool.True,
        orderBy = "update_date desc")
@Slf4j
public class DataRuleReceiverSide extends BaseModel<DataRuleReceiverSide> {

    @Property(displayName = "规则名称", length = 30)
    private String ruleName;

    @Property(displayName = "规则描述", length = 50)
    private String ruleDescription;

    @Property(displayName = "规则编码", length = 50)
    private String ruleCode;

    /**
     * 关联 DataReceiver 模型
     */
    @Property(displayName = "数据发送端")
    private String dataSenderId;

    /**
     * 发送端那边的启动状态
     * 需要动态查询
     */
    @Property(displayName = "启用状态")
    @Selection(
            values = {
                    @Option(label = "启用", value = DataRuleEnableStatus.ENABLED),
                    @Option(label = "禁用", value = DataRuleEnableStatus.DISABLED),
                    @Option(label = "已失效", value = DataRuleEnableStatus.DELETED)
            }
    )
    private String isEnable;

    /**
     * 同步方式分成三个字段存储
     */
    @Property(displayName = "手动同步")
    private Boolean manualSync;

    @Property(displayName = "定时同步")
    private Boolean scheduledSync;

    @Property(displayName = "实时同步")
    private Boolean realTimeSync;

    /**
     * 全量数据下发，增量数据下发
     */
    @Property(displayName = "下发范围")
    private String distributionRange;

    /**
     * 数据下发，通知下发
     */
    @Property(displayName = "下发方式")
    private String issueMethod;

    /**
     * {
     * "base_dict_value": {
     * "appName": "",
     * "modelName": "",
     * "properties": [
     * <p>
     * ],
     * "filter": [
     * []
     * ]
     * }
     * }
     */
    @Property(displayName = "同步字段")
    private String syncField;

    @Property(displayName = "作用域")
    private String scope;

    /**
     * 0：不限时，1：限时
     */
    @Property(displayName = "生效时间", defaultValue = "0")
    private String limited;

    @Property(displayName = "开始时间", dataType = DataType.DATE_TIME, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Timestamp startTime;

    @Property(displayName = "结束时间", dataType = DataType.DATE_TIME, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Timestamp endTime;

    /**
     * 0: 默认服务策略，1：自定义服务策略
     */
    @Property(displayName = "接收端策略", defaultValue = "0")
    private String receiverStrategy;

    /**
     * 0：全量覆盖，1：相同更新，2：相同跳过
     */
    @Property(displayName = "冲突策略", defaultValue = "0")
    private String conflictResolution;

    /**
     * 0:关闭，1：开启（默认）
     */
    @Property(displayName = "异常处理", defaultValue = "1")
    private String exceptionHandling;

    /**
     * 0:关闭，1：开启（默认）
     */
    @Property(displayName = "备份设置", defaultValue = "1")
    private String backupSetting;

    @Property(displayName = "失败重试次数")
    private Integer retryTimes;

    @Property(displayName = "失败重试间隔")
    private Integer retryInterval;

    @Property(displayName = "版本")
    private Integer version;

    @Property(displayName = "审核配置")
    private String auditConfig;

    @Property(displayName = "模型", store = false)
    private List<MetaModelVm> models;

    @Property(displayName = "存储", dataType = DataType.TEXT)
    private String modelIds;

    @Property(displayName = "审核状态")
    @Selection(
            values = {
                    @Option(value = DataRuleConfirmStatus.CONFIRMED, label = "已通过"),
                    @Option(value = DataRuleConfirmStatus.UNCONFIRMED, label = "待审核"),
                    @Option(value = DataRuleConfirmStatus.REJECTED, label = "未通过")
            }
    )
    private String confirmStatus;

    @Property(displayName = "接收端记录ID")
    private String receiverRecordId;

    @Property(displayName = "生效时间", store = false)
    private String effectTimeStr;
    @Property(displayName = "启用状态", store = false)
    private String isEnableName;

    public static String calIsEnableName(DataRuleReceiverSide rule) {
        if (DataRuleEnableStatus.DELETED.equals(rule.getIsEnable())) {
            return "已失效";
        }
        if (DataRuleConfirmStatus.CONFIRMED.equals(rule.getConfirmStatus())) {
            return DataRuleEnableStatus.ENABLED.equals(rule.getIsEnable()) ? "启用" : "禁用";
        } else {
            return "--";
        }
    }

    public String calEffectTimeStr(DataRuleReceiverSide rule) {
        if (DataRuleConstants.EFFECT_TIME_NOT_LIMIT.equals(rule.getLimited())) {
            return "不限时";
        }
        if (rule.getEndTime() == null) {
            return "不限时";
        }
        if (rule.getStartTime() == null) {
            return "至" + DateFormatUtils.format(rule.getEndTime(), "yyyy-MM-dd HH:mm:ss");
        } else {
            return DateFormatUtils.format(rule.getStartTime(), "yyyy-MM-dd HH:mm:ss")
                    + "至"
                    + DateFormatUtils.format(rule.getEndTime(), "yyyy-MM-dd HH:mm:ss");
        }
    }

    @Override
    public List<DataRuleReceiverSide> search(Filter filter, List<String> properties,
                                             Integer limit, Integer offset, String order) {
        if (!properties.contains("*")) {
            Set<String> propertiesSet = new HashSet<>(properties);
            propertiesSet.add("dataSenderId");
            propertiesSet.add("startTime");
            propertiesSet.add("endTime");
            propertiesSet.add("limited");
            propertiesSet.add("isEnable");
            propertiesSet.add("confirmStatus");
            propertiesSet.add("manualSync");
            propertiesSet.add("scheduledSync");
            propertiesSet.add("realTimeSync");
            propertiesSet.add("modelIds");
            propertiesSet.add("receiverRecordId");
            properties = new ArrayList<>(propertiesSet);
        }
        List<DataRuleReceiverSide> rules = DbUtils.search(filter, new ArrayList<>(properties), limit, offset, order, DataRuleReceiverSide.class);
        Collection<String> finalProperties = properties;
        MetaModelVm metaModelVm = new MetaModelVm();
        rules.forEach(r -> {
            Optional<DataReceiver> senderOpt = r.getSender();
            if (senderOpt.isPresent()) {
                new DataRuleReceiverRecordProxy(senderOpt.get().getAddress())
                        .queryEnableStatus(r.getReceiverRecordId())
                        .onSuccess(enableStatus -> {
                            r.setIsEnable(enableStatus);
                            if (DataRuleEnableStatus.DELETED.equals(enableStatus)) {
                                r.setIsEnable(DataRuleEnableStatus.DELETED);
                                r.update();
                            }
                        })
                        .onFailure(e -> log.error("查询接收端规则发送端状态失败", e));
            } else {
                log.warn("数据发送端不存在:{}", r.getDataSenderId());
            }
            String modelStr = r.getModelIds();
            // 模型信息
            if (StringUtils.isNotBlank(modelStr)) {
                List<String> modelIds = DataRule.extractModelIds(modelStr);
                List<MetaModelVm> metaModelVms = metaModelVm.loadNodesByModelIds(Filter.in("modelIds", modelIds));
                r.setModels(metaModelVms);
            }

            // 计算生效时间名称
            if (finalProperties.contains("effectTimeStr")) {
                r.setEffectTimeStr(calEffectTimeStr(r));
            }

            // 计算启用状态名称
            if (finalProperties.contains("isEnableName")) {
                r.setIsEnableName(calIsEnableName(r));
            }
        });
        return rules;
    }

    @MethodService(name = DataRuleReceiverSideProxy.PUB_QUERY_CONFIRM_STATUS, description = "查询接收端规则审批状态", auth = "pub_QueryConfirmStatus")
    public String queryConfirmStatus(QueryReceiverConfirmStatusRequest request) {
        if (request == null || request.getRuleId() == null) {
            throw new IllegalArgumentException("查询接收端规则审批状态失败，请求参数不能为空");
        }
        DataRuleReceiverSide dataRuleReceiverSide = selectById(request.getRuleId());
        if (dataRuleReceiverSide == null) {
            throw new IllegalArgumentException("查询接收端规则审批状态失败，规则不存在");
        }
        return dataRuleReceiverSide.getConfirmStatus();
    }

    @MethodService(name = DataRuleReceiverSideProxy.PUB_QUERY_SENDER_INFO, description = "查询接收端规则发送端信息", auth = "querySenderInfo")
    public QuerySenderInfoResponse querySenderInfo(String ruleId) {
        DataRuleReceiverSide dataRule = selectById(ruleId);
        if (dataRule == null) {
            throw new IllegalArgumentException("查询接收端规则发送端信息失败，规则不存在：" + ruleId);
        }
        Optional<DataReceiver> senderOpt = dataRule.getSender();
        if (!senderOpt.isPresent()) {
            throw new IllegalStateException("数据发送端不存在:" + dataRule.getDataSenderId());
        }
        DataReceiver sender = senderOpt.get();
        return new QuerySenderInfoResponse(sender.getName(), sender.getAlias(), sender.getType(), sender.getAddress());
    }


    @MethodService(name = DataRuleReceiverSideProxy.PUB_HANDLE_RECEIVED_RULE, description = "处理接收端规则")
    public void pubHandleReceivedRule(ReceivedRuleRequest request) {
        String id = request.getId();
        DataRuleReceiverSide rule = selectById(id);
        if (rule == null) {
            rule = new DataRuleReceiverSide();
            rule.setId(id);
            String senderId;
            if (DataReceiver.RECEIVER_TYPE_CLOUD.equals(request.getSenderType())) {
                CloudRegistration cloudRegistration = new CloudRegistration().findOnlyOne();
                assert cloudRegistration != null;
                senderId = DataReceiver.buildId(DataReceiver.RECEIVER_TYPE_CLOUD, cloudRegistration.getId());
            } else {
                senderId = DataReceiver.buildId(DataReceiver.RECEIVER_TYPE_EDGE, request.getApplicationId());
            }
            rule.setDataSenderId(senderId)
                    .setRuleName(request.getRuleName())
                    .setRuleDescription(request.getRuleDescription())
                    .setRuleCode(request.getRuleCode())
                    .setModel(request.getModel())
                    .setManualSync(request.getManualSync())
                    .setScheduledSync(request.getScheduledSync())
                    .setRealTimeSync(request.getRealTimeSync())
                    .setDistributionRange(request.getDistributionRange())
                    .setIssueMethod(request.getIssueMethod())
                    .setSyncField(request.getSyncField())
                    .setScope(request.getScope())
                    .setLimited(request.getLimited())
                    .setStartTime(request.getStartTime())
                    .setEndTime(request.getEndTime())
                    .setReceiverStrategy(request.getReceiverStrategy())
                    .setConflictResolution(request.getConflictResolution())
                    .setExceptionHandling(request.getExceptionHandling())
                    .setBackupSetting(request.getBackupSetting())
                    .setRetryTimes(request.getRetryTimes())
                    .setRetryInterval(request.getRetryInterval())
                    .setVersion(request.getVersion())
                    .setAuditConfig(request.getAuditConfig())
                    .setModelIds(request.getModelIds())
                    .setReceiverRecordId(request.getReceiverRecordId())
                    .setConfirmStatus(DataRuleConfirmStatus.UNCONFIRMED);
            rule.create();
        } else {
            rule
                    .setRuleName(request.getRuleName())
                    .setRuleDescription(request.getRuleDescription())
                    .setModel(request.getModel())
                    .setManualSync(request.getManualSync())
                    .setScheduledSync(request.getScheduledSync())
                    .setRealTimeSync(request.getRealTimeSync())
                    .setDistributionRange(request.getDistributionRange())
                    .setIssueMethod(request.getIssueMethod())
                    .setSyncField(request.getSyncField())
                    .setScope(request.getScope())
                    .setLimited(request.getLimited())
                    .setStartTime(request.getStartTime())
                    .setEndTime(request.getEndTime())
                    .setReceiverStrategy(request.getReceiverStrategy())
                    .setConflictResolution(request.getConflictResolution())
                    .setExceptionHandling(request.getExceptionHandling())
                    .setBackupSetting(request.getBackupSetting())
                    .setRetryTimes(request.getRetryTimes())
                    .setRetryInterval(request.getRetryInterval())
                    .setModelIds(request.getModelIds())
                    .setReceiverRecordId(request.getReceiverRecordId())
                    .setIsEnable(DataRuleEnableStatus.DISABLED)
                    .setConfirmStatus(DataRuleConfirmStatus.UNCONFIRMED)
                    .update();
        }
    }

    public Optional<DataReceiver> getSender() {
        String senderId = getDataSenderId();
        return new DataReceiver().findById(senderId);
    }

    @MethodService(description = "审批不通过")
    public boolean reject(String id) {
        return updateConfirmStatus(id, DataRuleConfirmStatus.REJECTED);
    }

    private boolean updateConfirmStatus(String id, String confirmStatus) {
        DataRuleReceiverSide dataRule = selectById(id);
        if (dataRule == null) {
            throw new IllegalArgumentException("规则不存在:" + id);
        }
        dataRule.setConfirmStatus(confirmStatus).update();
        Optional<DataReceiver> senderOpt = dataRule.getSender();
        if (senderOpt.isPresent()) {
            DataReceiver sender = senderOpt.get();
            if (!sender.isConfirmed()) {
                throw new IllegalArgumentException("发送端未注册成功，不能审批");
            }
            new DataRuleReceiverRecordProxy(sender.getAddress())
                    .updateConfirmStatus(new UpdateConfirmStatusRequest(dataRule.getReceiverRecordId(), confirmStatus))
                    .getOrElseThrow(e -> {
                        throw new RuntimeException("更新接收端规则审批状态失败", e);
                    });
        } else {
            throw new IllegalStateException("数据发送端不存在:" + dataRule.getDataSenderId());
        }
        return true;
    }

    @MethodService(description = "审批通过")
    public boolean approve(String id) {
        return updateConfirmStatus(id, DataRuleConfirmStatus.CONFIRMED);
    }

    // getter/setter

    public String getRuleName() {
        return getStr("ruleName");
    }

    public DataRuleReceiverSide setRuleName(String ruleName) {
        this.set("ruleName", ruleName);
        return this;
    }

    public String getRuleDescription() {
        return getStr("ruleDescription");
    }

    public DataRuleReceiverSide setRuleDescription(String ruleDescription) {
        this.set("ruleDescription", ruleDescription);
        return this;
    }

    public String getRuleCode() {
        return getStr("ruleCode");
    }

    public DataRuleReceiverSide setRuleCode(String ruleCode) {
        this.set("ruleCode", ruleCode);
        return this;
    }

    public String getModel() {
        return getStr("model");
    }

    public DataRuleReceiverSide setModel(String model) {
        this.set("model", model);
        return this;
    }

    public String getDataSenderId() {
        return getStr("dataSenderId");
    }

    public DataRuleReceiverSide setDataSenderId(String dataSenderId) {
        this.set("dataSenderId", dataSenderId);
        return this;
    }

    public String getIsEnable() {
        return getStr("isEnable");
    }

    public DataRuleReceiverSide setIsEnable(String isEnable) {
        this.set("isEnable", isEnable);
        return this;
    }

    public Boolean getManualSync() {
        return getBoolean("manualSync");
    }

    public DataRuleReceiverSide setManualSync(Boolean manualSync) {
        this.set("manualSync", manualSync);
        return this;
    }

    public Boolean getScheduledSync() {
        return getBoolean("scheduledSync");
    }

    public DataRuleReceiverSide setScheduledSync(Boolean scheduledSync) {
        this.set("scheduledSync", scheduledSync);
        return this;
    }

    public Boolean getRealTimeSync() {
        return getBoolean("realTimeSync");
    }

    public DataRuleReceiverSide setRealTimeSync(Boolean realTimeSync) {
        this.set("realTimeSync", realTimeSync);
        return this;
    }

    public String getDistributionRange() {
        return getStr("distributionRange");
    }

    public DataRuleReceiverSide setDistributionRange(String distributionRange) {
        this.set("distributionRange", distributionRange);
        return this;
    }

    public String getIssueMethod() {
        return getStr("issueMethod");
    }

    public DataRuleReceiverSide setIssueMethod(String issueMethod) {
        this.set("issueMethod", issueMethod);
        return this;
    }

    public String getScope() {
        return getStr("scope");
    }

    public DataRuleReceiverSide setScope(String scope) {
        this.set("scope", scope);
        return this;
    }

    public String getLimited() {
        return getStr("limited");
    }

    public DataRuleReceiverSide setLimited(String limited) {
        this.set("limited", limited);
        return this;
    }

    public Timestamp getStartTime() {
        return getTimestamp("startTime");
    }

    public DataRuleReceiverSide setStartTime(Timestamp startTime) {
        this.set("startTime", startTime);
        return this;
    }

    public Timestamp getEndTime() {
        return getTimestamp("endTime");
    }

    public DataRuleReceiverSide setEndTime(Timestamp endTime) {
        this.set("endTime", endTime);
        return this;
    }

    public String getReceiverStrategy() {
        return getStr("receiverStrategy");
    }

    public DataRuleReceiverSide setReceiverStrategy(String receiverStrategy) {
        this.set("receiverStrategy", receiverStrategy);
        return this;
    }

    public String getConflictResolution() {
        return getStr("conflictResolution");
    }

    public DataRuleReceiverSide setConflictResolution(String conflictResolution) {
        this.set("conflictResolution", conflictResolution);
        return this;
    }

    public String getExceptionHandling() {
        return getStr("exceptionHandling");
    }

    public DataRuleReceiverSide setExceptionHandling(String exceptionHandling) {
        this.set("exceptionHandling", exceptionHandling);
        return this;
    }

    public String getBackupSetting() {
        return getStr("backupSetting");
    }

    public DataRuleReceiverSide setBackupSetting(String backupSetting) {
        this.set("backupSetting", backupSetting);
        return this;
    }

    public Integer getRetryTimes() {
        return getInt("retryTimes");
    }

    public DataRuleReceiverSide setRetryTimes(Integer retryTimes) {
        this.set("retryTimes", retryTimes);
        return this;
    }

    public Integer getRetryInterval() {
        return getInt("retryInterval");
    }

    public DataRuleReceiverSide setRetryInterval(Integer retryInterval) {
        this.set("retryInterval", retryInterval);
        return this;
    }

    public Integer getVersion() {
        return this.getInt("version");
    }

    public DataRuleReceiverSide setVersion(Integer version) {
        this.set("version", version);
        return this;
    }

    public String getConfirmStatus() {
        return getStr("confirmStatus");
    }

    public DataRuleReceiverSide setConfirmStatus(String confirmStatus) {
        this.set("confirmStatus", confirmStatus);
        return this;
    }

    public String getAuditConfig() {
        return getStr("auditConfig");
    }

    public DataRuleReceiverSide setAuditConfig(String auditConfig) {
        this.set("auditConfig", auditConfig);
        return this;
    }

    public String getModels() {
        return getStr("models");
    }

    public DataRuleReceiverSide setModels(String models) {
        this.set("models", models);
        return this;
    }

    public DataRuleReceiverSide setModels(List<MetaModelVm> models) {
        this.set("models", models);
        return this;
    }

    public String getModelIds() {
        return getStr("modelIds");
    }

    public DataRuleReceiverSide setModelIds(String modelIds) {
        this.set("modelIds", modelIds);
        return this;
    }

    public String getSyncField() {
        return getStr("syncField");
    }

    public DataRuleReceiverSide setSyncField(String syncField) {
        this.set("syncField", syncField);
        return this;
    }

    public String getReceiverRecordId() {
        return getStr("receiverRecordId");
    }

    public DataRuleReceiverSide setReceiverRecordId(String receiverRecordId) {
        this.set("receiverRecordId", receiverRecordId);
        return this;
    }

    public String getEffectTimeStr() {
        return getStr("effectTimeStr");
    }

    public DataRuleReceiverSide setEffectTimeStr(String effectTimeStr) {
        this.set("effectTimeStr", effectTimeStr);
        return this;
    }

    public String getSyncTypeNames() {
        return getStr("syncTypeNames");
    }

    public DataRuleReceiverSide setSyncTypeNames(String syncTypeNames) {
        this.set("syncTypeNames", syncTypeNames);
        return this;
    }

    public String getIsEnableName() {
        return getStr("isEnableName");
    }

    public DataRuleReceiverSide setIsEnableName(String isEnableName) {
        this.set("isEnableName", isEnableName);
        return this;
    }
}

