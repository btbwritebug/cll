package com.sie.snest.cloudedge.model;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
import com.sie.snest.engine.container.Meta;
import com.sie.snest.engine.data.access.BussModelDataAccess;
import com.sie.snest.engine.data.access.ModelDataAccessFactory;
import com.sie.snest.engine.data.service.BaseService;
import com.sie.snest.engine.db.relationdb.RelationDBAccessor;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.Model;
import io.vavr.control.Try;
import org.apache.commons.collections.MapUtils;

import java.io.InputStream;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * @Description 云端代理和边端代理
 * @Author kinven
 * @Date 2024/2/2 15:13
 */
@Model(name = "cloud_edge_proxy", type = Model.ModelType.Buss, description = "云端和边端接口代理", isAbstract = Bool.True)
public class CloudEdgeProxy extends BaseModel<CloudEdgeProxy> {

    public static final String PROXY_NAME = "proxy";

    private String proxyAddress;

    private String appName;

    private String apiName;

    private String appTag;

    private BaseModel<?> proxyModel;

    public static CloudEdgeProxy proxy(String proxyAddress) {
        CloudEdgeProxy cloudEdgeProxy = new CloudEdgeProxy();
        cloudEdgeProxy.setProxyAddress(proxyAddress);
        return cloudEdgeProxy;
    }

    /**
     * 创建代理，同时更新记录中的RecordSet
     *
     * @param proxyAddress 代理地址
     * @param proxyModel   proxyModel
     * @return 云边代理
     */
    public static CloudEdgeProxy proxy(String proxyAddress, BaseModel<?> proxyModel) {
        CloudEdgeProxy cloudEdgeProxy = proxy(proxyAddress);
        if (null == proxyModel) {
            throw new IllegalArgumentException("代理模型不能为空！");
        }
        cloudEdgeProxy.setProxyModel(proxyModel);
        if (null != cloudEdgeProxy.getProxyAddress()) {
            cloudEdgeProxy.getContextFromProxyModel().put(PROXY_NAME, cloudEdgeProxy.getProxyAddress());
        }
        cloudEdgeProxy.setAppName(proxyModel.getMeta().get(proxyModel.getModelName(), new String[0]).getMeta().getApp());
        cloudEdgeProxy.setApiName(proxyModel.getModelName());
        cloudEdgeProxy.setAppTag(proxyModel.getMeta().getTag());
        return cloudEdgeProxy;
    }

    public static CloudEdgeProxy proxyAndCheck(String proxyAddress, BaseModel<?> proxyModel) {
        CloudEdgeProxy cloudEdgeProxy = proxy(proxyAddress, proxyModel);
        if (!cloudEdgeProxy.connect()) {
            throw new IllegalArgumentException(String.format("代理[%s]服务不可用！", proxyAddress));
        }
        return cloudEdgeProxy;
    }

    public static Map<String, Object> defaultContext(Map<String, Object> context) {
        if (MapUtils.isEmpty(context)) {
            Map<String, Object> cnContext = new HashMap<>();
            cnContext.put("lang", "zh_CN");
            cnContext.put("uid", "");
            return cnContext;
        }
        return context;
    }

    public String getProxyAddress() {
        return this.getStr("proxyAddress");
    }

    public void setProxyAddress(String proxyAddress) {
        this.set("proxyAddress", proxyAddress);
    }

    public String getAppName() {
        return this.getStr("appName");
    }

    public void setAppName(String appName) {
        this.set("appName", appName);
    }

    public String getApiName() {
        return this.getStr("apiName");
    }

    public void setApiName(String apiName) {
        this.set("apiName", apiName);
    }

    public String getAppTag() {
        return this.getStr("appTag");
    }

    public void setAppTag(String appTag) {
        this.set("appTag", appTag);
    }

    public BaseModel<?> getProxyModel() {
        return (BaseModel<?>) this.get("proxyModel");
    }

    public void setProxyModel(BaseModel<?> proxyModel) {
        this.set("proxyModel", proxyModel);
    }

    /**
     * 传入的是边端的信息，完成
     *
     * @param filter     过滤器
     * @param properties 多个属性
     * @param limit      limit
     * @param offset     offset
     * @param order      order
     * @return 列表
     */
    public List<Map<String, Object>> searchProxy(@BaseService.Spec(doc = "过滤器") Filter filter,
                                                 @BaseService.Spec(doc = "多个属性") List<String> properties,
                                                 @BaseService.Spec(doc = "limit") Integer limit,
                                                 @BaseService.Spec(doc = "offset") Integer offset,
                                                 @BaseService.Spec(doc = "order") String order) {
        String serverAddress = getProxyAddress();
        // 使用公开服务
        String serviceName = "pub_search";
        JSONObject args = new JSONObject();
        args.put("filter", filter);
        args.put("properties", properties);
        args.put("limit", limit);
        args.put("offset", offset);
        args.put("order", order);
        args.put("useDisplayForModel", true);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getListMapData(response);
    }

