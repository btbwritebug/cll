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
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.IdGenerator;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.JoinColumn;
import com.sie.snest.sdk.annotation.orm.ManyToOne;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import com.sie.snest.sdk.db.DbUtils;
import io.vavr.control.Try;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.sql.Timestamp;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Kris
 */
@Model(tableName = "ops_data_rule_receiver_record", name = "ops_data_rule_receiver_record",
        displayName = "规则接收端记录")
@Slf4j
public class DataRuleReceiverRecord extends BaseModel<DataRuleReceiverRecord> {

    @ManyToOne
    @JoinColumn
    private DataRule rule;

    @Property(displayName = "接收端名称", store = false)
    private String receiverName;

    @Property(displayName = "接收端别名", store = false)
    private String receiverAlias;

    @Property(displayName = "接收端")
    private String receiver;

    @Property(displayName = "审批状态")
    @Selection(
            values = {
                    @Option(value = DataRuleConfirmStatus.CONFIRMED, label = "已审批"),
                    @Option(value = DataRuleConfirmStatus.UNCONFIRMED, label = "未审批"),
                    @Option(value = DataRuleConfirmStatus.REJECTED, label = "已拒绝")
            }
    )
    private String confirmStatus;

    /**
     * 0:禁用(默认);1:启用
     */
    @Property(displayName = "启用状态")
    private String isEnabled;

    @MethodService(name = DataRuleReceiverRecordProxy.PUB_UPDATE_CONFIRM_STATUS, description = "更新审批状态", auth = "updateConfirmStatus")
    public void updateConfirmStatus(UpdateConfirmStatusRequest request) {
        if (request == null || StringUtils.isBlank(request.getReceiverRecordId())) {
            throw new IllegalArgumentException("更新审批状态出错，参数不能为空");
        }

        DataRuleReceiverRecord receiverRecord = selectById(request.getReceiverRecordId());
        if (receiverRecord == null) {
            throw new IllegalArgumentException("更新审批状态出错，接收端记录不存在");
        }

        if (DataRuleConfirmStatus.CONFIRMED.equals(request.getConfirmStatus())
        || DataRuleConfirmStatus.REJECTED.equals(request.getConfirmStatus())) {
            receiverRecord.setConfirmStatus(request.getConfirmStatus());
            receiverRecord.update();
        }
    }

    @MethodService(name = "testQuerySenderInfo", description = "查询发送端信息", auth = "testQuerySenderInfo")
    public QuerySenderInfoResponse testQuerySenderInfo(String recordId) {
        DataRuleReceiverRecord receiverRecord = selectById(recordId);
        if (receiverRecord == null) {
            throw new IllegalArgumentException("查询发送端信息出错，接收端记录不存在");
        }
        return querySenderInfoOfReceiver(receiverRecord).get();
    }

    /**
     * 查询对于接收端来说，发送端的信息
     * @param record 接收端记录
     * @return 发送端信息
     */
    public Try<QuerySenderInfoResponse> querySenderInfoOfReceiver(DataRuleReceiverRecord record) {
        Optional<DataReceiver> receiverOpt = new DataReceiver().findById(record.getReceiver());
        if (!receiverOpt.isPresent()) {
            throw new IllegalArgumentException("查询接收端信息出错，接收端不存在：" + record.getReceiver());
        }
        DataReceiver dataReceiver = receiverOpt.get();
        return new DataRuleReceiverSideProxy(dataReceiver.getAddress())
                .querySenderInfo(record.getRuleId());
    }

    private static void queryReceiverNameAndConfirmStatus(DataRuleReceiverRecord r, DataReceiver dataReceiver, Collection<String> properties) {
        r.setReceiverName(dataReceiver.getName());
        r.setReceiverAlias(dataReceiver.getAlias());

        if (!properties.contains("confirmStatus")) {
            return;
        }
        if (DataRuleConfirmStatus.UNCONFIRMED.equals(r.getConfirmStatus())) {
            String ruleId = r.getRule().getId();
            new DataRuleReceiverSideProxy(dataReceiver.getAddress())
                    .queryReceiverConfirmStatus(new QueryReceiverConfirmStatusRequest(ruleId))
                    .onSuccess(confirmStatus -> {
                        if (DataRuleConfirmStatus.CONFIRMED.equals(confirmStatus) || DataRuleConfirmStatus.REJECTED.equals(confirmStatus)) {
                            r.setConfirmStatus(confirmStatus);
                            r.update();
                        }
                    })
                    .onFailure(e -> log.error("查询接收端审批状态失败，边端名称：{}，边端地址：{}"
                            , dataReceiver.getName(), dataReceiver.getAddress(), e));
        }
    }

    @MethodService
    @Override
    public List<DataRuleReceiverRecord> search(Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        @SuppressWarnings("unchecked")
        List<DataRuleReceiverRecord> result = DbUtils.search(filter, new ArrayList<>(properties), limit, offset, order, DataRuleReceiverRecord.class);

        result.forEach(r -> {
            String receiverId = r.getReceiver();
            Optional<DataReceiver> receiverOpt = new DataReceiver().findById(receiverId);
            receiverOpt.ifPresent(dataReceiver -> queryReceiverNameAndConfirmStatus(r, dataReceiver, properties));
        });

        return result;
    }

