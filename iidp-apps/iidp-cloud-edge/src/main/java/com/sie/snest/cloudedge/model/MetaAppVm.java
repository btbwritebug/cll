package com.sie.snest.cloudedge.model;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.*;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
import com.sie.snest.engine.api.jsonrpc.JsonRpcServiceResponse;
import com.sie.snest.engine.container.AppContainer;
import com.sie.snest.engine.container.EngineContainer;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.data.service.BaseService;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.model.loaders.AppDataInfo;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.ArrayUtils;
import com.sie.snest.engine.utils.IdGenerator;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * @Description 查看边端已经安装的应用列表，增加虚拟字段云端项目，各个方法均是代理回来的。
 * @Author kinven
 * @Date 2024/2/27 15:21
 */
@Model(name = "ops_meta_app_vm", type = Model.ModelType.Data, description = "应用视图模型", displayName = "应用市场视图模型", isAbstract = Bool.True, isAutoLog = Bool.True)
public class MetaAppVm extends BaseModel<MetaAppVm> {
    private static final Logger log = LoggerFactory.getLogger(MetaAppVm.class);
    private static final String RESET_SUCCESS_MESSAGE = "重置种子数据成功";
    private static final String RESET_FAILURE_MESSAGE = "重置种子数据失败";
    private static final String UPDATE_SUCCESS_MESSAGE = "更新种子数据成功";
    private static final String UPDATE_FAILURE_MESSAGE = "更新种子数据失败";
    private static final String UNINSTALL_SUCCESS_MESSAGE = "应用卸载成功";
    private static final String UNINSTALL_FAILURE_MESSAGE = "应用卸载失败";
    private static final String WINDOW_LOCATION_RELOAD = "window.location.reload()";


    @Property(displayName = "应用")
    private String name;
    @Property(displayName = "显示名称")
    private String display_name;
    @Selection(values = {
            @Option(label = "内置", value = "base"),
            @Option(label = "应用市场", value = "manual"),
            @Option(label = "API", value = "api")
    })
    @Property(displayName = "来源")
    private String source;
    @Property(displayName = "安装状态")
    @Selection(values = {
            @Option(label = "可安装", value = "installable"),
            @Option(label = "安装中", value = "installing"),
            @Option(label = "可更新", value = "updatable"),
            @Option(label = "安装失败", value = "failed"),
            @Option(label = "已安装", value = "installed"),
            @Option(label = "已卸载", value = "uninstalled")
    })
    private String state;
    @Property(displayName = "产品线")
    private String product;

    @Property(displayName = "分类")
    private String category_ids;
    @Property(displayName = "摘要")
    private String summary;
    @Property(displayName = "标签")
    private String tag;
    @Property(displayName = "md5")
    private String md5;
    /**
     * 版本
     */
    private String version;
    /**
     * API路径,jar包路径,SDK Json文件路径;
     */
    private String url;
    /**
     * 说明
     */
    private String description;
    /**
     * 作者
     */
    private String author;
    /**
     * 公司名称
     */
    private String company;
    /**
     * 权重
     */
    private Integer weight;
    /**
     * 图标
     */
    private String icon;
    /**
     * 最新版本
     */
    private String latest_version;
    /**
     * 是否应用
     */
    private Boolean application;
    /**
     * 授权
     */
    private String license;
    /**
     * 应用市场Id
     */
    private String meta_app_store_id;
    /**
     * Property.OneToMany("meta_model", "app_ids").displayName("模型")
     */
    private String model_ids;
    /**
     * Property.OneToMany("meta_app_dependency", "app_ids").displayName("依赖")
     */
    private String dependency_ids;
    /**
     * 应用jar包id
     */
    private String jar_file_id;
    /**
     * 应用jar包
     */
    private String jar_file;
    /**
     * 前端压缩包
     */
    private String view_file_id;
    /**
     * 前端压缩包
     */
    private String view_file;
    /**
     * 类型：application:应用,module:模块,default:application
     */
    private String type;
    /**
     * 应用加载类型:API,SDK,JSON
     */
    private String loader_type;
    /**
     * 服务状态:无状态:unStateful，有状态:stateful,default:unStateful
     */
    private String kind;
    /**
     * 是否删除
     */
    private Boolean is_delete;
    /**
     * 是否是主应用
     */
    private Boolean is_primary;

