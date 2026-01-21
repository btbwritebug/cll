package com.sie.snest.cloudedge.model;


import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.constant.EnumConfirmStatus;
import com.sie.snest.cloudedge.constant.EnumConnectionStatus;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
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
import com.sie.snest.sdk.annotation.validate.Validate;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @Description 边端注册信息，在云端进行维护
 * @Author kinven
 * @Date 2024/1/31 17:26
 */
@Model(name = "ops_edge_registration", tableName = "ops_edge_registration", type  = Model.ModelType.Buss, displayName = "边端注册信息@云端", description = "维护边端的信息", isAutoLog = Bool.True)
public class EdgeRegistration extends BaseModel<EdgeRegistration> {
    private final static Logger log = LoggerFactory.getLogger(EdgeRegistration.class);
    /**
     * 申请ID：边端生成（不可编辑）
     */
    @Property(displayName = "申请ID")
    private String applicationId;

    /**
     * 项目名称
     */
    @Property(displayName = "项目名称", displayForModel = true)
    @Validate.Pattern(regexp = "^[A-Za-z][A-Za-z0-9-]*$")
    @Validate.Unique
    private String projectName;

    /**
     * 边端项目名称（不可编辑）
     */
    @Property(displayName = "边端项目名称", readonly = true)
    private String edgeProjectName;

    /**
     * 项目描述
     */
    @Property(displayName = "项目描述", length = 2048)
    private String projectDescription;

    /**
     * 边端项目描述（不可编辑）
     */
    @Property(displayName = "边端项目描述", length = 2048, readonly = true)
    private String edgeProjectDescription;

    /**
     * 边端地址（不可编辑）
     */
    @Property(displayName = "边端地址", readonly = true)
    private String edgeAddress;

    /**
     * 边端别名（不可编辑）
     */
    @Property(displayName = "边端别名", readonly = true,length = 20)
    private String edgeAlias;

    /**
     * 联系人（不可编辑）
     */
    @Property(displayName = "联系人", readonly = true)
    private String contactPerson;

    /**
     * 联系电话（不可编辑）
     */
    @Property(displayName = "联系电话", readonly = true)
    private String contactPhone;

    /**
     * 边端版本
     */
    @Property(displayName = "边端版本")
    private String edgeVersion;

    @Property(displayName = "边端部署方式")
    @Selection(values = {
            @Option(label = "开发模式", value = "DEV"),
            @Option(label = "单机模式", value = "SINGLE"),
            @Option(label = "分布式模式", value = "DISTRIBUTED"),
            @Option(label = "高可用模式", value = "HIGHAVAILABLE"),
    })
    private String edgeDeployType;
    /**
     * 确认状态
     */
    @Property(displayName = "注册状态")
    @Selection(values = {
            @Option(label = "待注册", value = "WAITING_APPROVAL"),
            @Option(label = "已注册", value = "REGISTERED"),
            @Option(label = "已失效", value = "INVALID")
    })
    private String confirmStatus;

    /**
     * 连接状态
     */
    @Property(displayName = "网络状态")
    @Selection(values = {
            @Option(label = "已连接", value = "NORMAL"),
            @Option(label = "未连接", value = "DISCONNECTED")
    })
    private String connectionStatus;

    /**
     * 边端前端地址，页面不显示
     */
    @Property(displayName = "边端前端地址")
    private String edgeProjectUrl;


    public String getApplicationId() {
        return this.getStr("applicationId");
    }

    public void setApplicationId(String applicationId) {
        this.set("applicationId", applicationId);
    }

    public String getProjectName() {
        return this.getStr("projectName");
    }

    public void setProjectName(String projectName) {
        this.set("projectName", projectName);
    }

    public String getEdgeProjectName() {
        return this.getStr("edgeProjectName");
    }

    public void setEdgeProjectName(String edgeProjectName) {
        this.set("edgeProjectName", edgeProjectName);
    }

    public String getProjectDescription() {
        return this.getStr("projectDescription");
    }

    public void setProjectDescription(String projectDescription) {
        this.set("projectDescription", projectDescription);
    }

    public String getEdgeProjectDescription() {
        return this.getStr("edgeProjectDescription");
    }

    public void setEdgeProjectDescription(String edgeProjectDescription) {
        this.set("edgeProjectDescription", edgeProjectDescription);
    }

    public String getEdgeAddress() {
        return this.getStr("edgeAddress");
    }

    public void setEdgeAddress(String edgeAddress) {
        this.set("edgeAddress", edgeAddress);
    }

    public String getEdgeAlias() {
        return this.getStr("edgeAlias");
    }

