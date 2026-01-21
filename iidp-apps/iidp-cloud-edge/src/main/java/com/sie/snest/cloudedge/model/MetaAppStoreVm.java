package com.sie.snest.cloudedge.model;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.common.graph.MutableValueGraph;
import com.sie.snest.cloudedge.constant.*;
import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
import com.sie.snest.cloudedge.utils.OkHttpUtil;
import com.sie.snest.engine.api.jsonrpc.JsonRpcServiceResponse;
import com.sie.snest.engine.constant.ConfigConstant;
import com.sie.snest.engine.container.AppLifecycleProcess;
import com.sie.snest.engine.container.load.WebMode;
import com.sie.snest.engine.container.load.factory.LoaderFactory;
import com.sie.snest.engine.container.manger.IMetaManager;
import com.sie.snest.engine.container.manger.IMetaType;
import com.sie.snest.engine.container.manger.factory.IMetaFactory;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.data.service.BaseService;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.model.Loader;
import com.sie.snest.engine.model.loaders.AppDataInfo;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.*;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.DataType;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * @Description 应用市场视图模型，增加虚拟字段(选中的多个边端地址),副本数等，并增加安装接口,云边端端共同只有一个
 * @Author kinven
 * @Date 2024/2/27 15:21
 */
@Model(name = "ops_meta_app_store_vm", type = Model.ModelType.Data, description = "应用市场视图模型", displayName = "应用市场视图模型", isAbstract = Bool.True)
public class MetaAppStoreVm extends BaseModel<MetaAppStoreVm> {
    private static final Logger log = LoggerFactory.getLogger(MetaAppStoreVm.class);
    @Property(displayName = "项目名称")
    private String projectName;
    /**
     * 已经申请完成的
     */
    @Property(displayName = "申请ID")
    private String applicationId;
    @Property(displayName = "应用")
    private String name;
    @Property(displayName = "名称")
    private String display_name;
    @Property(displayName = "标签")
    private String tag;
    @Property(displayName = "版本")
    private String version;
    @Property(displayName = "产品线")
    private String product;
    @Property(displayName = "分类")
    private String category_ids;
    @Property(displayName = "类型")
    @Selection(values = {
            @Option(label = "应用", value = "application")
    })
    private String type;
    @Property(displayName = "状态")
    @Selection(values = {
            @Option(label = "可安装", value = "installable"),
            @Option(label = "安装中", value = "installing"),
            @Option(label = "可更新", value = "updatable"),
            @Option(label = "安装失败", value = "failed"),
            @Option(label = "已安装", value = "installed"),
            @Option(label = "已卸载", value = "uninstalled")
    })
    private String state;
    @Property(displayName = "是否上架")
    @Selection(values = {
            @Option(label = "上架", value = "up")
    })
    private String app_market;
    @Property(displayName = "摘要")
    private String summary;

    private String latest_version;
    private String description;

    private String author;

    private String company;

    private Double weight;

    private String url;

    private String icon;

    private Boolean application;

    private String license;

    @Property(dataType = DataType.FILE)
    private String jar_file_id;

    private String md5;
    private String view_file_id;

    private String source;

    private String loader_type;

    private String id_delete;

    private String kind;


    private String tenant_id;


    public static MetaAppStoreVm instance() {
        return new MetaAppStoreVm();
    }