    @MethodService(description = "删除接收端", auth = "deleteRecord")
    public boolean deleteRecord(String id) {
        DataRuleReceiverRecord receiverRecord = selectById(id);
        if (receiverRecord == null) {
            return true;
        }
        receiverRecord.delete();
        return true;
    }

    @MethodService(name = DataRuleReceiverRecordProxy.PUB_QUERY_ENABLE_STATUS, description = "查询接收端启用状态", auth = "pubQueryEnableStatus")
    public String pubQueryEnableStatus(String recordId) {
        if (recordId == null) {
            throw new IllegalArgumentException("查询接收端启用状态出错，参数不能为空");
        }
        DataRuleReceiverRecord receiverRecord = selectById(recordId);
        if (receiverRecord == null) {
            return DataRuleEnableStatus.DELETED;
        }
        DataRule dataRule = new DataRule().selectById(receiverRecord.getRuleId());
        if (dataRule == null) {
            return DataRuleEnableStatus.DELETED;
        }
        if (!dataRule.isWithinEffectiveTime(new Timestamp(new Date().getTime()))) {
            return DataRuleEnableStatus.DELETED;
        }
        return DataRuleConstants.ENABLE.equals(receiverRecord.getIsEnabled())
                ? DataRuleEnableStatus.ENABLED : DataRuleEnableStatus.DISABLED;
    }

    @MethodService(description = "保存接收端", auth = "saveReceivers")
    public boolean saveReceivers(String ruleId, List<String> receiverIds) {
        // 只能保存新增的，不能保存已经有的
        List<DataRuleReceiverRecord> dbRecords = findByRule(ruleId);
        List<DataRuleReceiverRecord> newReceiverRecords = receiverIds.stream()
                .filter(r -> dbRecords.stream().noneMatch(d -> d.getReceiver().equals(r)))
                .map(r -> {
                    DataRuleReceiverRecord newRecord = new DataRuleReceiverRecord()
                            .setRule(ruleId)
                            .setReceiver(r)
                            .setConfirmStatus(DataRuleConfirmStatus.UNCONFIRMED)
                            .setIsEnabled(DataRuleConstants.DISABLE);
                    newRecord.setId(IdGenerator.nextId());
                    return newRecord;
                })
                .collect(Collectors.toList());
        batchCreate(newReceiverRecords);
        // 对于新增的，同时下发到接收端
        newReceiverRecords.forEach(r -> new DataRuleReceiverRecord().send(r.getId()));
        return true;
    }

    @MethodService(description = "下发到接收端", auth = "resend")
    public boolean resend(String[] ids) {
        if (ids == null) {
            return true;
        }
        for (String id : ids) {
            send(id);
        }
        return true;
    }

    @MethodService(description = "下发到接收端", auth = "send")
    public boolean send(String id) {
        DataRuleReceiverRecord receiverRecord = selectById(id);
        if (receiverRecord == null) {
            return true;
        }

        receiverRecord.setConfirmStatus(DataRuleConfirmStatus.UNCONFIRMED);
        receiverRecord.update();

        DataRule dataRule = receiverRecord.getRule();
        if (dataRule == null) {
            return true;
        }

        Optional<DataReceiver> dataReceiverOpt = new DataReceiver().findById(receiverRecord.getReceiver());
        if (!dataReceiverOpt.isPresent()) {
            throw new IllegalStateException("下发规则到接收端出错，接收端不存在：" + receiverRecord.getReceiver());
        }

        DataReceiver dataReceiver = dataReceiverOpt.get();

        if (!dataReceiver.isConfirmed()) {
            throw new IllegalStateException("下发规则到接收端出错，接收端未注册：" + dataReceiver.getName());
        }

        ReceivedRuleRequest request = new ReceivedRuleRequest();
        String senderType;
        String applicationId = null;
        if (DataReceiver.RECEIVER_TYPE_CLOUD.equals(dataReceiver.getType())) {
            senderType = DataReceiver.RECEIVER_TYPE_EDGE;
            CloudRegistration cloudRegistration = new CloudRegistration().findOnlyOne();
            if (cloudRegistration == null) {
                throw new IllegalArgumentException("下发规则到接收端出错，云端注册信息不存在：" + dataReceiver.getId());
            }
            applicationId = cloudRegistration.getId();
        } else {
            senderType = DataReceiver.RECEIVER_TYPE_CLOUD;
        }
        request.setId(dataRule.getId());
        request.setSenderType(senderType);
        request.setApplicationId(applicationId);
        request.setRuleName(dataRule.getRuleName());
        request.setRuleDescription(dataRule.getRuleDescription());
        request.setRuleCode(dataRule.getRuleCode());
        request.setModel(dataRule.getModel());
        request.setManualSync(dataRule.getManualSync());
        request.setScheduledSync(dataRule.getScheduledSync());
        request.setRealTimeSync(dataRule.getRealTimeSync());
        request.setDistributionRange(dataRule.getDistributionRange());
        request.setIssueMethod(dataRule.getIssueMethod());
        request.setSyncField(dataRule.getSyncField());
        request.setScope(dataRule.getScope());
        request.setLimited(dataRule.getLimited());
        request.setStartTime(dataRule.getStartTime());
        request.setEndTime(dataRule.getEndTime());
        request.setReceiverStrategy(dataRule.getReceiverStrategy());
        request.setConflictResolution(dataRule.getConflictResolution());
        request.setExceptionHandling(dataRule.getExceptionHandling());
        request.setBackupSetting(dataRule.getBackupSetting());
        request.setRetryTimes(dataRule.getRetryTimes());
        request.setRetryInterval(dataRule.getRetryInterval());
        request.setVersion(dataRule.getVersion());
        request.setAuditConfig(dataRule.getAuditConfig());
        request.setModelIds(dataRule.getModelIds());
        request.setReceiverRecordId(receiverRecord.getId());
        new DataRuleReceiverSideProxy(dataReceiver.getAddress()).sendDataRuleToReceiver(request)
                .getOrElseThrow(e -> new IllegalArgumentException("下发规则到接收端出错，边端名称：" + dataReceiver.getName(), e));
        return true;
    }

