package com.sie.snest.cloudedge.model;

import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.cloudedge.utils.OkHttpUtil;
import com.sie.snest.engine.container.load.WebMode;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.data.service.BaseService;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.ConfigUtils;
import com.sie.snest.engine.utils.IdGenerator;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.JoinColumn;
import com.sie.snest.sdk.annotation.orm.ManyToOne;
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
@Model(name = "ops_service_node_vm", type  = Model.ModelType.Data, displayName = "边端项目节点及服务", description = "边端项目节点及服务", isAbstract = Bool.True)
public class ServiceNodeVm extends BaseModel<ServiceNodeVm> {
    private final static Logger log = LoggerFactory.getLogger(ServiceNodeVm.class);

    @Property(displayName = "服务名称")
    private String svcName;

    @Property(displayName = "服务状态")
    private String state;

    @Property(displayName = "服务副本")
    private String replicas;

    @Property(displayName = "已安装应用列表")
    private String installApps;

    @Property(displayName = "高可用节点IP")
    private String nodeIp;

    @Property(displayName = "高可用节点状态")
    private String nodeStatus;

    @ManyToOne(displayName = "应用ID", targetModel = "ops_edge_registration_vm")
    @JoinColumn
    private String applicationId;

    public static ServiceNodeVm instance() {
        return new ServiceNodeVm();
    }

    public List<ServiceNodeVm> search(RecordSet recordSet, Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        if(filter.getParameter("applicationId") != null) {
            EdgeRegistration edgeRegistration = EdgeRegistration.instance().findEdgeRegistration((String)filter.getParameter("applicationId"));
            if(edgeRegistration != null &&
                    (StringUtils.equalsIgnoreCase(edgeRegistration.getEdgeDeployType(), WebMode.HIGHAVAILABLE.name())
                     || StringUtils.equalsIgnoreCase(edgeRegistration.getEdgeDeployType(), WebMode.DISTRIBUTED.name()))
            ) {
                List<Map<String,Object>> nodeList = getAllNodes(JsonConvert.toMap(edgeRegistration));
                return JsonConvert.toJavaList(nodeList, ServiceNodeVm.class);
            }
        }
        return new ArrayList<>();
    }

    @MethodService(name = "pub_allServiceNode", description = "所有服务节点(代理)", auth = "search")
    public List<Map<String, Object>> pubAllServiceNode() {
        String url = ConfigUtils.getOrDefault("app.install.getHost.url", "http://localhost:4500/getHosts");
        List<Map<String, Object>> serviceList = new ArrayList<>();
        OkHttpUtil.get(url, result -> {
            List<Map<String, Object>> nodeList = JsonConvert.toMapList(result);
            if (CollectionUtils.isNotEmpty(nodeList)) {
                //增加列表时候过滤需要应用对应的服务。
                serviceList.addAll(nodeList.stream().map(map -> {
                    /**
                     * 组装服务节点列表
                     */
                    Map<String, Object> hostNode = new HashMap<>();
                    List<String> ids = JsonConvert.toJavaList(map.get("ids"), String.class);
                    if (CollectionUtils.isNotEmpty(ids)) {
                        hostNode.put("id", IdGenerator.nextId());
                    }
                    hostNode.put("svcName", map.get("svcName"));
                    hostNode.put("state", Objects.isNull(map.get("state")) ? "已安装" : "安装中");
                    hostNode.put("replicas", map.get("replicas"));
                    List<Map<String, Object>> installAppList = JsonConvert.toMapList(map.get("apps"));
                    String installApps = StringUtils.join(installAppList.stream()
                            .map(item -> MapUtils.getString(item, "name")).iterator(), Constants.COMMA);
                    hostNode.put("installApps", installApps);
                    return hostNode;
                })
//                .filter(node -> !StringUtils.contains(MapUtils.getString(node,"installApps"),getModelName()))
                .collect(Collectors.toList()));
            }
        });
        return serviceList;
    }

