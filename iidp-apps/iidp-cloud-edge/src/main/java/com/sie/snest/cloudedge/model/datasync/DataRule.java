package com.sie.snest.cloudedge.model.datasync;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.sie.snest.cloudedge.constant.BooleanString;
import com.sie.snest.cloudedge.constant.DataRuleConfirmStatus;
import com.sie.snest.cloudedge.constant.DataRuleConstants;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.DataType;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.validate.Validate;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Timestamp;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Model(name = "ops_data_rule", tableName = "ops_data_rule", type = Model.ModelType.Buss, displayName = "数据同步规则", description = "数据同步规则", isAutoLog = Bool.True)
public class DataRule extends BaseModel<DataRule> {

    private final static Logger log = LoggerFactory.getLogger(DataRule.class);
    public static final String NOT_TIME_LIMIT = "0";
    public static final String TIME_LIMIT = "1";

    @Validate.NotBlank
    @Property(displayName = "规则名称", length = 30)
    private String ruleName;

    @Property(displayName = "规则描述", length = 50)
    private String ruleDescription;

    @Validate.Pattern(regexp = "^[0-9a-zA-Z_]+$")
    @Validate.NotBlank
    @Validate.Unique
    @Property(displayName = "规则编码", length = 50)
    private String ruleCode;

    @Property(displayName = "目标",dataType = DataType.LIST)
    private List<DataRuleReceiverRecord> receivers;