    // getter / setter

    public DataRule getRule() {
        return (DataRule) this.get("rule");
    }

    public String getRuleId() {
        return getStr("rule");
    }

    public DataRuleReceiverRecord setRule(DataRule rule) {
        this.set("rule", rule);
        return this;
    }

    public DataRuleReceiverRecord setRule(String rule) {
        this.set("rule", rule);
        return this;
    }

    public String getReceiver() {
        return getStr("receiver");
    }

    public DataRuleReceiverRecord setReceiver(String receiver) {
        this.set("receiver", receiver);
        return this;
    }

    public String getConfirmStatus() {
        return getStr("confirmStatus");
    }

    public DataRuleReceiverRecord setConfirmStatus(String confirmStatus) {
        this.set("confirmStatus", confirmStatus);
        return this;
    }

    public String getReceiverName() {
        return getStr("receiverName");
    }

    public DataRuleReceiverRecord setReceiverName(String receiverName) {
        this.set("receiverName", receiverName);
        return this;
    }

    public String getReceiverAlias() {
        return getStr("receiverAlias");
    }

    public DataRuleReceiverRecord setReceiverAlias(String receiverAlias) {
        this.set("receiverAlias", receiverAlias);
        return this;
    }

    public String getIsEnabled() {
        return getStr("isEnabled");
    }

    public boolean isEnabled() {
        return DataRuleConstants.ENABLE.equals(getIsEnabled());
    }

    public DataRuleReceiverRecord setIsEnabled(String isEnabled) {
        this.set("isEnabled", isEnabled);
        return this;
    }

    /**
     * 批量删除接收端记录
     *
     * @param records
     */
    public void batchDeleteRecords(List<DataRuleReceiverRecord> records) {
        if (CollectionUtils.isNotEmpty(records)) {
            records.forEach(r -> deleteRecord(r.getId()));
        }
    }

    /**
     * 找到对应的已经启用的接收端，
     * @return 返回DataReceiver对象，并增加myAddress地址。
     */
    public List<Map<String,Object>> findEnableDataReceiversByRuleId(String ruleId) {
        List<Map<String,Object>> result = new ArrayList<>();
        List<Map<String,Object>> list = getMeta().get(this.getModelName()).search(
                Filter.AND(Filter.equal("rule", ruleId),Filter.equal("isEnabled", "1")),Collections.singletonList("*"), 0, 0, null);
        for(Map<String,Object> record : list) {
            String receiverId = MapUtils.getString(record, "receiver");
            Optional<DataReceiver> receiverOpt = new DataReceiver().findById(receiverId);
            if(receiverOpt.isPresent()) {
                Map<String,Object> dataReceiverMap = new HashMap<>();
                DataReceiver dataReceiver = receiverOpt.get();
                if (!dataReceiver.isConfirmed()) {
                    continue;
                }
                //填充规则
                dataReceiverMap.put("id",dataReceiver.getId());
                dataReceiverMap.put("name",dataReceiver.getName());
                dataReceiverMap.put("alias",dataReceiver.getAlias());
                dataReceiverMap.put("address",dataReceiver.getAddress());
                //通过接收端获取发送端地址
                Try<QuerySenderInfoResponse> senderInfo = new DataRuleReceiverSideProxy(dataReceiver.getAddress())
                        .querySenderInfo(ruleId);
                dataReceiverMap.putAll(JsonConvert.toMap(dataReceiver));
                senderInfo.onSuccess(senderInfoResponse -> {
                    dataReceiverMap.put("myAddress",senderInfoResponse.getAddress());
                });
                result.add(dataReceiverMap);
            }
        }
        return result;
    }

    /**
     * 根据规则id获取接收端记录
     * @param ruleId
     * @return
     */
    public List<DataRuleReceiverRecord> findByRule(String ruleId) {
        return search(Filter.equal("rule", ruleId), Collections.singletonList("*"), 0, 0, null);
    }

    public static DataRuleReceiverRecord instance() {
        return new DataRuleReceiverRecord();
    }
}
