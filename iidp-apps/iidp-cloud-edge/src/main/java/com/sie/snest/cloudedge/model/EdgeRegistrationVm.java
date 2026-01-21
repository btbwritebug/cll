package com.sie.snest.cloudedge.model;


import com.sie.snest.cloudedge.constant.EnumAppStatus;
import com.sie.snest.cloudedge.constant.EnumConfirmStatus;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.OneToMany;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import com.sie.snest.sdk.annotation.validate.Validate;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * @Description 边端信息扩展
 * @Author kinven
 * @Date 2024/1/31 17:26
 */
@Model(name = "ops_edge_registration_vm",type  = Model.ModelType.Data, displayName = "边端扩展模块",  description = "边端扩展模块", isAutoLog = Bool.True, isAbstract = Bool.True)
public class EdgeRegistrationVm extends BaseModel<EdgeRegistrationVm> {
    private final static Logger log = LoggerFactory.getLogger(EdgeRegistrationVm.class);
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
     * 边端别名
     */
    @Property(displayName = "边端别名",length = 20)
    private String edgeAlias;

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

    @Property(displayName = "应用版本")
    private String appVersion;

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
            @Option(label = "已注销", value = "INVALID")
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

    @Property(displayName = "应用状态")
    @Selection(values = {
            @Option(label = "可安装", value = "installable"),
            @Option(label = "安装中", value = "installing"),
            @Option(label = "可更新", value = "updatable"),
            @Option(label = "安装失败", value = "failed"),
            @Option(label = "已安装", value = "installed"),
            @Option(label = "已卸载", value = "uninstalled")
    })
    private String state;

    @Property(displayName = "节点状态")
    @OneToMany(targetModel = "ops_service_node_vm", targetProperty = "applicationId")
    private List<ServiceNodeVm> nodeList;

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


    public String getState() {
        return this.getStr("state");
    }


    public void setState(String state) {
        this.set("state", state);
    }

    public String getAppVersion() {
        return this.getStr("appVersion");
    }

    public void setAppVersion(String appVersion) {
        this.set("appVersion", appVersion);
    }


    public static EdgeRegistrationVm instance() {
        return new EdgeRegistrationVm();
    }

    @Override
    public List<EdgeRegistrationVm> search(Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        if(CollectionUtils.isEmpty(properties)) {
            properties = Arrays.asList("id","applicationId","projectName","edgeAlias","edgeProjectName","edgeAddress","contactPerson","contactPhone","edgeDeployType","edgeVersion","edgeProjectUrl");
        }
        Object list = getMeta().get("ops_edge_registration").search(Filter.AND(Filter.equal("confirmStatus", EnumConfirmStatus.REGISTERED.name()),filter), properties, limit, offset, order);
        return JsonConvert.toJavaList(list, EdgeRegistrationVm.class);
    }

    @Override
    public long count(Filter filter) {
        return getMeta().get("ops_edge_registration").count(Filter.AND(Filter.equal("confirmStatus", EnumConfirmStatus.REGISTERED.name()),filter));
    }

    @MethodService(name = "searchEdgeServiceNodes", description = "搜索边端所有节点", auth = "search")
    public List<EdgeRegistrationVm> searchEdgeServiceNodes(Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        List<EdgeRegistrationVm> list = search(filter,properties, limit,offset,order);
        for(EdgeRegistrationVm edgeRecord : list) {
            edgeRecord.set("nodeList",ServiceNodeVm.instance().getAllNodes(JsonConvert.toMap(edgeRecord)));
        }
        return list;
    }

