package com.sie.snest.cloudedge.model;

import com.sie.snest.cloudedge.constant.EnumConfirmStatus;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.api.jsonrpc.JsonRpcServiceResponse;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.CascadeType;
import com.sie.snest.sdk.DataType;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.*;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author baotingbo
 * @Description 云端应用市场模型，云端维护
 */
@Model(name = "ops_cloud_app_store", type = Model.ModelType.Data, description = "云端应用市场视图模型", displayName = "云端应用市场视图模型", isAbstract = Bool.True)
public class CloudAppStore extends BaseModel<CloudAppStore> {

    private final static Logger log = LoggerFactory.getLogger(CloudAppStore.class);
    @Property(displayName = "应用")
    private String name;
    @Property(displayName = "名称")
    private String display_name;
    @Property(displayName = "标签")
    private String tag;
    @Property(displayName = "版本")
    private String version;
    @ManyToOne(targetModel = "meta_product_line", cascade = CascadeType.DEL_SET_NULL, displayName = "产品线")
    @JoinColumn
    private Map<String, Object> product;
    @ManyToOne(targetModel = "meta_app_category", cascade = CascadeType.DEL_SET_NULL, displayName = "分类")
    @JoinColumn
    private Map<String, Object> category_ids;
    @Property(displayName = "类型")
    @Selection(values = {
            @Option(label = "应用", value = "application")
    })
    private String type;

    @Property(displayName = "应用加载类型")
    private String loader_type;

    @Property(displayName = "是否上架")
    @Selection(values = {
            @Option(label = "上架", value = "up")
    })
    private String app_market;

    @Property(displayName = "已安装边端", dataType = DataType.STRING)
    private List<Map<String, Object>> installedEdges;

    @Property(displayName = "摘要")
    private String summary;

    @Property(displayName = "详情")
    private String description;

    @Property(displayName = "公司")
    private String company;

    @Property(displayName = "作者")
    private String author;

    @Property(displayName = "图标")
    private String icon;

    @Property(displayName = "最新版本")
    private String latest_version;

    @Property(displayName = "授权")
    private String license;

    @Property(displayName = "MD5")
    private String md5;

    @Property(displayName = "更新时间", dataType = DataType.DATE_TIME, dateFormat = "yyyy/MM/dd HH:mm:ss")
    private Date update_date;

    @Property(displayName = "前端压缩包", dataType = DataType.FILE)
    private File view_file_id;
    @Property(displayName = "应用jar包", dataType = DataType.FILE)
    private File jar_file_id;

    @Property(displayName = "依赖")
    @OneToMany(targetModel = "meta_app_store_dependency_vm", targetProperty = "meta_app_store_id")
    private List<MetaAppStoreDependencyVm> dependency_ids;


    private static final Logger logger = LoggerFactory.getLogger(CloudAppStore.class);

    public List<Map<String, Object>> search(RecordSet recordSet,
                                            Filter filter,
                                            List<String> properties,
                                            Integer limit,
                                            Integer offset,
                                            String order) {

        // 查找上架应用列表
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> result = (List<Map<String, Object>>) getMeta().get("meta_app_store").call("search", filter, initProperties(), limit, offset, order);
        if (CollectionUtils.isEmpty(result)) {
            return Collections.emptyList();
        }

        // 批量获取所有应用名称
        List<String> appNames = result.stream()
                .filter(map -> map != null && map.get("name") != null)
                .map(map -> (String) map.get("name"))
                .collect(Collectors.toList());

        // 批量查询已安装的边端应用名称
        Map<String, List<Map<String, Object>>> edgeInfoByApps = getEdgeInfoByApps(appNames);

        // 插入已安装的边端列表
        result.forEach(map -> {
            if (map != null && map.get("name") != null) {
                String appName = (String) map.get("name");
                List<Map<String, Object>> edges = edgeInfoByApps.get(appName);
                map.put("installedEdges", edges);
            }
        });
        return result;
    }