    public void setEdgeAlias(String edgeAlias) {
        this.set("edgeAlias", edgeAlias);
    }

    public String getContactPerson() {
        return this.getStr("contactPerson");
    }

    public void setContactPerson(String contactPerson) {
        this.set("contactPerson", contactPerson);

    }

    public String getContactPhone() {
        return this.getStr("contactPhone");
    }

    public void setContactPhone(String contactPhone) {
        this.set("contactPhone", contactPhone);
    }

    public String getEdgeDeployType() {
        return this.getStr("edgeDeployType");
    }

    public void setEdgeDeployType(String edgeDeployType) {
        this.set("edgeDeployType", edgeDeployType);
    }

    public String getEdgeVersion() {
        return this.getStr("edgeVersion");
    }


    public void setEdgeVersion(String edgeVersion) {
        this.set("edgeVersion", edgeVersion);
    }

    public String getConfirmStatus() {
        return this.getStr("confirmStatus");
    }

    public void setConfirmStatus(String confirmStatus) {
        this.set("confirmStatus", confirmStatus);

    }

    public String getConnectionStatus() {
        return this.getStr("connectionStatus");
    }

    public void setConnectionStatus(String connectionStatus) {
        this.set("connectionStatus", connectionStatus);

    }

    public String getEdgeProjectUrl() {
        return this.getStr("edgeProjectUrl");
    }

    public void setEdgeProjectUrl(String edgeProjectUrl) {
        this.set("edgeProjectUrl", edgeProjectUrl);
    }

    public static EdgeRegistration instance() {
        return new EdgeRegistration();
    }

    @MethodService(name = "search_edge", description = "搜索方法", auth = "search")
    public List<EdgeRegistration> searchEdge(RecordSet rs, Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        if (StringUtils.isBlank(order)) {
            order = "update_date desc";
        }
        List<EdgeRegistration> edgeRegistrationList = super.search(filter, properties, limit, offset, order);

        edgeRegistrationList.forEach(obj -> {
            if (obj != null && StringUtils.isNotBlank(obj.getEdgeAddress()) && !EnumConfirmStatus.INVALID.name().equals(obj.getConfirmStatus())) {
                testConnection(obj);
            }
        });
        return edgeRegistrationList;
    }

    /**
     * 测试连接，不存数据库
     *
     * @param edgeRegistration
     */
    private void testConnection(EdgeRegistration edgeRegistration) {
        boolean isConnected = JsonRpcClientUtil.checkHealth(edgeRegistration.getEdgeAddress());
        if (isConnected) {
            edgeRegistration.setConnectionStatus(EnumConnectionStatus.NORMAL.name());
        } else {
            edgeRegistration.setConnectionStatus(EnumConnectionStatus.DISCONNECTED.name());
        }
    }

    @MethodService(name = "confirm", description = "确认边端注册申请", auth = "update")
    public String confirm(RecordSet rs) {
        String applicationId = getApplicationId(rs);
        EdgeRegistration edgeRegistration = findEdgeRegistration(applicationId);
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeRegistration.getEdgeAddress(), new CloudRegistration());