    public static MetaAppVm instance() {
        return new MetaAppVm();
    }
    /**
     * 该方法提供给云端使用，实现是通过proxy调用远端完成
     *
     * @param filter     过滤器
     * @param properties 多个属性
     * @param limit      limit
     * @param offset     offset
     * @param order      排序字符床
     * @return 搜索列表
     */
    @MethodService(name = "search", description = "搜索", auth = "read")
    public List<Map<String, Object>> search(RecordSet rs,
                                            @BaseService.Spec(doc = "过滤器") Filter filter,
                                            @BaseService.Spec(doc = "多个属性") List<String> properties,
                                            @BaseService.Spec(doc = "limit") Integer limit,
                                            @BaseService.Spec(doc = "offset") Integer offset,
                                            @BaseService.Spec(doc = "order") String order) {
        //覆盖本地搜索，提供给远端使用
        //1. filter中要把applicationId中的值移除，需要重新构建filter。
        String edgeAddress = getEdgeAddress(rs);

        //2. 通过代理调用searchProxy，拿到全部数据
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxyAndCheck(edgeAddress, new MetaAppVm());
        List<Map<String, Object>> installedAppList = edgeProxy.searchProxy(filter, initProperties(), limit, offset, order);
        //3. 查询云端本地应用市场的应用
        List<String> manualNames = installedAppList.stream()
                .filter(map -> "manual".equals(map.get("source")) && map.get("name") != null)
                .map(map -> (String) map.get("name"))
                .collect(Collectors.toList());

        if (!manualNames.isEmpty()) {
//            Map<String, Map<String, Object>> installedAppMap = installedAppList.stream()
//                    .collect(Collectors.toMap(map -> (String) map.get("name"), map -> map));

            List<Map<String, Object>> storeList = (List<Map<String, Object>>) getMeta().get("meta_app_store").call("search", Filter.in("name", manualNames), initProperties(), 0, 0, order);

            if (!storeList.isEmpty()) {
                updateState(storeList, installedAppList);
            }
        }

        // 4. 返回结果
        return JsonConvert.processList(installedAppList, Arrays.asList("product","category_ids"));
    }

    /**
     * 通过对比md5来更新已安装列表是否可更新
     *
     * @param storeList 列表storeList
     * @param installedAppList 已安装列表
     */
    private static void updateState(List<Map<String, Object>> storeList, List<Map<String, Object>> installedAppList) {
        for(Map<String, Object> appMap : installedAppList) {
            String appName = MapUtils.getString(appMap, "name");
            String appMd5 = MapUtils.getString(appMap, "md5");
            storeList.stream().filter(item -> StringUtils.equals(appName,MapUtils.getString(item, "name"))).findAny().ifPresent(storeMap -> {
                String installedMd5 = MapUtils.getString(storeMap,"md5");
                if(!StringUtils.equals(appMd5,installedMd5)) {
                    appMap.put("state", "updatable");
                }
            });
        }
    }

    @MethodService(name = "pub_search", description = "搜索(代理)", auth = "search")
    public List<JSONObject> pubSearch(@BaseService.Spec(doc = "过滤器") Filter filter,
                                      @BaseService.Spec(doc = "多个属性") List<String> properties,
                                      @BaseService.Spec(doc = "limit") Integer limit,
                                      @BaseService.Spec(doc = "offset") Integer offset,
                                      @BaseService.Spec(doc = "order") String order) {

        Map<String, Object> args = new HashMap<>();
        args.put("filter", filter);
        args.put("properties", properties);
        args.put("limit", limit);
        args.put("offset", offset);
        args.put("order", order);
        args.put("useDisplayForModel", true);
        Object result = (new MetaAppVm()).getMeta().call("base", "meta_app", "search", args, List.class);
        return JSONArray.parseArray(JSONObject.toJSONString(result), JSONObject.class);
    }