    @MethodService(name = "edge_install_app", description = "安装", auth = "update")
    public JsonRpcServiceResponse edgeInstallApp(RecordSet rs,List<Map<String, Object>> edgeList,List<String> appList) {
        //云端调用边端进行安装
        if (CollectionUtils.isEmpty(edgeList)) {
            throw new IllegalArgumentException("请求的边端项目不能为空");
        }
        //填充相关的边端信息
        edgeList = EdgeRegistration.fillEdgeList(edgeList);
        //直接生成traceId
        final String traceId = IdGenerator.nextId();
        //获取应用市场的所有应用列表
        final Set<AppDataInfo> dependList = getAllAppWithDepends(appList);
        final List<Map<String,Object>> installedDependList = convertInstalledDependList(appList,edgeList,dependList);
        //校验是否可以安装
        checkInstalled(appList,edgeList,installedDependList);
        //同步写入日志 20240417 要求马上显示日志
        LogInstallVm.instance().logRecord(EnumLogRecordType.all, EnumLogActionType.install,
                traceId,appList,edgeList,installedDependList);
        for(Map<String,Object> edge : edgeList) {
            Map<String,Object> args = new HashMap<>();
            //获取应用中的依赖，形成依赖链（树状），把已经安装过的依赖排除
            List<Map<String,Object>> edgeInstallingList = installedDependList.stream().filter(item ->
                    !StringUtils.contains(MapUtils.getString(item,"applicationIds"),MapUtils.getString(edge,"applicationId"))
                ).collect(Collectors.toList());
            args.put("traceId",traceId);
            args.put("edge",edge);
            args.put("appList",appList);
            args.put("dependList",edgeInstallingList);
            String projectName = MapUtils.getString(edge,"projectName");
            //1. 根据rs中applicationId中的值，获取对应的边墩地址
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge,"edgeAddress"), new MetaAppStoreVm());
            if(!edgeProxy.connect()) {
                //更新状态，记录日志
                LogInstallVm.instance().asyncUpdateStatus(EnumLogRecordType.edge,
                        traceId,MapUtils.getString(edge,"applicationId"), EnumLogStatus.failed.getMessage(), EnumLogMessage.failed_call.getMessage());
                continue;
            }
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA),
                    EnumLogStatus.installing.name(),EnumLogMessage.installing_send);
            //2. 通过代理安装，内部是通过异步api调用完成
            edgeProxy.edgeInstallApp(args, result -> {
                Map<String, Object> resultMap = JsonRpcClientUtil.getMapData(JSONObject.parseObject(result));
                log.info(Constants.LOG_TRACE_INFO, MapUtils.getString(resultMap, "traceId"),
                        MapUtils.getString(resultMap, "projectName"),
                        MapUtils.getString(resultMap, "appName"),
                        MapUtils.getString(resultMap, "status"),
                        String.format("边端成功返回消息 %s", MapUtils.getString(resultMap, "message")));
            });
        }
        return JsonRpcServiceResponse.message(EnumLogMessage.response_message.getMessage());
    }

    /**
     * 边端执行安装
     * @param rs 请求参数
     * @return 返回成功标识
     */
    @MethodService(name = "pub_edge_install_app", description = "安装(代理)", auth = "update")
    public Map<String, Object> pubEdgeInstallApp(RecordSet rs) {
        Map<String, Object> result = new HashMap<>();
        Map<String, Object> edge = JsonConvert.toMap(rs.getMeta().getArgument("edge"));
        List<String> appList = JsonConvert.toJavaList(rs.getMeta().getArgument("appList"), String.class);
        List<Map<String, Object>> dependList = JsonConvert.toMapList(rs.getMeta().getArgument("dependList"));
        //从云端下载，从边端上传
        String traceId = rs.getMeta().getArgumentStr("traceId", null);
        String projectName = MapUtils.getString(edge, "projectName");
        String applicationId = MapUtils.getString(edge, "applicationId");
        result.put("traceId", traceId);
        result.put("applicationId", applicationId);
        result.put("projectName", projectName);
        result.put("appName", StringUtils.join(dependList.stream().map(item -> MapUtils.getString(item, "name")).iterator(), Constants.COMMA));
        String step = "";
        log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.installing.name(), EnumLogMessage.installing_receive.getMessage());
        //边端创建安装记录
        LogInstallVm.instance().asyncLogRecord(EnumLogRecordType.edge,EnumLogActionType.install,traceId,appList, Collections.singletonList(edge),dependList);
        try {
            // 3.云端下载和上传至本地应用
            step = EnumLogMessage.step_down_and_up.getMessage();
            downAndUpApp(edge, dependList);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.installing.name(), EnumLogMessage.step_down_and_up.getMessage());
            // 4. 本地上架
            step = EnumLogMessage.step_up_app.getMessage();
            //调整为所有的依赖都安装
            String message = upApp(dependList.stream().map(item -> MapUtils.getString(item,"name")).collect(Collectors.toList()));
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.installing.name(), String.format("%s %s",EnumLogMessage.step_up_app.getMessage(), message));
            // 5. 本地安装
            step = EnumLogMessage.step_installing_call.getMessage();
            //调整为所有的依赖都安装
            installApp(dependList.stream().map(item -> MapUtils.getString(item,"name")).collect(Collectors.toList()), edge);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.installing.name(), EnumLogMessage.step_installing_call.getMessage());
        } catch (Exception e) {
            String errorMsg = String.format("[%s]执行出错，出错原因：%s" ,step,e.getMessage());
            result.put("status", EnumLogStatus.failed.name());
            result.put("errorMsg", errorMsg);
            log.info(Constants.LOG_TRACE_INFO, traceId, projectName, StringUtils.join(appList, Constants.COMMA), EnumLogStatus.failed.name(), EnumLogMessage.installing_failed.getMessage());
            //打印堆栈信息，方便调试
            log.error("安装过程中出现错误,错误信息如下：",e);
            if(!StringUtils.equals(e.getMessage(),EnumLogStatus.timeout.name())) {
                LogInstallVm.instance().asyncUpdateStatus(EnumLogRecordType.edge, traceId, applicationId, EnumLogStatus.failed.name(), errorMsg);
            }
            return result;
        }
        //其它情况直接返回安装中的状态
        result.put("status", EnumLogStatus.installing.name());
        return result;
    }

    /**
     * 校验APP是否在边端已经安装
     * @param appList 应用列表
     * @param edgeList 边端列表
     * @param dependList 依赖列表
     */
    public void checkInstalled(List<String> appList,List<Map<String, Object>> edgeList,List<Map<String,Object>> dependList) {
        //每一边端进行校验
        for(Map<String,Object> edge : edgeList) {
            //比对主应用是否已经在边端中安装
            Optional<Map<String,Object>> optional = dependList.stream().filter(item ->
                appList.contains(MapUtils.getString(item, "name"))
                && StringUtils.contains(MapUtils.getString(item,"applicationIds"),MapUtils.getString(edge,"applicationId"))
            ).findAny();
            if (optional.isPresent()) {
                throw new IllegalArgumentException(String.format("应用【%s】已经在边端项目【%s】安装，请卸载后再进行安装", MapUtils.getString(optional.get(),"name"), MapUtils.getString(edge, "projectName")));
            }
        }
    }


    public List<Map<String,Object>> convertInstalledDependList(List<String> appList,List<Map<String,Object>> edgeList, Set<AppDataInfo> dependList) {
        if(CollectionUtils.isEmpty(dependList)) {
            return new ArrayList<>();
        }
        List<Map<String,Object>> result = dependList.stream().map(JsonConvert::toMap).collect(Collectors.toList());
        for(Map<String,Object> depend : result) {
            depend.put("applicationIds","");
            depend.put("installing",appList.contains(MapUtils.getString(depend,"name")));
        }
        for(Map<String,Object> edge : edgeList) {
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge,"edgeAddress"), new MetaAppVm());
            //确认能够连接蔡转换
            if(edgeProxy.connect()) {
                List<Map<String,Object>> installedAppList = edgeProxy.findInstalledAppListProxy();
                if(CollectionUtils.isNotEmpty(installedAppList)) {
                    for(Map<String,Object> depend : result) {
                        String applicationIds = MapUtils.getString(depend,"applicationIds");
                        //找到已安装列表中对应的应用
                        if(installedAppList.stream().anyMatch(item -> StringUtils.equals(MapUtils.getString(item,"app_name"), MapUtils.getString(depend,"name")))) {
                            //没有重复的，就放入
                            if(!StringUtils.contains(applicationIds,MapUtils.getString(edge,"applicationId"))) {
                                String[] applicationIdArray = StringUtils.split(applicationIds,Constants.COMMA);
                                applicationIds = StringUtils.join(ArrayUtils.add(applicationIdArray,MapUtils.getString(edge,"applicationId")),Constants.COMMA);
                            }
                        }
                        depend.put("applicationIds",applicationIds);
                    }
                }
            }
        }
        return result;
    }


    /**
     * 边端上架APP
     * @param appList 应用列表
     * @return 上架提示
     */
    public String upApp(List<String> appList) {
        List<Map<String, Object>> edgeApplist = findByNames(appList);
        if (CollectionUtils.isEmpty(edgeApplist)) {
            throw new RuntimeException("没有找到待安装的应用");
        }
        List<String> storeIds = edgeApplist.stream().map(item -> MapUtils.getString(item, "id")).collect(Collectors.toList());
        log.debug("MetaAppStoreIds:{}", storeIds);
        Map<String, Object> upAppArgs = new HashMap<>();
        upAppArgs.put("ids", storeIds);
        RecordSet upAppRs = getMeta().get("meta_app_store").browse(storeIds);
        upAppRs.getMeta().setArguments(upAppArgs);
        //需要重新构建recordset,采用批量上架功能
        log.debug("upAppArgs : {}", upAppArgs);
        Object result = upAppRs.call("upApp");
        getMeta().flush();
        getMeta().commit();
        return (String)result;
    }

    /**
     * 边端安装App
     * @param appList appList
     * @param edge 边端
     * @return 安装字符串
     */
    public String installApp(List<String> appList,Map<String,Object> edge) {
        AtomicReference<String> result = new AtomicReference<>("");
        List<Map<String, Object>> edgeApplist = findByNames(appList);
        if(CollectionUtils.isEmpty(edgeApplist)) {
            throw new RuntimeException("没有找到待安装的应用");
        }
        List<String> storeIds = edgeApplist.stream().map(item -> MapUtils.getString(item, "id")).collect(Collectors.toList());
        Map<String,Object> installArgs = new HashMap<>();
        installArgs.put("ids",storeIds.toArray(ArrayUtils.EMPTY_STRING_ARRAY));
        installArgs.put("replicas",MapUtils.getInteger(edge,"replicas",1));
        if(StringUtils.isNotBlank(MapUtils.getString(edge,"svcName"))) {
            installArgs.put("svcName", MapUtils.getString(edge,"svcName"));
        }
        if(StringUtils.isNotBlank(MapUtils.getString(edge,"appInstallHosts"))) {
            installArgs.put("appInstallHosts", MapUtils.getString(edge,"appInstallHosts"));
        }
        //设置30分钟超时
        Map<String,Object> context = CloudEdgeProxy.defaultContext(new HashMap<>());
        context.put(Constants.KEY_CONNECT_TIMEOUT,Constants.TIMEOUT_MINUTES);
        log.debug("installArgs : {}",installArgs);
        try {
            CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(MapUtils.getString(edge, "edgeAddress"));
            edgeProxy.callWithHeader("base", "meta_app_store", "installApp", context, installArgs, resultText -> {
                log.debug("installApp result : {}", resultText);
                result.set(JsonRpcClientUtil.getStringData(JSONObject.parseObject(resultText)));
            });
        } catch (Exception e) {
            log.warn("installApp error caused by {}", e.getMessage());
            throw new RuntimeException(EnumLogStatus.timeout.name());
        }
        return result.get();
    }

    /**
     * 获取所有应用市场的应用
     * @return 应用市场的应用
     */
    public List<AppDataInfo> listAllMetaAppStores() {
        ConfigUtils.loadAllConfig();
        String metaStoreType = ConfigConstant.ENGINE_STORE_META_MODE;
        String runMode = ConfigConstant.ENGINE_RUN_MODE;
        AppLifecycleProcess loader = LoaderFactory.getAppLoader(WebMode.of(runMode));
        IMetaManager metaManager = IMetaFactory.getMetaStoreManager(IMetaType.fromString(metaStoreType));
        loader.setMetaManager(metaManager);
        Loader.setLoader(loader);
        List<AppDataInfo> storeList = metaManager.listAllMetaAppStores();
        //原先就已经有的，由于转换为AppDataInfo后丢失了，故重新进行搜索获取
        List<String> ids = storeList.stream().map(AppDataInfo::getStoreAppId).collect(Collectors.toList());
        List<Map<String,Object>> allStoreList = getMeta().get("meta_app_store").search(Filter.in("id", ids), Arrays.asList("id","name","tag","version"),0, 0, null);
        for (Map<String, Object> row : allStoreList) {
            //比对两个后加上版本信息
            storeList.stream().filter(item -> StringUtils.equals(item.getStoreAppId(),MapUtils.getString(row, "id"))).findAny().ifPresent( appInfo -> {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("version", MapUtils.getString(row, "version"));
                appInfo.setAppConfig(jsonObject);
            });
        }
        return storeList;
    }

    /**
     * 根据应用市场获取依赖
     *
     * @param names 多个应用名称
     * @return 依赖列表
     */
    public Set<AppDataInfo> getAppDepends(@BaseService.Spec(doc = "应用名称") List<String> names, List<AppDataInfo> storeList) {
        if (CollectionUtils.isEmpty(names)) {
            throw new IllegalArgumentException("请求的应用名称不能为空");
        }
        List<Map<String,Object>> list = findByNames(names);
        Set<String> depends = new HashSet<>();
        MutableValueGraph<String, Integer> graph = GraphUtil.resolveAppDepends(storeList); //把应用列表解析为图
        for(Map<String,Object> appRs : list) {
            String tag = MapUtils.getString(appRs,"tag");
            String appName = MapUtils.getString(appRs,"name");
            String installAppName = String.format("%s.%s", appName, tag);
            depends.addAll(GraphUtil.getAppDepends(graph, installAppName)); //根据图算法，找出相关的依赖
        }
        Set<AppDataInfo> appList = new HashSet<>();
        for (String depend : depends) {
            AppDataInfo appDataInfo = storeList.stream().filter((appDataInfo1) ->
                    appDataInfo1.toString().equals(depend)
            ).findFirst().orElse(null);
            if (!Objects.isNull(appDataInfo)) {
                appList.add(appDataInfo);
            }
        }
        return appList;
    }

    /**
     * 获取所有应用的依赖，应用加依赖
     * @param names 应用名称列表
     * @return 应用列表+依赖
     */
    public Set<AppDataInfo> getAllAppWithDepends(List<String> names) {
        List<AppDataInfo> storeList = listAllMetaAppStores();
        Set<AppDataInfo> result = storeList.stream().filter(appDataInfo -> names.contains(appDataInfo.getName())).collect(Collectors.toSet());
        result.addAll(getAppDepends(names, storeList));
        return result;
    }

    /**
     * 根据名称来获取应用对应的appDataINfo
     * @param names 应用名称列表
     * @return 应用列表
     */
    public Set<AppDataInfo> findAppDataInfoSetByNames(List<String> names) {
        List<AppDataInfo> storeList = listAllMetaAppStores();
        return storeList.stream().filter(appDataInfo -> names.contains(appDataInfo.getName())).collect(Collectors.toSet());
    }

    /**
     * 远端下载APP，本地上传APP
     *
     * @param edge 边端
     * @param dependList 应用列表
     */
    @MethodService(name = "downAndUpApp", description = "远端下载APP，本地上传APP", auth = "update")
    public void downAndUpApp(Map<String, Object> edge, List<Map<String, Object>> dependList) {
        CloudRegistration cloudRegistration = (new CloudRegistration()).findByApplicationId(MapUtils.getString(edge, "applicationId"));
        String cloudAddress = cloudRegistration.getCloudAddress();
        CloudEdgeProxy cloudProxy = CloudEdgeProxy.proxyAndCheck(cloudAddress, new MetaAppStoreVm());
        for (Map<String, Object> app : dependList) {
            // 下载jar包
            File uploadDir = new File(ConfigConstant.APP_INSTALL_JAR_DIR_OR_APPS, "uploads");
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }
            String jarFileId = MapUtils.getString(app, "jarFileId");
            String jarFileName = MapUtils.getString(app, "jarFile");
            List<Map<String, Object>> attachmentList = new ArrayList<>();
            if (StringUtils.isNotEmpty(jarFileId) && StringUtils.isNotEmpty(jarFileName)) {
                File jarFile = new File(uploadDir, jarFileName);
                Map<String, Object> args = new HashMap<>();
                args.put("fileId", jarFileId);
                cloudProxy.downloadProxy(args, inputStream -> {
                    writeDownloadFile(inputStream, jarFile);
                });
                attachmentList.add(uploadAppFile(jarFile));
                if (jarFile.exists() && jarFile.length() > 0) {
                    jarFile.delete();
                }
            }
            //下载前端id包
            String viewFileId = MapUtils.getString(app, "viewFileId");
            String viewFileName = MapUtils.getString(app, "viewFile");
            if (StringUtils.isNotEmpty(viewFileId) && StringUtils.isNotEmpty(viewFileName)) {
                File viewFile = new File(uploadDir, viewFileName);
                Map<String, Object> args = new HashMap<>();
                args.put("fileId", viewFileId);
                cloudProxy.downloadProxy(args, inputStream -> {
                    writeDownloadFile(inputStream, viewFile);
                });
                attachmentList.add(uploadAppFile(viewFile));
                if (viewFile.exists() && viewFile.length() > 0) {
                    viewFile.delete();
                }
            }
            if (CollectionUtils.isEmpty(attachmentList)) {
                throw new RuntimeException("下载文件失败!");
            }
            //对结果进行转换值
            Map<String, String> fileIds = new HashMap<>();
            if (CollectionUtils.isNotEmpty(attachmentList)) {
                for (Map<String, Object> item : attachmentList) {
                    if (StringUtils.equals(MapUtils.getString(item, "content_type"), ".jar")) {
                        fileIds.put("jarFileId", MapUtils.getString(item, "id"));
                    } else if (StringUtils.equals(MapUtils.getString(item, "content_type"), ".zip")) {
                        fileIds.put("viewFileId", MapUtils.getString(item, "id"));
                    }
                }
            }
            //只要前端ID或者后端ID中任何一个不为空，则进行上传包。
            if (StringUtils.isEmpty(MapUtils.getString(fileIds, "jarFileId")) && StringUtils.isEmpty(MapUtils.getString(fileIds, "viewFileId"))) {
                throw new IllegalArgumentException("上传包不成功");
            }
            RecordSet uploadAppRs = getMeta().get("meta_app_store");
            Map<String, Object> uploadAppArgs = new HashMap<>();
            uploadAppArgs.put("jar_file_id", MapUtils.getString(fileIds, "jarFileId"));
            uploadAppArgs.put("view_file_id", MapUtils.getString(fileIds, "viewFileId"));
            uploadAppRs.getMeta().setArguments(uploadAppArgs);
            // 4. 本地创建记录
            getMeta().get("meta_app_store").call("create", uploadAppRs, Collections.singletonList(uploadAppArgs));
            getMeta().flush();
            getMeta().commit();
        }
    }


    /**
     * 根据边端提供的应用ID，获取边端节点或者服务
     * 已经过期了，暂时保留，不建议后面使用。
     * @see(ServiceNodeVm#getAllNodes)
     *
     * @param rs 记录
     * @return 高可用返回节点，分布式返回服务，其余返回空
     */
    @Deprecated
    @MethodService(name = "getAllNodes", description = "搜索边端节点和服务", auth = "search")
    public List<Map<String, Object>> getAllNodes(RecordSet rs) {
        String applicationId = rs.getMeta().getArgumentStr("applicationId", null);
        EdgeRegistration cloudRecord = (new EdgeRegistration()).getByApplicationId(applicationId);
        //判断模式，并进行请求
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxyAndCheck(cloudRecord.getEdgeAddress(), new ServiceNodeVm());
        if (StringUtils.equalsIgnoreCase(cloudRecord.getEdgeDeployType(), WebMode.DISTRIBUTED.name())) {
            //分布式节点
            return edgeProxy.allServiceNodeProxy();
        } else if (StringUtils.equalsIgnoreCase(cloudRecord.getEdgeDeployType(), WebMode.HIGHAVAILABLE.name())) {
            //高可用节点
            return edgeProxy.allHostNodeProxy();
        }
        //默认本地节点，返回对应的值
        return new ArrayList<>();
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
    public List<Map<String, Object>> search(RecordSet rs, @BaseService.Spec(doc = "过滤器") Filter filter,
                                            @BaseService.Spec(doc = "多个属性") List<String> properties,
                                            @BaseService.Spec(doc = "limit") Integer limit,
                                            @BaseService.Spec(doc = "offset") Integer offset,
                                            @BaseService.Spec(doc = "order") String order) {
        String applicationId = rs.getMeta().getArgumentStr("applicationId", null);
        if (StringUtils.isBlank(applicationId)) {
            throw new IllegalArgumentException("没有对应的项目");
        }
        RecordSet recordSet = this.getMeta().get("meta_app_store");
        // 查询云端是否对应的边端项目
        EdgeRegistration edgeRegistration = new EdgeRegistration().getByApplicationId(applicationId);
        String edgeAddress = edgeRegistration.getEdgeAddress();
        // 构造一个recordSet用来请求应用市场
        recordSet = setArg(rs, recordSet, limit, offset, order);
        List<Map<String, Object>> result = (List<Map<String, Object>>) getMeta().get("meta_app_store").call("search", recordSet, filter, properties, limit, offset, order);
        // 代理到边端查询边端已安装应用列表，然后判断是否可安装
        // 只判断来自应用市场的应用
        filter = Filter.equal("source", "manual");
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxyAndCheck(edgeAddress, new MetaAppVm());
        // 边端已安装列表
        List<Map<String, Object>> installedAppList = edgeProxy.searchProxy(filter, Collections.singletonList("name"), limit, offset, order);
        // 校验边端安装列表中的name是否存在于云端应用市场，如果存在则将result中的对应元素的"state"属性设置为"installed",否则设置为"installable"
        result.forEach((map) -> {
            String name = (String) map.get("name");
            if (installedAppList.stream().anyMatch((o) -> name.equals(o.get("name")))) {
                map.put("state", "installed");
            } else {
                map.put("state", "installable");
            }
        });
        return JsonConvert.processList(result, Arrays.asList("product","category_ids"));
    }

    /**
     * 初始化请求参数
     *
     * @param recordSet 请求
     * @param rs 原有rs
     * @param limit 条数
     * @param offset 开始未知
     * @param order 排讯
     * @return 新的recordSet
     */
    private RecordSet setArg(RecordSet recordSet, RecordSet rs, Integer limit, Integer offset, String order) {
        HashMap<String, Object> argMaps = new HashMap<>();
        // 设置properties参数
        argMaps.put("properties", initProperties());
        argMaps.put("limit", limit);
        argMaps.put("offset", offset);
        argMaps.put("order", order);
        Object filter = recordSet.getMeta().getArgument("filter");
        argMaps.put("filter", filter);
        argMaps.put("useDisplayForModel", true);
        rs.getMeta().setArguments(argMaps);
        return rs;
    }

    /**
     * 获取初始华的属性列表
     * @return 属性列表
     */
    private List<String> initProperties() {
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
        properties.add("meta_app_store_id");
        properties.add("view_file_id");
        return properties;
    }

    /**
     * 搜索方法（代理专用）
     * @param filter 过滤器
     * @param properties 多个属性
     * @param limit limit
     * @param offset offset
     * @param order 排讯字符床
     * @return 列表
     */
    @MethodService(name = "pub_search", description = "搜索(代理)", auth = "search")
    public List<JSONObject> pubSearch(@BaseService.Spec(doc = "过滤器") Filter filter,
                                      @BaseService.Spec(doc = "多个属性") List<String> properties,
                                      @BaseService.Spec(doc = "limit") Integer limit,
                                      @BaseService.Spec(doc = "offset") Integer offset,
                                      @BaseService.Spec(doc = "order") String order) {
        Object result = getMeta().get("meta_app_store").call("search", filter, properties, limit, offset, order);
        return JSONArray.parseArray(JSONObject.toJSONString(result), JSONObject.class);
    }

    /**
     * 该方法提供给云端使用，实现是通过proxy调用远端完成
     *
     * @param filter 过滤器
     * @return 统计数量
     */
    @Override
    public long count(@BaseService.Spec(doc = "过滤器") Filter filter) {
        filter = Filter.equal("app_market", "up");
        Object count = getMeta().get("meta_app_store").call("count", filter);
        return Long.valueOf(Optional.ofNullable(count).orElse(0).toString());
    }


    /**
     * 根据应用名称列表搜索对应的MetaApp的记录
     *
     * @param storeAppNames 应用市场的应用名称
     * @return 应用市场的类标
     */
    public List<Map<String, Object>> findByNames(List<String> storeAppNames) {
        if (CollectionUtils.isEmpty(storeAppNames)) {
            return null;
        }
        RecordSet rs = getMeta().get("meta_app_store", ArrayUtils.EMPTY_STRING_ARRAY);
        Object result = getMeta().get("meta_app_store").call("search", rs, Filter.in("name", storeAppNames), Collections.singletonList("*"), 0, 0, null);
        return JsonConvert.toMapList(result);
    }

    @MethodService(name = "pub_count", description = "统计(代理)", auth = "read")
    public long pubCount(@BaseService.Spec(doc = "过滤器") Filter filter) {
        Map<String, Object> args = new HashMap<>();
        args.put("filter", filter);
        Object result = (new MetaAppStoreVm()).getMeta().call("base", "meta_app_store", "count", args, Long.class);
        return Optional.ofNullable((long) result).orElse(0L);
    }

    /**
     * 云端下载App 代理专用 （边端向云端请求下载）
     * @param fileId 对象id
     */
    @MethodService(name = "pub_downloadApp", description = "云端下载App(代理）", auth = "read")
    public void pubDownLoadApp(String fileId) {
        RecordSet rs = getMeta().get("meta_attachment").browse(fileId);
        String fileName = rs.getStr("name");
        String key = rs.getStr("key");
        String contentType = rs.getStr("content_type");
        ByteArrayOutputStream outputStream = getMeta().getResponse().getByteArrayoutputStream();
        try (InputStream inputStream = downloadApp(fileName, key)) {
            // 打开并获取输入流
            if (inputStream != null) {
                // 现在可以从输入流中读取数据，这里只是简单打印
                byte[] buffer = new byte[1024];
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                }
            } else {
                outputStream.write("无法读取资源".getBytes());
            }
        } catch (Exception ignore) {

        }
        String encodedFileName = OkHttpUtil.encodedName(fileName);
        // 设置Content-Disposition头，让浏览器以附件形式下载，并指定了文件名
        getMeta().getResponse().setHeader("Content-Disposition", "attachment; filename=\"" + encodedFileName + "\"");

        // 指定 ContentType
        if (StringUtils.equals(contentType, ".jar")) { //后端文件
            getMeta().getResponse().setContentType("application/java-archive");
        } else if (StringUtils.equals(contentType, ".zip")) { //前端文件
            getMeta().getResponse().setContentType("application/zip");
        }
        getMeta().addArgument("@file_return", "true");
    }

    /**
     * 通过minio下载文件
     *
     * @param filename
     * @param key
     * @return
     */
    private InputStream downloadApp(String filename, String key) {
        String minioEndpoint = ConfigUtils.get("minio.endpoint");
        String minioAccessKey = ConfigUtils.get("minio.accessKey");
        String minioSecretKey = ConfigUtils.get("minio.secretKey");
        String minioBucketName = ConfigUtils.get("minio.bucketName");
        OssProperties ossProperties = new OssProperties(minioEndpoint, minioAccessKey, minioSecretKey, minioBucketName);
        MinioTemplate minioTemplate = MinioTemplate.getInstance(ossProperties);
        return minioTemplate.getObject(minioBucketName, key);
    }


    @Deprecated
    public List<Map<String, Object>> uploadAppFiles(List<File> files) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (File file : files) {
            if (file.exists()) {
                try (FileInputStream fis = new FileInputStream(file)) {
                    RecordSet recordSet = getMeta().get("base_file", new String[0]);
                    Object object = getMeta().get("base_file").call("putObject", recordSet, fis, file.getName(), (Object) null);
                    result.add(JsonConvert.toMap(object));
                } catch (Exception e) {
                    log.error("上传文件错误！错误信息：",e);
                    throw new RuntimeException("上传文件错误", e);
                }
            }
        }
        return result;
    }

    /**
     * 把inputStream写入文件的回调函数
     *
     * @param inputStream 输入流
     * @param file        写入的文件对象
     */
    public void writeDownloadFile(InputStream inputStream, File file) {
        String filePath = file.getAbsolutePath();
        if (file.exists()) {
            file.delete();
            file = new File(filePath);
        }
        try (FileOutputStream fileOutputStream = new FileOutputStream(file)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                fileOutputStream.write(buffer, 0, bytesRead);
            }
            log.debug("文件下载完成：{}", file.getAbsolutePath());
        } catch (Exception e) {
            log.error("文件下载错误", e);
            throw new RuntimeException("文件下载错误",e);
        }
    }

    /**
     * 根据文件山川到minio
     * @param file file
     * @return 返回结果
     */
    public Map<String, Object> uploadAppFile(File file) {
        Map<String, Object> result = new HashMap<>();
        String minioEndpoint = ConfigUtils.get("minio.endpoint");
        String minioAccessKey = ConfigUtils.get("minio.accessKey");
        String minioSecretKey = ConfigUtils.get("minio.secretKey");
        String minioBucketName = ConfigUtils.get("minio.bucketName");
        String modelId = "meta_app_store";
        String appId = "base";
        String description = "";
        OssProperties ossProperties = new OssProperties(minioEndpoint, minioAccessKey, minioSecretKey, minioBucketName);
        MinioTemplate minioTemplate = MinioTemplate.getInstance(ossProperties);
        if (file.exists()) {
            long fileSize = file.length();
            String originalFilename = file.getName();
            String contentType = StringUtils.substringAfterLast(originalFilename, ".");
            if (StringUtils.isNotBlank(contentType)) {
                contentType = "." + contentType;
            }
            String objectName = null;
            String md5 = null;
            try (FileInputStream fis = new FileInputStream(file)) {
                objectName = minioTemplate.putObject(fis, contentType, originalFilename, minioBucketName);
            } catch (Exception e) {
                log.error("上传包{}文件失败，失败原因:{}",file.getAbsolutePath(),e.getMessage());
                throw new RuntimeException("上传文件错误", e);
            }
            try (FileInputStream fis2 = new FileInputStream(file)) {
                if (!StringUtils.isBlank(objectName)) {
                    md5 = DigestUtils.md5Hex(fis2);
                }
            } catch (Exception e) {
                log.error("解析{}文件MD5失败，失败原因:{}",file.getAbsolutePath(),e.getMessage());
                throw new RuntimeException("解析MD5编码错误", e);
            }
            result.put("name", originalFilename);
            result.put("size", fileSize);
            result.put("content_type", contentType);
            result.put("key", objectName);
            result.put("md5", md5);
            result.put("bucket", minioBucketName);
            result.put("app_id", appId);
            result.put("model_id", modelId);
            result.put("description", description);
            RecordSet recordSet = getMeta().get("meta_attachment", new String[0]);
            RecordSet create = recordSet.create(result);
            result.put("id", create.getId());
        }
        log.debug("上传包{}成功",file.getAbsolutePath());
        return result;
    }

    @MethodService(name = "getSvcNameIsUnique" ,description = "判断服务名称是否唯一",auth="read")
    public Boolean getSvcNameIsUnique(String applicationId, String svcName) {
        EdgeRegistration edgeRegistration = new EdgeRegistration().findEdgeRegistration(applicationId);
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxyAndCheck(edgeRegistration.getEdgeAddress(), new MetaAppStoreVm());
        return edgeProxy.getSvcNameIsUniqueProxy(svcName);
    }


    @MethodService(name = "pub_getSvcNameIsUnique", description = "判断服务名称是否唯一(代理)",auth="read" )
    public Boolean pubGetSvcNameIsUnique(String svcName) {
        Object object = getMeta().get("meta_app_store").call("getSvcNameIsUnique", svcName);
        return (Boolean) object;
    }

}