    @Property(displayName = "目标对象", dataType = DataType.STRING, store = false)
    private String receiversList;
    /**
     * 0:禁用(默认);1:启用
     */
    @Property(displayName = "启用状态") //用switch开关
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
     *     "base_dict_value": {
     *         "appName": "",
     *         "modelName": "",
     *         "properties": [
     *
     *         ],
     *         "filter": [
     *             []
     *         ]
     *     }
     * }
     */
    @Property(displayName = "同步字段")
    private String syncField;

    @Property(displayName = "作用域")
    private String scope;

    /**
     * 0：不限时，1：限时
     */
    @Property(displayName = "生效时间", defaultValue = NOT_TIME_LIMIT)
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
    @Property(displayName = "冲突策略", defaultValue = "1")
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


    @Property(displayName = "模型", dataType = DataType.LIST, store = false)
    private List<MetaModelVm> models;

    @Validate.NotBlank
    @Property(displayName = "存储", dataType = DataType.TEXT)
    private String modelIds;

    @Property(displayName = "生效时间", store = false)
    private String effectTimeStr;

    public String getReceiversList() {
        return getStr("receiversList");
    }

    public String getModelIds() {
        return getStr("modelIds");
    }

    public DataRule setModelIds(String modelIds) {
        this.set("modelIds", modelIds);
        return this;
    }
    // getter / setter


    public String getRuleName() {
        return getStr("ruleName");
    }

    public DataRule setRuleName(String ruleName) {
        this.set("ruleName", ruleName);
        return this;
    }

    public String getRuleDescription() {
        return getStr("ruleDescription");
    }

    public DataRule setRuleDescription(String ruleDescription) {
        this.set("ruleDescription", ruleDescription);
        return this;
    }

    public String getRuleCode() {
        return getStr("ruleCode");
    }

    public DataRule setRuleCode(String ruleCode) {
        this.set("ruleCode", ruleCode);
        return this;
    }

    public String getApp() {
        return getStr("app");
    }

    public DataRule setApp(String app) {
        this.set("app", app);
        return this;
    }

    public String getModel() {
        return getStr("model");
    }

    public DataRule setModel(String model) {
        this.set("model", model);
        return this;
    }

    public List<DataRuleReceiverRecord> getReceivers() {
        return (List<DataRuleReceiverRecord>) this.get("receivers");
    }

    public DataRule setReceivers(List<DataRuleReceiverRecord> receivers) {
        this.set("receivers", receivers);
        return this;
    }

    public String getIsEnable() {
        return getStr("isEnable");
    }

    public DataRule setIsEnable(String isEnable) {
        this.set("isEnable", isEnable);
        return this;
    }

    public Boolean getManualSync() {
        return getBoolean("manualSync");
    }

    public DataRule setManualSync(Boolean manualSync) {
        this.set("manualSync", manualSync);
        return this;
    }

    public Boolean getScheduledSync() {
        return getBoolean("scheduledSync");
    }

    public DataRule setScheduledSync(Boolean scheduledSync) {
        this.set("scheduledSync", scheduledSync);
        return this;
    }

    public Boolean getRealTimeSync() {
        return getBoolean("realTimeSync");
    }

    public DataRule setRealTimeSync(Boolean realTimeSync) {
        this.set("realTimeSync", realTimeSync);
        return this;
    }

    public String getDistributionRange() {
        return getStr("distributionRange");
    }

    public DataRule setDistributionRange(String distributionRange) {
        this.set("distributionRange", distributionRange);
        return this;
    }

    public String getIssueMethod() {
        return getStr("issueMethod");
    }

    public DataRule setIssueMethod(String issueMethod) {
        this.set("issueMethod", issueMethod);
        return this;
    }

    public String getSyncField() {
        return getStr("syncField");
    }

    public DataRule setSyncField(String syncField) {
        this.set("syncField", syncField);
        return this;
    }

    public String getScope() {
        return getStr("scope");
    }

    public DataRule setScope(String scope) {
        this.set("scope", scope);
        return this;
    }

    public String getLimited() {
        return getStr("limited");
    }

    public DataRule setLimited(String limited) {
        this.set("limited", limited);
        return this;
    }

    public Timestamp getStartTime() {
        return getTimestamp("startTime");
    }

    public DataRule setStartTime(Timestamp startTime) {
        this.set("startTime", startTime);
        return this;
    }

    public Timestamp getEndTime() {
        return getTimestamp("endTime");
    }

    public DataRule setEndTime(Timestamp endTime) {
        this.set("endTime", endTime);
        return this;
    }

    public String getReceiverStrategy() {
        return getStr("receiverStrategy");
    }

    public DataRule setReceiverStrategy(String receiverStrategy) {
        this.set("receiverStrategy", receiverStrategy);
        return this;
    }

    public String getConflictResolution() {
        return getStr("conflictResolution");
    }

    public DataRule setConflictResolution(String conflictResolution) {
        this.set("conflictResolution", conflictResolution);
        return this;
    }

    public String getExceptionHandling() {
        return getStr("exceptionHandling");
    }

    public DataRule setExceptionHandling(String exceptionHandling) {
        this.set("exceptionHandling", exceptionHandling);
        return this;
    }

    public String getBackupSetting() {
        return getStr("backupSetting");
    }

    public DataRule setBackupSetting(String backupSetting) {
        this.set("backupSetting", backupSetting);
        return this;
    }

    public Integer getRetryTimes() {
        return getInt("retryTimes");
    }

    public DataRule setRetryTimes(Integer retryTimes) {
        this.set("retryTimes", retryTimes);
        return this;
    }

    public Integer getRetryInterval() {
        return getInt("retryInterval");
    }

    public DataRule setRetryInterval(Integer retryInterval) {
        this.set("retryInterval", retryInterval);
        return this;
    }

    public Integer getVersion() {
        return this.getInt("version");
    }

    public DataRule setVersion(Integer version) {
        this.set("version", version);
        return this;
    }

    public String getAuditConfig() {
        return getStr("auditConfig");
    }

    public DataRule setAuditConfig(String auditConfig) {
        this.set("auditConfig", auditConfig);
        return this;
    }

    public List<MetaModelVm> getModels() {
        return (List<MetaModelVm>) this.get("models");
    }

    public DataRule setModels(List<MetaModelVm> models) {
        this.set("models", models);
        return this;
    }

    public DataRule setReceiversList(String receiversList) {
        this.set("receiversList", receiversList);
        return this;
    }

    public String getEffectTimeStr() {
        return getStr("effectTimeStr");
    }

    public DataRule setEffectTimeStr(String effectTimeStr) {
        this.set("effectTimeStr", effectTimeStr);
        return this;
    }

    /**
     * 重写search方法用来显示列表展示模型数据
     * @param filter
     * @param properties
     * @param limit
     * @param offset
     * @param order
     * @return
     */
    @Override
    public List<DataRule> search(Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        List<DataRule> list = super.search(filter, properties, limit, offset, order);
        final MetaModelVm metaModelVm = new MetaModelVm();
        if (CollectionUtils.isNotEmpty(list)) {
            for (DataRule dataRule : list) {

                String ruleId = dataRule.getId();
                String modelStr = dataRule.getStr("modelIds");
                // 模型信息
                if (StringUtils.isNotBlank(modelStr)) {
                    List<String> modelIds = extractModelIds(modelStr);
                    List<MetaModelVm> metaModelVms = metaModelVm.loadNodesByModelIds(Filter.in("modelIds", modelIds));
                    dataRule.setModels(metaModelVms);
                }
                // 目标对象
                List<DataRuleReceiverRecord> receiverRecords = new DataRuleReceiverRecord()
                        .search(Filter.equal("rule", ruleId), Collections.singletonList("*"), 0, 0, null);
                if (CollectionUtils.isNotEmpty(receiverRecords)) {
                    List<String> receiversName = receiverRecords
                            .stream().map(DataRuleReceiverRecord::getReceiverName)
                            .filter(StringUtils::isNoneBlank)
                            .collect(Collectors.toList());
                    dataRule.setReceiversList(String.join(",", receiversName));
                }

                // 计算生效时间
                dataRule.setEffectTimeStr(calEffectTimeStr(dataRule));
            }
        }
        return list;
    }

    public String calEffectTimeStr(DataRule rule) {
        if (DataRuleConstants.EFFECT_TIME_NOT_LIMIT.equals(rule.getLimited())) {
            return "不限时";
        }
        if (rule.getEndTime() == null) {
            return "不限时";
        }
        if (rule.getStartTime() == null) {
            return "至" + DateFormatUtils.format(rule.getEndTime(), "yyyy-MM-dd HH:mm:ss");
        } else {
            return DateFormatUtils.format(rule.getStartTime(), "yyyy-MM-dd HH:mm:ss") + "至" + DateFormatUtils.format(rule.getEndTime(), "yyyy-MM-dd HH:mm:ss");
        }
    }

    /**
     * 获取modelIds：参数示例：[["base","base.rbac.Role"],["base","base.config_model"],["base","base.view_model"],["base","base.rbac.Permission"],["base","base.rbac_tenant"],["base","base.meta.MetaIdMap"],["base","base.base_data_source"],["base","base.data_model"],["base","base.rbac_login_model"],["base","base.meta.MetaProperty"],["base","base.buss_model"],["base","base.meta.MetaService"],["base","base.meta.MetaTreeData"],["base","base.ui.UiViewSeed"],["base","base.ui.UiView"],["base","base.meta.MetaAppStore"],["base","base.rbac.PasswordPolicy"],["base","base.rbac.CustomPermissions"],["base","base.rbac.UserLog"],["base","base.ops.InstalledService"],["base","base.rbac_user_setting"],["base","base.delete_flag_model"],["base","base.log.BaseLog"],["base","base.audit_model"],["base","base.rbac_token"],["base","base.version.VersionModel"],["base","base.rbac.Organization"],["base","base.meta.MetaProductLine"],["base","base.memory_model"],["base","base.meta.MetaAppStoreDependency"],["base","base.auth.AuthCheckJob"],["base","base.cache_model"],["base","base.define_model"],["base","base.meta.MetaAppDependency"],["base","base.meta.MetaAppCategory"],["base","base.meta.MetaModelData"],["base","base.meta.BaseFile"],["base","base.ui.UiFileSeed"],["base","base.auto_lock_model"],["base","base.meta.MetaModel"],["base","base.meta.MetaApp"],["base","base.rbac_user"],["base","base.meta.MetaAppDev"],["base","base.meta.MetaAttachment"],["base","base.rbac_security"],["base","base.tree_model"],["base","base.ui.UiMenu"]]
     * @param input
     * @return
     */

    public static List<String> extractModelIds(String input) {
        List<String> modelIds = new ArrayList<>();
        Pattern pattern = Pattern.compile("\\[\"[^\"]*\",\"([^\"]*)\"\\]");
        Matcher matcher = pattern.matcher(input);

        while (matcher.find()) {
            modelIds.add(matcher.group(1));
        }

        return modelIds;
    }
    /**
     * 删除规则后，状态下发给接收端，将状态修改为已失效
     *
     * @param ruleId
     */
    @MethodService(name = "deleteRule", description = "删除规则", auth = "deleteRule")
    public void deleteRule(String ruleId) {
        if (StringUtils.isNotBlank(ruleId)) {
            // 根据规则id查询发起端保存的接收端记录
            final DataRuleReceiverRecord record = new DataRuleReceiverRecord();
            List<DataRuleReceiverRecord> records = record.findByRule(ruleId);
            if (CollectionUtils.isNotEmpty(records)) {
                record.batchDeleteRecords(records);
            }
            getMeta().getModel().browse(ruleId).delete();
        }
    }

    @MethodService(description = "规则启用/禁用")
    public String updateEnabled(String ruleId, String isEnable) {
        if (StringUtils.isNotBlank(ruleId)) {
            DataRule dataRule = selectById(ruleId);
            dataRule.setIsEnable(isEnable);
            try {
                dataRule.update();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            // 根据ruleId查询授权列表，查询出审核状态为已通过的记录，并同步修改对应的启用状态
            List<Map<String, Object>> records = getMeta().get("ops_data_rule_receiver_record").search(Filter.AND(Filter.equal("rule", ruleId), Filter.equal("confirmStatus", DataRuleConfirmStatus.CONFIRMED)), Collections.singletonList("*"), 0, 0, null);
            List<DataRuleReceiverRecord> recordList = JsonConvert.toJavaList(records, DataRuleReceiverRecord.class);
            if (CollectionUtils.isNotEmpty(recordList)) {
                for (DataRuleReceiverRecord record : recordList) {
                    record.setIsEnabled(isEnable);
                    try {
                        record.update();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        }
        return BooleanString.TRUE.toString();
    }

    /**
     * 查找已经启用的数据规则端
     * @param ruleId 规则id
     * @return 已经启用的客户端
     */
    public Optional<Map<String,Object>> findEnabledDataRuleById(String ruleId) {
        //id = '1' and is_enable = '1' and (limited = '0' or (limited='1' and start_time <= CURRENT_TIMESTAMP and end_time > CURRENT_TIMESTAMP))
        List<Map<String,Object>> list = getMeta().get(this.getModelName()).search(
                Filter.AND(
                        Filter.equal("id", ruleId),
                        Filter.equal("isEnable", "1"),
                        Filter.OR(Filter.equal("limited", "0"),
                                Filter.AND(
                                Filter.equal("limited", "1"),
                                Filter.AND(
                                        Filter.lessOrEqual("startTime", new Date()),
                                        Filter.greater("endTime", new Date())
                                )
                            )
                        )),
                Collections.singletonList("*"), 1, 0, null);
        if(CollectionUtils.isEmpty(list)) {
            return Optional.empty();
        }
        return Optional.of(list.get(0));
    }

    /**
     * 包括appName，modelName，filter 以及 properties。
     * @param dataRule 规则
     * @return 模型的所有相关数据
     */
    @MethodService
    public List<Map<String, Object>> getAppModels(Map<String, Object> dataRule) {
        String modelIds = MapUtils.getString(dataRule, "modelIds");
        // 创建关系映射，提前保存好模型modelIds和appName的关系
        Map<String, List<String>> relationshipMap = createRelationshipMap(modelIds);
        // 创建model_ids集合
        List<String> modelIdsList = extractModelIds(modelIds);
        return new MetaModelVm().getModelByIds(modelIdsList);


    }

    /**
     * 创建映射关系，方便最后处理appName
     * @param modelIds modelIds字段的值
     * @return
     */
    @MethodService
    public static Map<String, List<String>> createRelationshipMap(String modelIds) {

        JSONArray jsonArray = JSON.parseArray(modelIds);
        Map<String, List<String>> relationshipMap = new HashMap<>();

        for (int i = 0; i < jsonArray.size(); i++) {
            JSONArray pair = jsonArray.getJSONArray(i);
            if (pair.size() >= 2) {
                String key = pair.getString(1);
                String value = pair.getString(0);

                // Check if the key already exists
                relationshipMap.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
            }
        }

        return relationshipMap;
    }


    /**
     * @param rs
     * @param values
     */
    @MethodService
    public boolean update(RecordSet rs, Map<String, Object> values) {
        String id = rs.getId();
        if (StringUtils.isNotBlank(id)) {
            List<DataRuleReceiverRecord> records = new DataRuleReceiverRecord().search(Filter.equal("rule", id), Collections.singletonList("*"), 0, 0, null);
            if (CollectionUtils.isNotEmpty(records)) {
                final DataRuleReceiverRecord record = new DataRuleReceiverRecord();
                record.batchDeleteRecords(records);
            }
            getMeta().get(getModelName()).browse(rs.getIds()).callSuper(DataRule.class, "update", values);
        }
        return true;
    }



    public static DataRule instance() {
        return new DataRule();
    }

    public boolean isWithinEffectiveTime(Timestamp now) {
        boolean isEffective = true;
        if (NOT_TIME_LIMIT.equals(getLimited())) {
            return isEffective;
        }

        if (getStartTime() != null && now.before(getStartTime())) {
                isEffective = false;
        }

        if (getEndTime() != null && now.after(getEndTime())) {
                isEffective = false;
        }

        return isEffective;
    }
}