    public List<String> createProxy(@BaseService.Spec(doc = "k v") List<Map<String, Object>> valuesList) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_create";
        JSONObject args = new JSONObject();
        args.put("valuesList", valuesList);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getListStringData(response);
    }

    public List<String> updateProxy(@BaseService.Spec(doc = "k v") Map<String, Object> values) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_update";
        JSONObject args = new JSONObject();
        args.put("ids", Collections.singletonList(values.get("id")));
        args.put("values", values);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getListStringData(response);
    }

    public void deleteProxy(@BaseService.Spec(doc = "ids") List<String> ids) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_delete";
        JSONObject args = new JSONObject();
        args.put("ids", ids);
        JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
    }

    public long countProxy(Filter filter) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_count";
        JSONObject args = new JSONObject();
        args.put("filter", filter);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getLongData(response);
    }

    public boolean connect() {
        String serverAddress = getProxyAddress();
        return JsonRpcClientUtil.checkHealth(serverAddress);
    }

    public Map<String, Object> registerProxy(@BaseService.Spec(doc = "k v") Map<String, Object> values) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_register";
        JSONObject args = new JSONObject();
        args.putAll(values);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getMapData(response);
    }

    public Boolean applyStatusProxy(@BaseService.Spec(doc = "k v") Map<String, Object> values) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_applyStatus";
        JSONObject args = new JSONObject();
        args.putAll(values);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getBooleanData(response);
    }

    public Map<String, Object> findOnlyOneProxy() {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_findOnlyOne";
        JSONObject args = new JSONObject();
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getMapData(response);
    }

    public void edgeInstallApp(@BaseService.Spec(doc = "k v") Map<String, Object> values, Consumer<String> consumer) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_edge_install_app";
        JSONObject args = new JSONObject();
        args.putAll(values);
        JsonRpcClientUtil.callAsyncApi(
                serverAddress,
                Constants.SERVICE_PATH,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel(),
                new HashMap<>(),
                consumer);
    }

    public List<Map<String, Object>> allHostNodeProxy() {
        String serverAddress = getProxyAddress();
        //使用公开服务
        String serviceName = "pub_allHostNode";
        JSONObject args = new JSONObject();
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getListMapData(response);
    }

    public List<Map<String, Object>> allServiceNodeProxy() {
        String serverAddress = getProxyAddress();
        //使用公开服务
        String serviceName = "pub_allServiceNode";
        JSONObject args = new JSONObject();
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getListMapData(response);
    }

    public void downloadProxy(@BaseService.Spec(doc = "k v") Map<String, Object> values, Consumer<InputStream> consumer) {
        String serverAddress = getProxyAddress();
        //使用公开服务
        String serviceName = "pub_downloadApp";
        JSONObject args = new JSONObject();
        args.put("fileId", values.get("fileId"));
        JsonRpcClientUtil.callApiStream(
                serverAddress,
                Constants.SERVICE_PATH,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel(),
                consumer
        );
    }

    private Map<String, Object> getContextFromProxyModel() {
        return Optional.ofNullable(getProxyModel()).map(BaseModel::getMeta).map(Meta::getContext).orElse(new HashMap<>());
    }

    public Boolean resetSeedDataProxy(Map<String, Object> values) {
        String serverAddress = getProxyAddress();
        // 使用公开服务
        String serviceName = "pub_resetSeedData";
        JSONObject args = new JSONObject();
        args.putAll(values);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getBooleanData(response);
    }

    public Boolean refreshAppProxy(Map<String, Object> values) {
        String serverAddress = getProxyAddress();
        // 使用公开服务
        String serviceName = "pub_refreshApp";
        JSONObject args = new JSONObject();
        args.putAll(values);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getBooleanData(response);
    }

    public void uninstallAppAsyncProxy(Map<String, Object> values, Consumer<String> consumer) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_uninstallApp";
        JSONObject args = new JSONObject();
        args.putAll(values);
        // 应用id
        args.putAll(values);
        JsonRpcClientUtil.callAsyncApi(
                serverAddress,
                Constants.SERVICE_PATH,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel(),
                new HashMap<>(),
                consumer);

    }

    public void updateAppAsyncProxy(Map<String, Object> paramMap, Consumer<String> consumer) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_updateApp";
        JSONObject args = new JSONObject();
        args.putAll(paramMap);
        JsonRpcClientUtil.callAsyncApi(
                serverAddress,
                Constants.SERVICE_PATH,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel(),
                new HashMap<>(),
                consumer
        );
    }

    public List<Map<String, Object>> updateAndGetBytTraceIdProxy(String traceId, String applicationId) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_updateAndGetBytTraceId";
        JSONObject args = new JSONObject();
        args.put("traceId", traceId);
        args.put("applicationId", applicationId);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getListMapData(response);
    }


    /**
     * 判断服务名称是否唯一
     *
     * @param svcName 服务名称
     * @return 是否唯一
     */
    public Boolean getSvcNameIsUniqueProxy(String svcName) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_getSvcNameIsUnique";
        JSONObject args = new JSONObject();
        args.put("svcName", svcName);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getBooleanData(response);
    }

    /**
     * 获取已安装应用列表
     *
     * @return 应用列表
     */
    public List<Map<String, Object>> findInstalledAppListProxy() {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_findInstalledAppList";
        JSONObject args = new JSONObject();
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getListMapData(response);
    }

    /**
     * 调用http的jsonRpcApi的api
     *
     * @param appName     应用名
     * @param modelName   模型名
     * @param serviceName 服务名
     * @param context     上下文
     * @param args        参数
     * @param consumer    回调函数
     */
    public void call(String appName, String modelName, String serviceName, Map<String, Object> context, Map<String, Object> args, Consumer<String> consumer) {
        String serverAddress = getProxyAddress();
        JsonRpcClientUtil.callApiString(
                serverAddress,
                Constants.SERVICE_PATH,
                appName,
                modelName,
                serviceName,
                "master",
                new JSONObject(args),
                defaultContext(context),
                new HashMap<>(),
                consumer
        );
    }

    public void callAsyncWithHeader(String appName, String modelName, String serviceName, Map<String, Object> context, Map<String, Object> args, Consumer<String> consumer) {
        String serverAddress = getProxyAddress();
        JsonRpcClientUtil.callAsyncApi(
                serverAddress,
                Constants.SERVICE_PATH,
                appName,
                modelName,
                serviceName,
                "master",
                new JSONObject(args),
                defaultContext(context),
                getSuperUserToken(),
                consumer
        );
    }

    /**
     * 调用自己端的api，通过查找本地机器的超级token解决。
     *
     * @param appName     应用名
     * @param modelName   模型名
     * @param serviceName 服务名
     * @param context     上下文
     * @param args        参数
     * @param consumer    回调函数
     */
    public void callWithHeader(String appName, String modelName, String serviceName, Map<String, Object> context, Map<String, Object> args, Consumer<String> consumer) {
        String serverAddress = getProxyAddress();
        JsonRpcClientUtil.callApiString(
                serverAddress,
                Constants.SERVICE_PATH,
                appName,
                modelName,
                serviceName,
                "master",
                new JSONObject(args),
                defaultContext(context),
                getSuperUserToken(),
                consumer
        );
    }


    /**
     * 获取超管token
     *
     * @return 超管token记录
     */
    public Map<String, Object> getSuperUserToken() {
        String sql = "SELECT * from rbac_token where id='rbac_token_superuser'";
        BussModelDataAccess bussModelDataAccess = ModelDataAccessFactory.getBussModelDataAccess();
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        dataAccessor.executeWithoutAuth(sql);
        return dataAccessor.fetchMapOne();
    }


    public Map<String, Object> updateAppProxy(Map<String, Object> paramMap) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_updateApp";
        JSONObject args = new JSONObject();
        args.putAll(paramMap);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getMapData(response);
    }

    public Map<String, Object> uninstallAppProxy(Map<String, Object> paramMap) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_uninstallApp";
        JSONObject args = new JSONObject();
        args.putAll(paramMap);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getMapData(response);
    }

    public <T> Try<T> call(String serviceName, JSONObject args, Function<JSONObject, T> responseConsumer) {
        String serverAddress = getProxyAddress();
        return Try.of(() -> {
            JSONObject result = JsonRpcClientUtil.callService(
                    serverAddress,
                    getAppName(),
                    getApiName(),
                    serviceName,
                    getAppTag(),
                    args,
                    getContextFromProxyModel()
            );
            if (responseConsumer != null) {
                return responseConsumer.apply(result);
            }
            return null;
        });
    }

    public Map<String, Object> getModelInfoProxy(Map<String, Object> paramMap) {
        String serverAddress = getProxyAddress();
        String serviceName = "pub_getModelInfo";
        JSONObject args = new JSONObject();
        args.putAll(paramMap);
        JSONObject response = JsonRpcClientUtil.callService(
                serverAddress,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel());
        return JsonRpcClientUtil.getMapData(response);
    }

    public void downloadZipProxy(Map<String, Object> values, Consumer<InputStream> consumer) {
        String serverAddress = getProxyAddress();
        //使用公开服务
        String serviceName = "pub_downloadZip";

        JSONObject args = new JSONObject();
        args.put("values",values);
        JsonRpcClientUtil.callApiStream(
                serverAddress,
                Constants.SERVICE_PATH,
                getAppName(),
                getApiName(),
                serviceName,
                getAppTag(),
                args,
                getContextFromProxyModel(),
                consumer
        );
    }
}