    /**
     * 搜索单个应用的边端,返回每一个边端的数据集合
     *
     * @param filter 过滤齐
     * @param properties 属性
     * @param limit 限制
     * @param offset 偏移
     * @param order 排讯
     * @param storeApp 应用（必须包含name和md5字段）
     * @return 单个应用的多个边端列表
     */
    @MethodService(name = "searchEdgeAppStatus", description = "搜索单个应用的边端", auth = "search")
    public List<EdgeRegistrationVm> searchEdgeAppStatus(Filter filter, List<String> properties, Integer limit, Integer offset, String order,Map<String,Object> storeApp) {
        //搜索所有边端信息
        List<EdgeRegistrationVm> list = search(filter,properties,limit,offset,order);
        for(EdgeRegistrationVm edgeRecord : list) {
            List<Map<String,Object>> installedApps = findInstalledAppsByEdge(JsonConvert.toMap(edgeRecord));
            Optional<Map<String,Object>> installedAppOptional = installedApps.stream().filter(item -> StringUtils.equals(MapUtils.getString(item,"app_name"), MapUtils.getString(storeApp,"name"))).findAny();
            //存在则比较md5
            if(installedAppOptional.isPresent()) {
                Map<String,Object> installedApp = installedAppOptional.get();
                //比较md5 相同则为已安装，不同则为可更新
                edgeRecord.set("state",
                        StringUtils.equals(MapUtils.getString(installedApp,"md5"),MapUtils.getString(storeApp,"md5")) ? EnumAppStatus.installed.name() : EnumAppStatus.updatable.name());
                edgeRecord.setAppVersion(MapUtils.getString(installedApp,"version"));
            } else {
                //不存在则为可安装
                edgeRecord.set("state", EnumAppStatus.installable.name());
            }
        }
        return list;
    }

    /**
     * 搜索多个应用的边端,返回的数据是每一个应用，每一个边端的数据集合
     *
     * @param filter 过滤齐
     * @param properties 属性
     * @param limit 限制
     * @param offset 偏移
     * @param order 排讯
     * @param storeAppList 获取的边端应用（必须包含name和md5字段）
     * @return 多个应用的多个边端列表
     */
    @MethodService(name = "searchAllEdgeAppStatus", description = "搜索多个应用的边端", auth = "search")
    public List<EdgeRegistrationVm> searchAllEdgeAppStatus(Filter filter, List<String> properties, Integer limit, Integer offset, String order,List<Map<String,Object>> storeAppList) {
        List<EdgeRegistrationVm> resultList = new ArrayList<>();
        //搜索所有边端信息
        List<EdgeRegistrationVm> list = search(filter,properties,limit,offset,order);
        for(EdgeRegistrationVm edgeRecord : list) {
            if(CollectionUtils.isEmpty(storeAppList)) {
                //如果是空的app则不用操作
                resultList.add(edgeRecord);
                continue;
            }
            List<Map<String, Object>> installedApps = findInstalledAppsByEdge(JsonConvert.toMap(edgeRecord));
            for(Map<String,Object> storeApp : storeAppList) {
                //确认每一个应用在installApps中找到
                Optional<Map<String,Object>> installedAppOptional = installedApps.stream().filter(item -> StringUtils.equals(MapUtils.getString(item,"app_name"), MapUtils.getString(storeApp,"name"))).findAny();
                //必须对edgeRecord做出拷贝动作（因为需要处理每一个
                EdgeRegistrationVm edgeRecordCopy = new EdgeRegistrationVm();
                if(installedAppOptional.isPresent()) {
                    Map<String,Object> installedApp = installedAppOptional.get();
                    //比较md5 相同则为已安装，不同则为可更新
                    edgeRecordCopy.set("state",
                            StringUtils.equals(MapUtils.getString(installedApp,"md5"),MapUtils.getString(storeApp,"md5")) ? EnumAppStatus.installed.name() : EnumAppStatus.updatable.name());
                    edgeRecord.setAppVersion(MapUtils.getString(installedApp,"version"));
                } else {
                    //不存在则为可安装
                    edgeRecordCopy.set("state", EnumAppStatus.installable.name());
                }
                resultList.add(edgeRecordCopy);
            }
        }
        return resultList;
    }

    /**
     * 根据边端查找已经安装的应用雷暴
     * @param edge 边端信息
     * @return 已安装应用列表信息
     */
    public List<Map<String,Object>> findInstalledAppsByEdge(Map<String,Object> edge) {
        String edgeAddress = MapUtils.getString(edge,"edgeAddress");
        if (StringUtils.isEmpty(edgeAddress)) {
            return new ArrayList<>();
        }
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeAddress, new MetaAppVm());
        if (!edgeProxy.connect()) {
            log.warn("地址为{}的边端{}发生网络连接失败", edgeAddress, edge.get("edgeProjectName"));
            return new ArrayList<>();
        }
        try {
            return edgeProxy.findInstalledAppListProxy();
        } catch (RuntimeException e) {
            // 边端的app如果不是最新的，可能会报错找不到服务
            log.error(e.getMessage(), e);
            log.debug("地址为{}的边端{}代理异常", edgeAddress, edge.get("edgeProjectName"));
            return new ArrayList<>();
        }
    }

}