    @MethodService(name = "cloud_install_app", description = "云端安装应用", auth = "update")
    public JsonRpcServiceResponse cloudInstallApp(RecordSet rs,List<Map<String, Object>> edgeList,List<String> appList) {
        return MetaAppStoreVm.instance().edgeInstallApp(rs,edgeList,appList);
    }

    @MethodService(name = "cloud_update_app", description = "云端更新应用", auth = "update")
    public JsonRpcServiceResponse cloudUpdateApp(RecordSet rs,List<Map<String, Object>> edgeList,List<String> appList) {
        return MetaAppVm.instance().updateApp(rs,edgeList,appList);
    }


    /**
     * 获取到已安装的边端应用
     * @param appNames 应用列表
     * @return app名称和边端列表的映射关系
     */

    private Map<String, List<Map<String, Object>>> getEdgeInfoByApps(List<String> appNames) {
        // 最终返回结果，key为应用名称，value为已安装的边端对象列表
        Map<String, List<Map<String, Object>>> resultMap = new HashMap<>();
        // 转换为Set提高contains性能
        Set<String> appNameSet = new HashSet<>(appNames);
        // 已注册状态的边端列表
        List<EdgeRegistration> edgeRegistrationList = new EdgeRegistration().search(Filter.equal("confirmStatus", EnumConfirmStatus.REGISTERED.name()), Collections.singletonList("*"), 0, 0, null);
        List<Map<String, Object>> edgeList = JsonConvert.toMapList(edgeRegistrationList);
        // 初始化结果映射
        for (String appName : appNameSet) {
            resultMap.put(appName, new ArrayList<>());
        }

        for (Map<String, Object> edge : edgeList) {
            String edgeAddress = (String) edge.get("edgeAddress");
            if (StringUtils.isEmpty(edgeAddress)) {
                continue;
            }
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeAddress, new MetaAppVm());
            if (!edgeProxy.connect()) {
                logger.error("地址为{}的边端{}发生网络连接失败", edgeAddress, edge.get("projectName"));
                continue;
            }
            // 边端已安装的应用列表
            List<Map<String, Object>> installedAppList;
            try {
                installedAppList = edgeProxy.findInstalledAppListProxy();
            } catch (Exception e) {
                // 边端的app如果不是最新的，可能会报错找不到服务，这种情况跳过不统计
                logger.error(e.getMessage(), e);
                logger.info("地址为{}的边端{}代理异常", edgeAddress, edge.get("projectName"));
                continue;
            }
            if (CollectionUtils.isNotEmpty(installedAppList)) {
                for (Map<String, Object> installedApp : installedAppList) {
                    String installedAppName = (String) installedApp.get("app_name");
                    if (appNameSet.contains(installedAppName)) {
                        // 创建一个新的映射来存储带有特定应用版本的边缘信息
                        Map<String, Object> edgeWithAppVersion = new HashMap<>(edge);
                        edgeWithAppVersion.put("appVersion", installedApp.get("version"));
                        List<Map<String, Object>> edges = resultMap.get(installedAppName);
                        edges.add(edgeWithAppVersion);
                    }
                }
            }
        }
        return resultMap;
    }


    /**
     * 初始化属性
     */
    private List<String> initProperties() {
        List<String> properties = new ArrayList<>();
        properties.add("name");
        properties.add("display_name");
        properties.add("product");
        properties.add("category_ids");
        properties.add("summary");
        properties.add("tag");
        properties.add("version");
        properties.add("app_market");
        properties.add("type");
        properties.add("loader_type");
        properties.add("description");
        properties.add("company");
        properties.add("author");
        properties.add("icon");
        properties.add("latest_version");
        properties.add("license");
        properties.add("md5");
        properties.add("update_date");
        properties.add("view_file_id");
        properties.add("jar_file_id");
        return properties;
    }

    @Override
    public long count(Filter filter) {
        Object count = getMeta().get("meta_app_store").call("count", filter);
        return Long.parseLong(Optional.ofNullable(count).orElse(0).toString());
    }



}
