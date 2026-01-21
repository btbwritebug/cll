package com.sie.snest.cloudedge.model.datasync;

import com.sie.snest.cloudedge.constant.EnumConfirmStatus;
import com.sie.snest.cloudedge.model.CloudRegistration;
import com.sie.snest.cloudedge.model.EdgeRegistration;
import com.sie.snest.cloudedge.model.datasync.dto.QueryValidReceiverResponse;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Kris
 */
@Model(name = "ops_data_receiver", tableName = "ops_data_receiver", displayName = "数据同步接收端", isAutoLog = Bool.True)
public class DataReceiver extends BaseModel<DataReceiver> {


    public static final String RECEIVER_TYPE_CLOUD = "cloud";
    public static final String RECEIVER_TYPE_EDGE = "edge";
    public static final String CLOUD_NAME = "云端";

    @Property(displayName = "名称")
    private String name;

    @Property(displayName = "别名")
    private String alias;

    @Property(displayName = "类型")
    @Selection(values = {
            @Option(value = RECEIVER_TYPE_CLOUD, label = "云端"),
            @Option(value = RECEIVER_TYPE_EDGE, label = "云端")
    })
    private String type;

    @Property(displayName = "边端ID")
    private String applicationId;

    @Property(displayName = "地址")
    private String address;

    public static @NotNull String buildId(String type, String id) {
        return String.join("_", type, id);
    }

    /**
     * 检查接收端是否已经注册
     * @return 已注册返回true，否则返回false
     */
    public boolean isConfirmed() {
        if (RECEIVER_TYPE_CLOUD.equals(getType())) {
            CloudRegistration cloudRegistration = new CloudRegistration().findOnlyOne();
            return cloudRegistration.isConfirmed();
        } else {
            Optional<EdgeRegistration> edgeRegistration = new EdgeRegistration()
                    .findByApplicationId(getApplicationId());
            return edgeRegistration.isPresent() && edgeRegistration.get().isConfirmed();
        }
    }

    public Optional<DataReceiver> findById(String id) {
        if (StringUtils.isBlank(id)) {
            return Optional.empty();
        }
        String[] arr = id.split("_");
        String receiverType = arr[0];
        String cloudIdOrApplicationId = arr[1];
        if (RECEIVER_TYPE_CLOUD.equals(receiverType)) {
            CloudRegistration cloudRegistration = new CloudRegistration()
                    .selectById(cloudIdOrApplicationId);
            if (cloudRegistration == null) {
                return Optional.empty();
            }
            return Optional.of(receiverOfCloud(cloudRegistration));
        } else {
            Optional<EdgeRegistration> edgeRegistration = new EdgeRegistration()
                    .findByApplicationId(cloudIdOrApplicationId);
            return edgeRegistration.map(DataReceiver::receiverOfEdge);
        }
    }

    @MethodService(description = "获取所有接收端")
    public List<QueryValidReceiverResponse> listValidReceivers(String ruleId) {
        List<DataReceiver> receivers = new ArrayList<>();
        CloudRegistration cloudRegistration = new CloudRegistration().findOnlyOne();
        if (cloudRegistration.isConfirmed()) {
            receivers.add(receiverOfCloud(cloudRegistration));
        }

        List<EdgeRegistration> edgeRegistrations = new EdgeRegistration()
                .search(new Filter(), Collections.singletonList("*"), 0, 0, null);
        for (EdgeRegistration edgeRegistration : edgeRegistrations) {
            if (edgeRegistration.isConfirmed()) {
                receivers.add(receiverOfEdge(edgeRegistration));
            }
        }

        Set<String> grantReceivers = new HashSet<>();

        // 过滤掉已授权的接收端
        if (StringUtils.isNotBlank(ruleId)) {
            grantReceivers = new DataRuleReceiverRecord().findByRule(ruleId)
                    .stream().map(DataRuleReceiverRecord::getReceiver)
                    .collect(Collectors.toSet());
        }
        Set<String> finalGrantReceivers = grantReceivers;
        return receivers.stream()
                .map(r -> {
                    QueryValidReceiverResponse res = new QueryValidReceiverResponse();
                    res.setId(r.getId());
                    res.setAddress(r.getAddress());
                    res.setType(r.getType());
                    res.setAlias(r.getAlias());
                    res.setName(r.getName());
                    res.setApplicationId(r.getApplicationId());
                    res.setSelected(finalGrantReceivers.contains(r.getId()));
                    return  res;
                })
                .collect(Collectors.toList());
    }

    private static @NotNull DataReceiver receiverOfEdge(EdgeRegistration edgeRegistration) {
        DataReceiver receiver = new DataReceiver();
        receiver.setName(edgeRegistration.getProjectName());
        receiver.setType(RECEIVER_TYPE_EDGE);
        receiver.setAlias(edgeRegistration.getEdgeAlias());
        receiver.setApplicationId(edgeRegistration.getApplicationId());
        receiver.setAddress(edgeRegistration.getEdgeAddress());
        receiver.setId(buildId(RECEIVER_TYPE_EDGE, edgeRegistration.getApplicationId()));
        return receiver;
    }

    private static @NotNull DataReceiver receiverOfCloud(CloudRegistration cloudRegistration) {
        DataReceiver receiver = new DataReceiver();
        receiver.setName(CLOUD_NAME);
        receiver.setAlias(CLOUD_NAME);
        receiver.setType(RECEIVER_TYPE_CLOUD);
        receiver.setAddress(cloudRegistration.getCloudAddress());
        receiver.setId(buildId(RECEIVER_TYPE_CLOUD, cloudRegistration.getId()));
        return receiver;
    }

    // getter / setter

    public String getName() {
        return getStr("name");
    }

    public DataReceiver setName(String name) {
        this.set("name", name);
        return this;
    }

    public String getType() {
        return getStr("type");
    }

    public DataReceiver setType(String type) {
        this.set("type", type);
        return this;
    }

    public String getApplicationId() {
        return getStr("applicationId");
    }

    public DataReceiver setApplicationId(String applicationId) {
        this.set("applicationId", applicationId);
        return this;
    }

    public String getAddress() {
        return getStr("cloudAddress");
    }

    public DataReceiver setAddress(String address) {
        this.set("cloudAddress", address);
        return this;
    }

    public String getAlias() {
        return getStr("alias");
    }

    public DataReceiver setAlias(String alias) {
        this.set("alias", alias);
        return this;
    }
}