    @MethodService(name = "pub_allHostNode", description = "所有主机节点(代理)", auth = "search")
    public List<Map<String, Object>> pubAllHostNode() {
        List<Map<String, Object>> hostNodesList = new ArrayList<>();
        String url = ConfigUtils.getOrDefault("app.install.getHost.url", "http://localhost:4500/getHosts");
        OkHttpUtil.get(url, result -> {
            List<Map<String, Object>> nodeList = JsonConvert.toMapList(result);
            if (CollectionUtils.isNotEmpty(nodeList)) {
                hostNodesList.addAll(nodeList.stream().map(map -> {
                            // 组装主机节点列表
                            Map<String, Object> hostNode = new HashMap<>();
                            hostNode.put("nodeIp", map.get("ip"));
                            hostNode.put("nodeStatus", map.get("status"));
                            List<Map<String, Object>> installAppList = JsonConvert.toMapList(map.get("apps"));
                            if (CollectionUtils.isNotEmpty(installAppList)) {
                                hostNode.put("installApps", installAppList.stream().map(mapItem -> {
                                    // 组装已安装APP列表
                                    Map<String, Object> installAppMap = new HashMap<>();
                                    installAppMap.put("appName", mapItem.get("name"));
                                    installAppMap.put("appInstallOpt", mapItem.get("installOpt"));
                                    installAppMap.put("appStatus", mapItem.get("status"));
                                    return installAppMap;
                                }).collect(Collectors.toList()));
                            }
                            return hostNode;
                        })
                        .collect(Collectors.toList()));
            }
        });
        return hostNodesList;
    }

    /**
     * 根据边端提供的应用ID，获取边端节点或者服务
     *
     * @param edge 云端记录
     * @return 高可用返回节点，分布式返回服务，其余返回空
     */
    @MethodService(name = "getAllNodes", description = "搜索边端节点和服务", auth = "search")
    public List<Map<String, Object>> getAllNodes(@BaseService.Spec(doc = "k v") Map<String,Object> edge) {
        String applicationId = MapUtils.getString(edge,"applicationId");
        String edgeAddress = MapUtils.getString(edge,"edgeAddress");
        String edgeDeployType = MapUtils.getString(edge,"edgeDeployType");
        if(StringUtils.isBlank(applicationId) && StringUtils.isEmpty(edgeAddress) && StringUtils.isEmpty(edgeDeployType)) {
            throw new IllegalArgumentException("请填写完整的参数！");
        }
        if(StringUtils.isNotBlank(applicationId)
                && (StringUtils.isEmpty(MapUtils.getString(edge,"edgeAddress"))
                || StringUtils.isEmpty(MapUtils.getString(edge,"edgeDeployType")))
            ) {
            EdgeRegistration edgeRegistration = new EdgeRegistration().findEdgeRegistration(applicationId);
            if(Objects.isNull(edgeRegistration)) {
                throw new IllegalArgumentException("边端注册信息不存在！");
            }
            edgeAddress = edgeRegistration.getEdgeAddress();
            edgeDeployType = edgeRegistration.getEdgeDeployType();
        }
        //判断模式，并进行请求
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeAddress, new ServiceNodeVm());
        if(!edgeProxy.connect()) {
            throw new IllegalArgumentException("边端连接失败");
        }
        List<Map<String,Object>> resultList = new ArrayList<>();
        if (StringUtils.equalsIgnoreCase(edgeDeployType, WebMode.DISTRIBUTED.name())) {
            //分布式节点
            resultList = edgeProxy.allServiceNodeProxy();
        } else if (StringUtils.equalsIgnoreCase(edgeDeployType, WebMode.HIGHAVAILABLE.name())) {
            //高可用节点
            resultList = edgeProxy.allHostNodeProxy();
        }
        for(Map<String,Object> item : resultList) {
            item.put("applicationId", applicationId);
        }
        //默认本地节点，返回对应的值
        return resultList;
    }

}