        confirmEdgeRegistration(edgeRegistration, rs, edgeProxy);
        return updateDatabaseAndCloudStatus(edgeRegistration, rs, applicationId, 1, edgeProxy);
    }

    @MethodService(name = "disconnect", description = "断开连接", auth = "update")
    public String disconnect(RecordSet rs) {
        // 1. 查询当前行的 EdgeRegistrationInfo
        String applicationId = getApplicationId(rs);
        EdgeRegistration edgeRegistration = findEdgeRegistration(applicationId);
        // 创建边端代理
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeRegistration.getEdgeAddress(), new CloudRegistration());
        if (!edgeProxy.connect()) {
            throw new IllegalArgumentException("网络连接失败");
        }
        if (StringUtils.equals(edgeRegistration.getConfirmStatus(), EnumConfirmStatus.WAITING_APPROVAL.name())) {
            throw new IllegalArgumentException("状态已经为待注册");
        }
        edgeRegistration.setConfirmStatus(EnumConfirmStatus.WAITING_APPROVAL.name());
        // 3. 保存到数据库
        return updateDatabaseAndCloudStatus(edgeRegistration, rs, applicationId, 2, edgeProxy);
    }

    /**
     * 通过申请ID
     *
     * @param applicationId 申请ID
     * @return 对应的实例
     */
    @MethodService(name = "getByApplicationId", description = "通过申请ID查询边端信息", auth = "read")
    public EdgeRegistration getByApplicationId(String applicationId) {
        if (StringUtils.isEmpty(applicationId)) {
            throw new IllegalArgumentException("边端申请ID不能为空");
        }
        List<EdgeRegistration> list = super.search(Filter.equal("applicationId", applicationId), Collections.singletonList("*"), 1, 0, null);
        if (CollectionUtils.isEmpty(list)) {
            throw new IllegalArgumentException(String.format("没有找到边端申请ID为%s的记录", applicationId));
        }
        return list.get(0);
    }

    public Optional<EdgeRegistration> findByApplicationId(String applicationId) {
        if (StringUtils.isEmpty(applicationId)) {
            return Optional.empty();
        }
        List<EdgeRegistration> list = super.search(Filter.equal("applicationId", applicationId),
                Collections.singletonList("*"), 1, 0, null);
        if (CollectionUtils.isEmpty(list)) {
            return Optional.empty();
        }
        return Optional.of(list.get(0));
    }

    public List<EdgeRegistration> findListByApplicationIds(List<String> applicationIdList) {
        if (CollectionUtils.isEmpty(applicationIdList)) {
            throw new IllegalArgumentException("边端申请ID不能为空");
        }
        List<EdgeRegistration> list = super.search(Filter.in("applicationId", applicationIdList), Collections.singletonList("*"), 0, 0, null);
        if (CollectionUtils.isEmpty(list)) {
            throw new IllegalArgumentException(String.format("没有找到边端申请ID为%s的记录", StringUtils.join(applicationIdList, Constants.COMMA)));
        }
        return list;
    }


    public String delete(RecordSet rs) {
        List<String> ids = Arrays.asList(rs.getIds());
        // 根据id查询数据
        List<EdgeRegistration> edgeRegistrationList = super.search(Filter.in("id", ids), Collections.singletonList("*"), 0, 0, null);
        if (CollectionUtils.isNotEmpty(edgeRegistrationList)) {
            for (EdgeRegistration edgeRegistration : edgeRegistrationList) {
                if (StringUtils.equals(edgeRegistration.getConfirmStatus(), EnumConfirmStatus.REGISTERED.name())) {
                    log.error("边端项目{}已经注册到云端，不允许删除", edgeRegistration.getEdgeProjectName());
                    throw new IllegalArgumentException("边端项目" + edgeRegistration.getEdgeProjectName() + "已经注册到云端，不允许删除");
                }
                edgeRegistration.delete();
            }
        }
        return "success";
    }

    /**
     * 公开的方法注册信息
     *
     * @param rs
     */
    @MethodService(name = "pub_register", description = "注册边端信息至云端(代理)", auth = "update")
    public EdgeRegistration pubRegister(RecordSet rs) {
        List<EdgeRegistration> list = super.search(Filter.equal("applicationId", rs.getMeta().getArgumentStr("applicationId", null))
                , Collections.singletonList("*"), 0, 0, null
        );
        EdgeRegistration edgeRegistration;
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(rs.getMeta().getArgumentStr("edgeAddress", ""), CloudRegistration.instance());
        boolean edgeConnect = edgeProxy.connect();
        //存在记录
        if (null != list && !list.isEmpty()) {
            edgeRegistration = list.get(0);
            convertEdgeRegistration(rs, edgeRegistration);
            //调整连接状态
            edgeRegistration.setConnectionStatus(edgeConnect ? EnumConnectionStatus.NORMAL.name() : EnumConnectionStatus.DISCONNECTED.name());
            rs.browse(edgeRegistration.getStr("id"))
                    .callSuper(EdgeRegistration.class, "update", edgeRegistration);
        } else {
            edgeRegistration = new EdgeRegistration();
            convertEdgeRegistration(rs, edgeRegistration);
            //调整连接状态
            edgeRegistration.setConnectionStatus(edgeConnect ? EnumConnectionStatus.NORMAL.name() : EnumConnectionStatus.DISCONNECTED.name());
            edgeRegistration.create();
        }
        String edgeAddress = edgeRegistration.getEdgeAddress();
        // 检查是否存在旧数据，如果有旧数据直接作废掉
        List<EdgeRegistration> oldList = super.search(Filter.AND(Filter.equal("edgeAddress", edgeAddress), Filter.notEqual("confirmStatus", "INVALID"), Filter.notEqual("applicationId", rs.getMeta().getArgumentStr("applicationId", null))),
                Collections.singletonList("*"), 0, 0, null);
        if (CollectionUtils.isNotEmpty(oldList)) {
            for (EdgeRegistration edge : oldList) {
                Map<String, Object> args = new HashMap<>();
                args.put("id", edge.getId());
                args.put("confirmStatus", EnumConfirmStatus.INVALID.name());
                rs.browse(edge.getId()).callSuper(EdgeRegistration.class, "update", args);
            }
        }
        return edgeRegistration;
    }

    /**
     * 不受权限控制的公开方法搜索
     *
     * @param filter     过滤器
     * @param properties 多个属性
     * @param limit      limit
     * @param offset     offset
     * @param order      order
     * @return 实体信息
     */
    @MethodService(name = "pub_search", description = "搜索方法(代理)", auth = "search")
    public List<EdgeRegistration> pubSearch(@BaseService.Spec(doc = "过滤器") Filter filter,
                                            @BaseService.Spec(doc = "多个属性") List<String> properties,
                                            @BaseService.Spec(doc = "limit") Integer limit,
                                            @BaseService.Spec(doc = "offset") Integer offset,
                                            @BaseService.Spec(doc = "order") String order) {

        return super.search(filter, properties, limit, offset, order);
    }

    /**
     * 通过记录转换为更新模型
     *
     * @param rs               边端填写的信息
     * @param edgeRegistration 云端注册信息
     */
    private void convertEdgeRegistration(RecordSet rs, EdgeRegistration edgeRegistration) {
        edgeRegistration.set("applicationId", rs.getMeta().getArgumentStr("applicationId", null));
        edgeRegistration.set("edgeProjectName", rs.getMeta().getArgumentStr("edgeProjectName", null));
        edgeRegistration.set("edgeProjectDescription", rs.getMeta().getArgumentStr("edgeProjectDescription", null));
        edgeRegistration.set("contactPerson", rs.getMeta().getArgumentStr("contactPerson", null));
        edgeRegistration.set("contactPhone", rs.getMeta().getArgumentStr("contactPhone", null));
        edgeRegistration.set("edgeAddress", rs.getMeta().getArgumentStr("edgeAddress", null));
        edgeRegistration.set("edgeAlias", rs.getMeta().getArgumentStr("edgeAlias", null));
        edgeRegistration.set("edgeVersion", rs.getMeta().getArgumentStr("edgeVersion", null));
        edgeRegistration.set("edgeDeployType", rs.getMeta().getArgumentStr("edgeDeployType", null));
        // 边端项目描述同步为云端的项目描述
        edgeRegistration.set("projectDescription", rs.getMeta().getArgumentStr("edgeProjectDescription", null));
        edgeRegistration.set("confirmStatus", Optional.ofNullable(edgeRegistration.getConfirmStatus()).orElse(EnumConfirmStatus.WAITING_APPROVAL.name()));
        edgeRegistration.set("connectionStatus", Optional.ofNullable(edgeRegistration.getConnectionStatus()).orElse(EnumConnectionStatus.DISCONNECTED.name()));
        edgeRegistration.set("edgeProjectUrl", rs.getMeta().getArgumentStr("edgeProjectUrl", null));
    }

    /**
     * 利用独立编写内容，把自生转换为Map结构
     *
     * @param edgeRegistration 边端盛情记录
     * @return Map的结构
     */
    public static Map<String, Object> convertToMap(EdgeRegistration edgeRegistration) {
        Map<String, Object> result = new HashMap<>();
        result.put("id", edgeRegistration.getId());
        result.put("applicationId", edgeRegistration.getApplicationId());
        result.put("edgeProjectName", edgeRegistration.getEdgeProjectName());
        result.put("edgeProjectDescription", edgeRegistration.getEdgeProjectDescription());
        result.put("contactPerson", edgeRegistration.getContactPerson());
        result.put("contactPhone", edgeRegistration.getContactPhone());
        result.put("edgeAddress", edgeRegistration.getEdgeAddress());
        result.put("edgeAlias", edgeRegistration.getEdgeAlias());
        result.put("edgeVersion", edgeRegistration.getEdgeVersion());
        result.put("edgeDeployType", edgeRegistration.getEdgeDeployType());
        result.put("projectDescription", edgeRegistration.getProjectDescription());
        result.put("projectName", edgeRegistration.getProjectName());
        return result;
    }

    @MethodService(name = "validateProjectName", description = "校验name是否唯一", auth = "search")
    public Boolean validateByProjectName(RecordSet rs) {
        String applicationId = rs.getMeta().getArgumentStr("applicationId", null);
        if (null == applicationId) {
            throw new IllegalArgumentException("applicationId为空");
        }
        String projectName = rs.getMeta().getArgumentStr("projectName", null);
        // 根据projectName精确查询
        List<EdgeRegistration> edgeRegistrationList = super.search(Filter.equal("projectName", projectName),
                Collections.singletonList("*"), 1, 0, null);
        // 如果列表是空的，这个时候相当于修改了项目名称，并且没有重复的，那么直接返回true
        if (CollectionUtils.isEmpty(edgeRegistrationList)) {
            return true;
        }
        // 如果列表不为空，并且列表的长度大于1，那么说明项目名称重复了，返回false
        if (edgeRegistrationList.size() > 1) {
            return false;
        }
        // 如果列表的长度等于1，并且applicationId一致，那么说明修改了项目名称，但是没有重复，那么返回true
        return edgeRegistrationList.get(0).getApplicationId().equals(applicationId);
    }

    private static String getApplicationId(RecordSet rs) {
        String applicationId = rs.getMeta().getArgumentStr("applicationId", null);
        if (StringUtils.isBlank(applicationId)) {
            throw new IllegalArgumentException("applicationId为空");
        }
        return applicationId;
    }

    public EdgeRegistration findEdgeRegistration(String applicationId) {
        List<EdgeRegistration> edgeRegistrationList = super.search(Filter.equal("applicationId", applicationId), Collections.singletonList("*"), 1, 0, null);
        if (CollectionUtils.isEmpty(edgeRegistrationList)) {
            throw new IllegalArgumentException("找不到边端申请单");
        }
        return edgeRegistrationList.get(0);
    }

    private void confirmEdgeRegistration(EdgeRegistration edgeRegistration, RecordSet rs, CloudEdgeProxy edgeProxy) {
        if (!edgeProxy.connect()) {
            throw new IllegalArgumentException("网络连接失败");
        }

        Map<String, Object> data = new HashMap<>();
        try {
            data = edgeProxy.findOnlyOneProxy();
        } catch (RuntimeException e) {
            edgeRegistration.setConfirmStatus(EnumConfirmStatus.INVALID.name());
        }

        String id = (String) data.get("id");
        if (!id.equals(edgeRegistration.getStr("applicationId"))) {
            edgeRegistration.setConfirmStatus(EnumConfirmStatus.INVALID.name());
            rs.browse(edgeRegistration.getStr("id")).callSuper(EdgeRegistration.class, "update", edgeRegistration);
            getMeta().commit();
            throw new IllegalArgumentException("该申请为旧记录，已作废");
        }

        edgeRegistration.setConfirmStatus(EnumConfirmStatus.REGISTERED.name());
        edgeRegistration.setConnectionStatus(EnumConnectionStatus.NORMAL.name());
    }

    /**
     * 状态下发给边端
     *
     * @param edgeRegistration
     * @param rs
     * @param applicationId
     * @param edgeStatus
     * @param edgeProxy
     * @return
     */
    private String updateDatabaseAndCloudStatus(EdgeRegistration edgeRegistration, RecordSet rs, String applicationId, int edgeStatus, CloudEdgeProxy edgeProxy) {

        rs.browse(edgeRegistration.getStr("id")).callSuper(EdgeRegistration.class, "update", edgeRegistration);

        Map<String, Object> cloudMaps = new HashMap<>();
        cloudMaps.put("id", applicationId);
        cloudMaps.put("status", edgeStatus);

        try {
            Boolean b = edgeProxy.applyStatusProxy(cloudMaps);
            if (b) {
                return "success";
            }
            return "failed update edge status";
        } catch (RuntimeException e) {
            return "failed update edge status";
        }
    }

    public static List<Map<String, Object>> fillEdgeList(List<Map<String, Object>> edgeList) {
        List<EdgeRegistration> edgeRegistrationList = EdgeRegistration.instance().findListByApplicationIds(edgeList.stream().map(edge -> MapUtils.getString(edge, "applicationId")).collect(Collectors.toList()));
        //为了确保applicationId的唯一性，调整处理
        List<Map<String,Object>> results = new ArrayList<>();
        for(EdgeRegistration edge : edgeRegistrationList) {
            Optional<Map<String,Object>> optional = edgeList.stream().filter(item -> StringUtils.equals(MapUtils.getString(item, "applicationId"),edge.getApplicationId())).findFirst();
            if(optional.isPresent()) {
                Map<String,Object> edgeCopy = new HashMap<>(edge);
                edgeCopy.putAll(optional.get());
                results.add(edgeCopy);
            }
        }
        return results;
    }

    public boolean isConfirmed() {
        return EnumConfirmStatus.REGISTERED.name().equals(getConfirmStatus());
    }
}