    /**
     * 该方法提供给云端使用，实现是通过proxy调用远端完成
     *
     * @param filter 过滤器
     * @return 统计数量
     */
    @MethodService(name = "count", description = "统计", auth = "search")
    public long count(RecordSet rs, @BaseService.Spec(doc = "过滤器") Filter filter) {
        String edgeAddress = getEdgeAddress(rs);
        //2. 通过代理调用countProxy统计返回的结果
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeAddress, new MetaAppVm());
        return edgeProxy.countProxy(filter);
    }

    @MethodService(name = "pub_count", description = "统计代理(代理)", auth = "read")
    public long pubCount(@BaseService.Spec(doc = "过滤器") Filter filter) {
        Map<String, Object> args = new HashMap<>();
        args.put("filter", filter);
        Object result = (new MetaAppVm()).getMeta().call("base", "meta_app", "count", args, Long.class);
        return Optional.ofNullable((long) result).orElse(0L);
    }

    @MethodService(name = "updateApp", description = "应用更新", auth = "updateApp")
    public JsonRpcServiceResponse updateApp(RecordSet rs, List<Map<String, Object>> edgeList, List<String> appList) {
        // 校验参数合法性
        if (CollectionUtils.isEmpty(edgeList) || CollectionUtils.isEmpty(appList)) {
            throw new IllegalArgumentException("未选择边端或未选择要更新的应用，无法更新！");
        }
        //把以applicationId为主的内容，填充为全值
        edgeList = EdgeRegistration.fillEdgeList(edgeList);
        Set<AppDataInfo> appDepends = MetaAppStoreVm.instance().findAppDataInfoSetByNames(appList);
        //直接生成traceId
        final String traceId = IdGenerator.nextId();
        //同步写入日志 20240417 要求的
        LogInstallVm.instance().logRecord(EnumLogRecordType.all,EnumLogActionType.update,
                traceId,appList,edgeList,appDepends.stream().map(JsonConvert::toMap).collect(Collectors.toList()));
        // 增加校验逻辑，确保可以更新
        checkUpdatable(appList,edgeList,appDepends);
        // 单边端单应用走同步逻辑
        for (Map<String, Object> edge : edgeList) {
            EdgeRegistration edgeRegistration = getEdgeRegistration(edge);
            updateEdge(edge, edgeRegistration);
            final String projectName = MapUtils.getString(edge,"projectName");
            Map<String, Object> args = createArgs(traceId,edge, appDepends, appList);
            String edgeAddress = edgeRegistration.getEdgeAddress();
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeAddress, new MetaAppVm());
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA),
                    EnumLogStatus.updating.name(), EnumLogMessage.updating_send.getMessage());
            if(isSingleEdge(edgeList)) {
                Map<String,Object> result = edgeProxy.updateAppProxy(args);
                if(StringUtils.equals(MapUtils.getString(result,"status"),EnumLogStatus.failed.name())) {
                    return JsonRpcServiceResponse.message(EnumLogMessage.updating_failed.getMessage());
                }
                return JsonRpcServiceResponse.message(EnumLogMessage.updating_succeeded.getMessage());
            }
            // 异步更新
            edgeProxy.updateAppAsyncProxy(args, result -> {
                        Map<String, Object> resultMap = JsonRpcClientUtil.getMapData(JSONObject.parseObject(result));
                        log.info(Constants.LOG_TRACE_INFO, MapUtils.getString(resultMap, "traceId"),
                                MapUtils.getString(resultMap, "projectName"),
                                MapUtils.getString(resultMap, "appName"),
                                MapUtils.getString(resultMap, "status"),
                                String.format("边端成功返回消息 %s", MapUtils.getString(resultMap, "message")));
            });
        }
        return JsonRpcServiceResponse.message(EnumLogMessage.response_update_message.getMessage());
    }

    /**
     * 校验APP是否在边端可以更新
     * @param appList 应用列表
     * @param edgeList 边端列表
     * @param dependList 依赖列表
     */
    public void checkUpdatable(List<String> appList,List<Map<String,Object>> edgeList,Set<AppDataInfo> dependList) {
        List<AppDataInfo> appDataInfoList = dependList.stream().filter(appDataInfo -> appList.contains(appDataInfo.getName())).collect(Collectors.toList());
        //每一边端进行校验
        for(Map<String,Object> edge : edgeList) {
            String projectName = MapUtils.getString(edge,"projectName");
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge,"edgeAddress"), new MetaAppVm());
            if(!edgeProxy.connect()) {
                throw new IllegalArgumentException(String.format("边端项目【%s】连接失败,不能更新",projectName));
            }
            List<Map<String,Object>> installedAppList = edgeProxy.findInstalledAppListProxy();
            for(AppDataInfo cloudApp : appDataInfoList) {
                for (Map<String, Object> edgeApp : installedAppList) {
                    //比对名称即可 和 md5 比对
                    if(StringUtils.equals(cloudApp.getName(),MapUtils.getString(edgeApp,"app_name"))
                            && StringUtils.equals(cloudApp.getMd5(),MapUtils.getString(edgeApp,"md5"))
                    ) {
                        throw new IllegalArgumentException(String.format("应用【%s】在边端项目【%s】已经是最新的，无需进行更新。",cloudApp.getName(),MapUtils.getString(edge,"projectName")));
                    }
                }
            }
        }
    }

    /**
     * 代理方法，更新app
     * @param rs
     * @return
     */
    @MethodService(name = "pub_updateApp", description = "应用更新", auth = "updateApp")
    public Map<String, Object> pubUpdateApp(RecordSet rs) {
        Map<String, Object> result = new HashMap<>();
        List<String> appList = JsonConvert.toJavaList(rs.getMeta().getArgument("appList"), String.class);
        List<Map<String, Object>> dependList = JsonConvert.toMapList(rs.getMeta().getArgument("dependList"));
        Map<String, Object> edge = JsonConvert.toMap(rs.getMeta().getArgument("edge"));
        String traceId = rs.getMeta().getArgumentStr("traceId", null);
        String projectName = MapUtils.getString(edge, "projectName");
        String applicationId = MapUtils.getString(edge, "applicationId");
        List<Map<String, Object>> apps = findByNames(appList);
        String step = "";
        log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.updating.name(), EnumLogMessage.updating_receive.getMessage());
        //边端创建安装记录
        LogInstallVm.instance().asyncLogRecord(EnumLogRecordType.edge,EnumLogActionType.update,traceId,appList, Collections.singletonList(edge),dependList);
        try {
            MetaAppStoreVm metaAppStoreVm = new MetaAppStoreVm();
            // 1.边端下载云端安装包并上传
            step = EnumLogMessage.step_down_and_up.getMessage();
            metaAppStoreVm.downAndUpApp(edge, dependList);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.updating.name(), EnumLogMessage.step_down_and_up.getMessage());
            // 2.边端上架
            step = EnumLogMessage.step_up_app.getMessage();
            metaAppStoreVm.upApp(appList);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.updating.name(), EnumLogMessage.step_up_app.getMessage());
            // 3. 边端更新逐个应用
            step = EnumLogMessage.step_updating_call.getMessage();
            updateEdgeApp(apps,edge);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.updating.name(), EnumLogMessage.step_updating_call.getMessage());
        } catch (Exception e) {
            String errorMsg = String.format("[%s]执行出错，出错原因%s" ,step,e.getMessage());
            result.put("status", EnumLogStatus.failed.name());
            result.put("errorMsg", errorMsg);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.failed.name(), EnumLogMessage.updating_failed.getMessage());
            //打印堆栈信息，方便调试
            log.error("更新过程中出现错误,错误信息如下：",e);
            if(!StringUtils.equals(e.getMessage(),EnumLogStatus.timeout.name())) {
                LogInstallVm.instance().asyncUpdateStatus(EnumLogRecordType.edge, traceId, applicationId, EnumLogStatus.failed.name(), errorMsg);
            }
            return result;
        }
        result.put("status", EnumLogStatus.updated.name());
        return result;
    }

    /**
     * 更新多个边端
     * @param appList 应用列表
     * @param edge 边端
     * @return 返回结果
     */
    public String updateEdgeApp(List<Map<String,Object>> appList,Map<String,Object> edge) {
        AtomicReference<String> result = new AtomicReference<>();
        for (Map<String, Object> app : appList) {
            // 3.边端更新应用
            Map<String, Object> args = new HashMap<>();
            args.put("ids", new String[]{MapUtils.getString(app, "id")});
            //设置30分钟超时
            Map<String,Object> context = CloudEdgeProxy.defaultContext(new HashMap<>());
            context.put(Constants.KEY_CONNECT_TIMEOUT,Constants.TIMEOUT_MINUTES);
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge, "edgeAddress"));
            edgeProxy.callWithHeader("base", "meta_app", "updateApp", context, args, resultText -> {
                log.debug("update app result : {}",resultText);
                result.set(JsonRpcClientUtil.getStringData(JSONObject.parseObject(resultText)));
            });
        }
        return result.get();
    }

    /**
     * 单边端判断
     *
     * @param edgeList
     * @return
     */
    private boolean isSingleEdge(List<Map<String, Object>> edgeList){
        return edgeList.size() == 1;
    }

    private EdgeRegistration getEdgeRegistration(Map<String, Object> edge) {
        return new EdgeRegistration().getByApplicationId(MapUtils.getString(edge, "applicationId"));
    }

    private void updateEdge(Map<String, Object> edge, EdgeRegistration edgeRegistration) {
        edge.putAll(EdgeRegistration.convertToMap(edgeRegistration));
    }

    private Map<String, Object> createArgs(String traceId,Map<String, Object> edge, Set<AppDataInfo> appDepends, List<String> appList) {
        Map<String, Object> args = new HashMap<>();
        args.put("traceId",traceId);
        args.put("edge", edge);
        args.put("dependList", appDepends);
        args.put("appList", appList);
        return args;
    }

    @MethodService(name = "uninstallApp", description = "应用卸载", auth = "uninstallApp")
    public JsonRpcServiceResponse uninstallApp(RecordSet rs,List<Map<String, Object>> edgeList, List<String> appList) {
        String[] ids = rs.getIds();

        if (ids == null || ids.length == 0 || StringUtils.isBlank(ids[0])) {
            throw new IllegalArgumentException("边端应用Id为空");
        }
        if(CollectionUtils.isEmpty(edgeList)) {
            throw new IllegalArgumentException("没有对应的项目");
        }
        //把以applicationId为主的内容，填充为全值
        edgeList = EdgeRegistration.fillEdgeList(edgeList);
        Set<AppDataInfo> appDepends = MetaAppStoreVm.instance().findAppDataInfoSetByNames(appList);
        List<Map<String,Object>> appDataInfoList = appDepends.stream().filter(appDataInfo -> appList.contains(appDataInfo.getName())).map(JsonConvert::toMap).collect(Collectors.toList());
        //直接生成traceId
        final String traceId = IdGenerator.nextId();
        //同步写入日志 20240417 要求的
        LogInstallVm.instance().logRecord(EnumLogRecordType.all,EnumLogActionType.uninstall,
                traceId,appList,edgeList,appDataInfoList);
        // 单边端单应用走同步逻辑
        for (Map<String, Object> edge : edgeList) {
            String projectName = MapUtils.getString(edge,"projectName");
            String applicationId =  MapUtils.getString(edge,"applicationId");
            // 查询云端是否对应的边端项目
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge, "edgeAddress"), new MetaAppVm());
            Map<String, Object> args = createArgs(traceId,edge, appDepends, appList);
            args.put("ids",ids);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA),
                    EnumLogStatus.uninstalling.name(), EnumLogMessage.uninstalling_send.getMessage());
            if(isSingleEdge(edgeList)) {
                if(edgeProxy.connect()) {
                    Map<String, Object> result = edgeProxy.uninstallAppProxy(args);
                    if (StringUtils.equals(MapUtils.getString(result, "status"), EnumLogStatus.failed.name())) {
                        LogInstallVm.instance().updateStatus(EnumLogRecordType.edge, traceId, applicationId, EnumLogStatus.failed.name(), EnumLogMessage.uninstalling_failed.getMessage());
                        return JsonRpcServiceResponse.message(EnumLogMessage.uninstalling_failed.getMessage());
                    }
                    LogInstallVm.instance().updateStatus(EnumLogRecordType.edge, traceId, applicationId, EnumLogStatus.uninstalled.name(), EnumLogMessage.uninstalling_succeeded.getMessage());
                    return JsonRpcServiceResponse.message(EnumLogMessage.uninstalling_succeeded.getMessage());
                }
                return JsonRpcServiceResponse.message(String.format("%s！原因：边端连接失败" ,EnumLogMessage.uninstalling_failed.getMessage()));
            }
            edgeProxy.uninstallAppAsyncProxy(args,result -> {
                Map<String, Object> resultMap = JsonRpcClientUtil.getMapData(JSONObject.parseObject(result));
                log.info(Constants.LOG_TRACE_INFO, MapUtils.getString(resultMap, "traceId"),
                        MapUtils.getString(resultMap, "projectName"),
                        MapUtils.getString(resultMap, "appName"),
                        MapUtils.getString(resultMap, "status"),
                        String.format("边端成功返回消息 %s", MapUtils.getString(resultMap, "message")));
            });
        }
        return JsonRpcServiceResponse.message(EnumLogMessage.response_uninstall_message.getMessage());
    }

    @MethodService(name = "pub_uninstallApp", description = "应用卸载(代理)", auth = "uninstallApp")
    public Map<String,Object> pubUninstallApp(RecordSet rs) {
        final Map<String,Object> result = new HashMap<>();
        List<String> appList = JsonConvert.toJavaList(rs.getMeta().getArgument("appList"), String.class);
        List<Map<String, Object>> dependList = JsonConvert.toMapList(rs.getMeta().getArgument("dependList"));
        Map<String, Object> edge = JsonConvert.toMap(rs.getMeta().getArgument("edge"));
        String traceId = rs.getMeta().getArgumentStr("traceId", null);
        String projectName = MapUtils.getString(edge, "projectName");
        String applicationId = MapUtils.getString(edge, "applicationId");
        String step = "";
        Map<String, Object> args = new HashMap<>();
        args.put("ids", rs.getMeta().getArgument("ids"));
        log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.uninstalling.name(), EnumLogMessage.uninstalling_receive.getMessage());
        //边端创建安装记录
        LogInstallVm.instance().asyncLogRecord(EnumLogRecordType.edge,EnumLogActionType.uninstall,traceId,appList, Collections.singletonList(edge),dependList);
        // 1. 边端卸载应用
        step = EnumLogMessage.step_uninstalling_call.getMessage();
        try {
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge, "edgeAddress"));
            edgeProxy.callWithHeader("base", "meta_app", "uninstallApp", new HashMap<>(), args, resultText -> {
                Map<String, Object> resultMap = JsonRpcClientUtil.getMapData(JSONObject.parseObject(resultText));
                if(WINDOW_LOCATION_RELOAD.equals(MapUtils.getString(resultMap, "js"))) {
                    result.put("status", EnumLogStatus.uninstalled.name());
                }
            });
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.updating.name(), EnumLogMessage.step_uninstalling_call.getMessage());
        } catch (Exception e) {
            String errorMsg = String.format("[%s]执行出错，出错原因%s" ,step,e.getMessage());
            result.put("status", EnumLogStatus.failed.name());
            result.put("errorMsg", errorMsg);
            log.debug(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.failed.name(), EnumLogMessage.updating_failed.getMessage());
            //打印堆栈信息，方便调试
            log.error("更新过程中出现错误,错误信息如下：",e);
            if(!StringUtils.equals(e.getMessage(),EnumLogStatus.timeout.name())) {
                LogInstallVm.instance().asyncUpdateStatus(EnumLogRecordType.edge, traceId, applicationId, EnumLogStatus.failed.name(), errorMsg);
            }
            return result;
        }
        return result;
    }

    @MethodService(name = "refreshApp", description = "更新种子数据", auth = "refreshApp")
    public JsonRpcServiceResponse refreshApp(RecordSet rs) {
        List<String> ids = JsonConvert.toJavaList(rs.getMeta().getArgument("ids"), String.class);
        if (CollectionUtils.isEmpty(ids)) {
            throw new IllegalArgumentException("边端应用Id为空，更新种子数据失败！");
        }
        String applicationId = rs.getMeta().getArgumentStr("applicationId", null);
        if (StringUtils.isBlank(applicationId)) {
            throw new IllegalArgumentException("没有对应的项目");
        }
        EdgeRegistration edge = new EdgeRegistration().getByApplicationId(applicationId);
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxyAndCheck(MapUtils.getString(edge, "edgeAddress"), new MetaAppVm());
        Map<String, Object> args = new HashMap<>();
        args.put("ids", ids);
        args.put("edge", edge);
        return Boolean.TRUE.equals(edgeProxy.refreshAppProxy(args)) ? JsonRpcServiceResponse.message(UPDATE_SUCCESS_MESSAGE) : JsonRpcServiceResponse.message(UPDATE_FAILURE_MESSAGE);
    }

    @MethodService(name = "pub_refreshApp", description = "更新种子数据(代理)", auth = "update")
    public Boolean pubRefreshApp(RecordSet rs) {
        AtomicReference<Boolean> result = new AtomicReference<>(true);
        List<String> ids = JsonConvert.toJavaList(rs.getMeta().getArgument("ids"), String.class);
        Map<String, Object> edge = JsonConvert.toMap(rs.getMeta().getArgument("edge"));
        Map<String, Object> args = new HashMap<>();
        args.put("ids", ids);
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge, "edgeAddress"));
        edgeProxy.callWithHeader("base", "meta_app", "refreshApp", new HashMap<>(), args, resultText -> {
            Map<String, Object> resultMap = JsonRpcClientUtil.getMapData(JSONObject.parseObject(resultText));
            result.set(UPDATE_SUCCESS_MESSAGE.equals(MapUtils.getString(resultMap, "message")));
        });
        return result.get();
    }

    @MethodService(name = "resetSeedData", description = "重置种子数据", auth = "resetSeedData")
    public JsonRpcServiceResponse resetSeedData(RecordSet rs) {
        List<String> ids = JsonConvert.toJavaList(rs.getMeta().getArgument("ids"), String.class);
        if (CollectionUtils.isEmpty(ids)) {
            throw new IllegalArgumentException("边端应用Id为空，重置种子数据失败！");
        }
        String applicationId = rs.getMeta().getArgumentStr("applicationId", null);
        if (StringUtils.isBlank(applicationId)) {
            throw new IllegalArgumentException("没有对应的项目");
        }
        EdgeRegistration edge = new EdgeRegistration().getByApplicationId(applicationId);
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxyAndCheck(MapUtils.getString(edge, "edgeAddress"), new MetaAppVm());
        Map<String, Object> args = new HashMap<>();
        args.put("ids", ids);
        args.put("edge", edge);
        return Boolean.TRUE.equals(edgeProxy.resetSeedDataProxy(args)) ? JsonRpcServiceResponse.message(RESET_SUCCESS_MESSAGE) : JsonRpcServiceResponse.message(RESET_FAILURE_MESSAGE);
    }

    @MethodService(name = "pub_resetSeedData", description = "重置种子数据(代理)", auth = "resetSeedData")
    public Boolean pubResetSeedData(RecordSet rs) {
        AtomicReference<Boolean> result = new AtomicReference<>(true);
        List<String> ids = JsonConvert.toJavaList(rs.getMeta().getArgument("ids"), String.class);
        Map<String, Object> edge = JsonConvert.toMap(rs.getMeta().getArgument("edge"));
        Map<String, Object> args = new HashMap<>();
        args.put("ids", ids);
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge, "edgeAddress"));
        edgeProxy.callWithHeader("base", "meta_app", "resetSeedData", new HashMap<>(), args, resultText -> {
            Map<String, Object> resultMap = JsonRpcClientUtil.getMapData(JSONObject.parseObject(resultText));
            result.set(RESET_SUCCESS_MESSAGE.equals(MapUtils.getString(resultMap, "message")));
        });
        return result.get();
    }

    @MethodService(name = "findInstalledAppList", description = "查询已安装应用列表", auth = "search")
    public List<Map<String, Object>> findInstalledAppList() {
        List<Map<String, Object>> result = getMeta().get("meta_app").search(Filter.AND(Filter.equal("state", "installed"), Filter.equal("source", "manual"), Filter.equal("is_delete", "0")), Collections.singletonList("*"), 0, 0, null);
        for (Map<String, Object> map : result) {
            map.put("app_name", map.get("name"));
            String appKey = String.format("%s.%s", map.get("app_name"), map.get("tag"));
            Optional<AppContainer> appContainerOpt = Optional.ofNullable(EngineContainer.getAppContainer(appKey));

            String version = appContainerOpt
                    .map(AppContainer::getAppDataInfo)
                    .map(AppDataInfo::getAppJsonObject)
                    .map(jsonObject -> jsonObject.containsKey("version") ? jsonObject.getString("version") : null)
                    .orElse(null);

            map.put("version", version);
        }

        return result;
    }
    /**
     * 根据应用名称列表搜索对应的MetaApp的记录
     *
     * @param appNames 应用市场的应用名称
     * @return 应用市场的类标
     */
    public List<Map<String, Object>> findByNames(List<String> appNames) {
        if (CollectionUtils.isEmpty(appNames)) {
            return null;
        }
        RecordSet rs = getMeta().get("meta_app", ArrayUtils.EMPTY_STRING_ARRAY);
        Object result = getMeta().get("meta_app").call("search", rs, Filter.in("name", appNames), Collections.singletonList("*"), 0, 0, null);
        return JsonConvert.toMapList(result);
    }


    @MethodService(name = "pub_findInstalledAppList", description = "已安装App列表(代理)", auth = "read")
    public List<Map<String, Object>> pubFindInstalledAppList() {
        return this.findInstalledAppList();
    }

    private String getEdgeAddress(RecordSet rs) {
        String applicationId = rs.getMeta().getArgumentStr("applicationId", null);
        if (StringUtils.isBlank(applicationId)) {
            throw new IllegalArgumentException("没有对应的项目");
        }
        // 查询云端是否对应的边端项目
        EdgeRegistration edgeRegistration = new EdgeRegistration().getByApplicationId(applicationId);
        return edgeRegistration.getEdgeAddress();
    }

    private List<String> initProperties() {
        //新建一个空的list
        List<String> properties = new ArrayList<>();
        properties.add("name");
        properties.add("display_name");
        properties.add("state");
        properties.add("source");
        properties.add("product");
        properties.add("category_ids");
        properties.add("summary");
        properties.add("tag");
        properties.add("md5");
        properties.add("update_date");
        return properties;
    }

}
