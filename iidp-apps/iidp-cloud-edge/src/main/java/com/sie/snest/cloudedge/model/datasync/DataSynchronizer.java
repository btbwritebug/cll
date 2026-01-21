package com.sie.snest.cloudedge.model.datasync;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.EnumDagStatus;
import com.sie.snest.cloudedge.constant.EnumDistributionRange;
import com.sie.snest.cloudedge.constant.EnumLogActionType;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.cloudedge.dag.DagEngine;
import com.sie.snest.cloudedge.dag.ExecutionContext;
import com.sie.snest.cloudedge.dag.ExecutionException;
import com.sie.snest.cloudedge.model.CloudEdgeProxy;
import com.sie.snest.cloudedge.utils.*;
import com.sie.snest.engine.constant.ConfigConstant;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.data.access.BussModelDataAccess;
import com.sie.snest.engine.data.access.ModelDataAccessFactory;
import com.sie.snest.engine.data.access.ModelTypeEnum;
import com.sie.snest.engine.db.relationdb.RelationDBAccessor;
import com.sie.snest.engine.db.relationdb.provider.SqlProvider;
import com.sie.snest.engine.exception.ValidationException;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.ConfigUtils;
import com.sie.snest.engine.utils.MinioTemplate;
import com.sie.snest.engine.utils.OssProperties;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.cache.RedisHelper;
import com.sie.snest.sdk.db.DbUtils;
import org.apache.avro.Schema;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

import static com.sie.snest.cloudedge.constant.Constants.COMMA;
import static com.sie.snest.cloudedge.constant.Constants.REDIS_LOCK_MODEL_KEY;
import static com.sie.snest.cloudedge.dag.DagConstants.*;
import static com.sie.snest.engine.utils.ConfigUtils.config;

@Model(name = "ops_data_synchronizer", type = Model.ModelType.Data, displayName = "数据同步工具", description = "数据同步工具", isAbstract = Bool.True, isAutoLog = Bool.True)
public class DataSynchronizer extends BaseModel<DataSynchronizer> {
    private static final Logger log = LoggerFactory.getLogger(DataSynchronizer.class);

    public void initContext(ExecutionContext context) {
        // 根据ruleCode 查找到对应的 DataRule
        // 根据ruleCode 查找到对应的 DataRuleReceiverRecord
        // for循环每一个DatRuleReceiverRecord

    }

    public void closeContext(ExecutionContext context) {
        // 关闭context。
    }

    /**
     * 默认流程如下：
     * checkModel -> countPage -> zipAvro -> uploadAvroZip -> backUpData -> downloadAvroZip -> unzipAvro
     * @param dataRule 数据规则
     * @param context 上下文
     * @return 具体的code
     */
    public String createDagFromDataRule(Map<String,Object> dataRule,ExecutionContext context) {
        // 全流程
        // List<String> nodeNames = Arrays.asList("checkModel","countPage","zipAvro" ,"uploadAvroZip" ,"backupData" ,"downloadAvroZip" ,"unzipAvro" );
//        List<String> nodeNames = Arrays.asList("checkModel","countPage","zipAvro" ,"uploadAvroZip","downloadAvroZip" ,"backupData","unzipAvro" );
        List<String> nodeNames = Arrays.asList("checkModel","calculatePage","engineProxy","backupData","clearData","loadRemoteData");
        //通过DataRule相关的参数设置为对应流程，动态进行构建。
        List<Map<String,Object>> nodeList = getMeta().get("dag_node_template").search(Filter.in("code",nodeNames),Collections.singletonList("*"),0,0,null);
        if(CollectionUtils.isEmpty(nodeList) || nodeList.size() != nodeNames.size()) {
            throw new ValidationException("在DAG引擎节点模板中没有找到对应的节点！");
        }
        //全量
        String distributionRange = MapUtils.getString(dataRule,"distributionRange");
        //备份
        String backupSetting = MapUtils.getString(dataRule,"backupSetting");
        String exceptionHandling = MapUtils.getString(dataRule,"exceptionHandling");
        String conflictResolution = MapUtils.getString(dataRule,"conflictResolution");
        JSONObject dagGraph = new JSONObject();
        dagGraph.put("id","dataSyncDag");
        dagGraph.put("code","dataSyncDag");
        dagGraph.put("name","数据同步");
        dagGraph.put("dagType","auto");
        dagGraph.put("description","数据同步");
        dagGraph.put("config",new JSONObject());
        List<JSONObject> nodes = new ArrayList<>();
        if(StringUtils.equals(distributionRange, EnumDistributionRange.FULL.getCode())) {
            addNode(nodes,nodeList,"checkModel","model");
            addNode(nodes,nodeList,"calculatePage","model");
//            addNode(nodes,nodeList,"countPage","model");
            addNode(nodes,nodeList,"engineProxy","engineProxy");
//            addNode(nodes,nodeList,"zipAvro","model");
//            addNode(nodes,nodeList,"uploadAvroZip","model");
//            JSONObject downloadAvroZipNode = addNode(nodes,nodeList,"downloadAvroZip","proxy");
//            mergeNodeConfig(downloadAvroZipNode,"serviceName","pub_downloadAvroZip");
            if(StringUtils.equals(backupSetting,"1")) {
                JSONObject backupDateNode = addNode(nodes,nodeList,"backupData","model");
                mergeNodeConfig(backupDateNode,"serviceName","backupData");
//                mergeNodeConfig(backupDateNode,"serviceName","pub_backupData");
            }
            JSONObject clearDataNode = addNode(nodes,nodeList,"clearData","model");
            mergeNodeConfig(clearDataNode,CONFLICT_RESOLUTION,conflictResolution);

            JSONObject loadDataNode = addNode(nodes,nodeList,"loadRemoteData","model");
            //冲突处理策略
            mergeNodeConfig(loadDataNode,CONFLICT_RESOLUTION,conflictResolution);
//            JSONObject unzipAvroNode = addNode(nodes,nodeList,"unzipAvro","proxy");
            //异常处理
            if(StringUtils.equals(exceptionHandling,"1")) {
                mergeNodeConfig(loadDataNode,EXCEPTION_HANDLE_ENABLED,true);
            }
//            mergeNodeConfig(unzipAvroNode,CONFLICT_RESOLUTION,conflictResolution);
//            mergeNodeConfig(unzipAvroNode,"serviceName","pub_unzipAvro");

        }
        dagGraph.put("nodes",nodes);
        List<JSONObject> edges = new ArrayList<>();
        //根据nodes节点两两结对完成
        for(int i = 0;i<nodes.size()-1;i++) {
            JSONObject edge = new JSONObject();
            edge.put("source",nodes.get(i).getString("id"));
            edge.put("target",nodes.get(i+1).getString("id"));
            edge.put("id",nodes.get(i).getString("id")+"_"+nodes.get(i+1).getString("id"));
            edges.add(edge);
        }
        dagGraph.put("edges",edges);
        List<String> subDagCodes = nodes.stream().filter(node ->
            Optional.ofNullable(node.getJSONObject("config")).orElse(new JSONObject()).containsKey("subDagCode")
        ).map(node ->
               node.getJSONObject("config").getString("subDagCode")
        ).collect(Collectors.toList());
        List<Map<String,Object>> subDagList = getMeta().get("dag_template").search(Filter.in("code",subDagCodes),Collections.singletonList("*"),0,0,null);
        //进行Dag图的JSON组装。
        dagGraph.put("subDags",subDagList);
        context.setDagTemplate(dagGraph);
        return dagGraph.getString("code");
    }

    private JSONObject getNodeByList(List<Map<String,Object>> nodeList,String nodeCode) {
        for (Map<String, Object> node : nodeList) {
            if (StringUtils.equals(MapUtils.getString(node, "code"), nodeCode)) {
                return new JSONObject(node);
            }
        }
        return new JSONObject();
    }

    private JSONObject addNode(List<JSONObject> nodes,List<Map<String,Object>> nodeList, String nodeCode,String type) {
        JSONObject node = getNodeByList(nodeList,nodeCode);
        if(StringUtils.isEmpty(type)) {
            type = "model";
        }
        if(!node.isEmpty()) {
            node.put("type",type);
            nodes.add(node);
        }
        return node;
    }

    private void mergeNodeConfig(JSONObject node,String key,Object value) {
        JSONObject nodeConfig = Optional.ofNullable(node.getJSONObject("config")).orElse(new JSONObject());
        nodeConfig.put(key,value);
        node.put("config",nodeConfig);
    }


    /**
     * 直接执行数据规则
     * @param ruleId 规则ID
     */
    @MethodService(name="syncData" ,description = "执行数据同步",auth = "update")
    public String syncData(String ruleId) {
        // 根据ruleCode 查找到对应的 DataRule
        Map<String,Object> dataRule = validateDataRule(ruleId);
        List<Map<String, Object>> dataReceivers = DataRuleReceiverRecord.instance().findEnableDataReceiversByRuleId(ruleId);
        if(CollectionUtils.isEmpty(dataReceivers)) {
            throw new ValidationException("没有启用的数据接收端！");
        }
        return syncDataAll(dataRule,dataReceivers);
    }

    /**
     * 直接执行数据规则
     * @param ruleId 规则ID
     * @param receiver 接收端
     */
    @MethodService(name="syncDataSingle" ,description = "执行数据同步(单个接收端)",auth = "update")
    public String syncDataSingle(String ruleId,String receiver) {
        // 根据ruleCode 查找到对应的 DataRule
        Map<String,Object> dataRule = validateDataRule(ruleId);
        List<Map<String, Object>> dataReceivers = DataRuleReceiverRecord.instance().findEnableDataReceiversByRuleId(ruleId);
        dataReceivers = dataReceivers.stream().filter(item -> StringUtils.equals(MapUtils.getString(item,"id"),receiver)).collect(Collectors.toList());
        if(CollectionUtils.isEmpty(dataReceivers)) {
            throw new ValidationException("没有启用的数据接收端！");
        }
        return syncDataAll(dataRule,dataReceivers);
    }

    public String syncDataAll(Map<String,Object> dataRule,List<Map<String, Object>> dataReceivers) {
        List<JSONObject> modelList = getModels(dataRule);
        List<String> modelNames =  modelList.stream().map(model -> MapUtils.getString(model,"name")).collect(Collectors.toList());;
        if(checkLockModel(modelNames)) {
            throw new ValidationException("已有进行中任务，请稍后再试！");
        }
        // 根据ruleCode 查找到对应的 DataRuleReceiverRecord
        for(JSONObject model : modelList) {
            String appName = model.getString("appName");
            String modelName = model.getString("name");
            // 循环每一个DatRuleReceiverRecord
            for (Map<String, Object> dataReceiver : dataReceivers) {
                //根据数据规则创建执行上下文，包括配置
                ExecutionContext context = DagEngine.me().createContext();
                String dagCode = createDagFromDataRule(dataRule, context);
                context.setDataRule(new JSONObject(dataRule));
                context.setDataReceiver(new JSONObject(dataReceiver));
                context.setAppName(appName);
                context.setModelName(modelName);
                context.mergeVariable("actionType", EnumLogActionType.manualSync.name());
                initContext(context);
                //根据数据规则异步执行
                getMeta().get(this.getModelName()).callAsync("startDag",dagCode, context);
            }
        }
        return "success";
    }

    private Map<String,Object> validateDataRule(String ruleId) {
        Optional<Map<String,Object>> dataRule = DataRule.instance().findEnabledDataRuleById(ruleId);
        if(!dataRule.isPresent()) {
            throw new ValidationException("规则没有启用或者不在生效范围内");
        }
        return dataRule.get();
    }

    private List<JSONObject> getModels(Map<String,Object> dataRule) {
        List<Map<String,Object>> list = DataRule.instance().getAppModels(dataRule);
        return JsonConvert.toJavaList(list,JSONObject.class);
    }

    public void startDag(String dagCode,ExecutionContext context) {
        try {
            //打开日志
            context.mergerConfig(LOG_DAG_ENABLED, true);
            //模型加锁
            lockModel(Collections.singletonList(context.getModelName()));
            DagEngine.me().getDagScheduler().schedule(dagCode, context);
        } catch (Exception e) {
            log.error("执行失败，原因：",e);
            throw e;
        } finally {
            //模型解锁
            unlockModel(Collections.singletonList(context.getModelName()));
            //恢复日志
            context.mergerConfig(LOG_DAG_ENABLED, true);
            closeContext(context);
        }
    }

    public void startSubDag(String dagCode,ExecutionContext context) {
        try {
            //关闭日志执行
            context.mergerConfig(LOG_DAG_ENABLED,false);
            DagEngine.me().getDagScheduler().schedule(dagCode, context);
        } catch (Exception e) {
            log.error("执行失败，原因：",e);
            throw e;
        } finally {
            //恢复日志
            context.mergerConfig(LOG_DAG_ENABLED,true);
            closeContext(context);
        }

    }

    /**
     * 对模型进行校验，其中properties不能为空或者*，如果没有的则填充为全部的
     * 其中variable的参数结构如下
     * {
     *      "models":{
     *          "modelId": ""
     *          "modelName": "",
     *          "tableName": "",
     *          "metaProperties":
     *          "properties": [{"name":"","dataType":"string"}],
     *          "filter":[["","",""]]
     *      }
     * }
     * @param context 上下文
     */
    @MethodService(name = "checkModel", description = "校验模型", auth = "search")
    public void checkModel(ExecutionContext context) {
        log.debug("checkModel,dag :{},node: {}", context.getCurrentDag().getString("name"), context.getCurrentNode().getString("code"));
        JSONObject modelsVariable = context.getJsonVariables("models");
        //查询发送端的models模型以及properties属性。
        //context.getModelName()
        JSONObject receiver = context.getDataReceiver();
        // 接收端地址
        String proxyAddress = receiver.getString("address");
        // 查询发起端的模型全部信息
        Map<String, Object> senderModelInfo = new MetaModelVm().getModelByNameAndAppName(context.getModelName(), context.getAppName());

        // 查询接收端模型的全部信息
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(proxyAddress, new MetaModelVm());
        if (!proxy.connect()) {
            throw new ExecutionException("与接收端连接失败，请检查网络连接重试", context);
        }
        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("modelName", context.getModelName());
        paramMap.put("appName", context.getAppName());
        Map<String, Object> receiverModelInfo = proxy.getModelInfoProxy(paramMap);
        // 对比senderModelInfo和receiverModelInfo
        try {
            validateModels(senderModelInfo, receiverModelInfo);
        } catch (Exception e) {
            throw new ExecutionException(e.getMessage());
        }

        modelsVariable.put("modelId", MapUtils.getString(senderModelInfo, "model_Id"));
        modelsVariable.put("modelName", MapUtils.getString(senderModelInfo, "name"));
        modelsVariable.put("tableName", MapUtils.getString(senderModelInfo, "tableName"));

        // 过滤modelName以及properties属性
        List<Map<String, Object>> properties = (List<Map<String, Object>>) MapUtils.getObject(senderModelInfo, "properties");
        // 原生的模型属性
        List<Map<String, String>> metaProperties = properties.stream()
                .filter(Objects::nonNull) // Filter out null maps
                .map(property -> {
                    Map<String, String> propertyMap = new HashMap<>();
                    propertyMap.put("name", MapUtils.getString(property, "name"));
                    propertyMap.put("dataType", MapUtils.getString(property, "data_type"));
                    return propertyMap;
                })
                .collect(Collectors.toList());

        //根据dataRule中的syncFields字段中,properties属性如果为空或者*,则不更新variable
        modelsVariable.put("metaProperties", metaProperties);
        // TODO
        modelsVariable.put("properties",new ArrayList<>());
        modelsVariable.put("filter", new JSONArray());
    }

    /**
     * 校验发送端和接收端模型是否一致
     * @param senderModelInfo
     * @param receiverModelInfo
     * @return
     * @throws Exception
     */
    public static boolean validateModels(Map<String, Object> senderModelInfo, Map<String, Object> receiverModelInfo) throws Exception {
        if (senderModelInfo.equals(receiverModelInfo)) {
            return true;
        } else {
            StringBuilder differences = new StringBuilder();
            for (String key : senderModelInfo.keySet()) {
                if (!Objects.equals(senderModelInfo.get(key), receiverModelInfo.get(key))) {
                    differences.append(String.format("Difference in key '%s': '%s' vs '%s'%n",
                            key, senderModelInfo.get(key), receiverModelInfo.get(key)));
                }
            }
            throw new ExecutionException("发起端和接收端模型信息不匹配: " + differences);
        }
    }


    /**
     * 对模型进行统计和分页
     * 其中variable的参数结构如下
     * {
     *      "pages":{
     *          "pageSize": 10000,
     *          "totalRecords": 100,
     *          “totalPages“：1,
     *          "currentPage": 1,
     *          "offset": 0
     *      }
     * }
     * @param context 上下文
     */
    @MethodService(name ="countPage" ,description = "分页",auth = "search")
    public void countPage(ExecutionContext context) {
        log.debug("countPage,dag :{},node: {} config: {}",context.getCurrentDag().getString("name"),context.getCurrentNode().getString("code"),context.getConfig());
        JSONObject modelsVariable = context.getJsonVariables("models");
        Filter filter = Filter.parse(modelsVariable.getJSONArray("filter"));
        // 不能使用 RecordSet 的 count，分布式环境下，如果数据量比较少，返回的是 Integer
        // 但是 RecordSet 强行转成 Long 类型
        Object totalRecordsObj = getMeta().get((context.getModelName())).call("count", filter);
        long totalRecords;
        try {
            totalRecords = Long.parseLong(totalRecordsObj.toString());
        } catch (NumberFormatException e) {
            throw new RuntimeException("查询数据总条数错误，model:" + context.getModelName(), e);
        }

        JSONObject pages = context.getJsonVariables("pages");
        long pageSize = MapUtils.getLong(context.getConfig(),"pageSize",10000L);
        long totalPages = PaginationUtil.countTotalPage(pageSize,totalRecords);
        pages.put("pageSize",pageSize);
        pages.put("totalRecords",totalRecords);
        pages.put("totalPages", totalPages);
        //记录日志条数
        getMeta().get("ops_log_data_rule").call("logDagRecord",context, EnumLogStatus.running.name(), null);

        if (totalRecords <= 0) {
            context.setStatus(EnumDagStatus.breaked.name());
            return;
        }

        //循环记录条数
        for(long i = 1; i <= totalPages; i++) {
            // 在这里执行循环体内的操作
            pages.put("currentPage",i);
            pages.put("offset",PaginationUtil.countOffset(pageSize,i));
            startSubDag(MapUtils.getString(context.getConfig(),"subDagCode"),context);
        }
    }

    @MethodService(name ="calculatePage" ,description = "分页",auth = "search")
    public void calculatePage(ExecutionContext context) {
        log.debug("countPage,dag :{},node: {} config: {}",context.getCurrentDag().getString("name"),context.getCurrentNode().getString("code"),context.getConfig());
        JSONObject modelsVariable = context.getJsonVariables("models");
        Filter filter = Filter.parse(modelsVariable.getJSONArray("filter"));
        Object totalRecordsObj = getMeta().get((context.getModelName())).call("count",filter);
        long totalRecords;
        try {
            totalRecords = Long.parseLong(totalRecordsObj.toString());
        } catch (NumberFormatException e) {
            throw new RuntimeException("查询数据总条数错误，model:" + context.getModelName(), e);
        }
        if(totalRecords == 0) {
            context.setStatus(EnumDagStatus.breaked.name());
            return;
//            throw new ValidationException("只有0条数据，执行结束！");
        }
        JSONObject pages = context.getJsonVariables("pages");
        long pageSize = MapUtils.getLong(context.getConfig(),"pageSize",10000L);
        long totalPages = PaginationUtil.countTotalPage(pageSize,totalRecords);
        pages.put("pageSize",pageSize);
        pages.put("totalRecords",totalRecords);
        pages.put("totalPages", totalPages);
        //记录日志条数
        getMeta().get("ops_log_data_rule").call("logDagRecord",context, EnumLogStatus.running.name(), null);
        pages.put("currentPage",1);
        pages.put("offset",0);
    }

    @MethodService(name ="pub_searchData" ,description = "导出Avro文件",auth = "search")
    public List<Map<String,Object>> pubSearchData(ExecutionContext context) {
        JSONObject pages = context.getJsonVariables("pages");
        JSONObject modelsVariable = context.getJsonVariables("models");
        Filter filter = Filter.EMPTY_FILTER;
        if(CollectionUtils.isNotEmpty(modelsVariable.getJSONArray("filter"))) {
            filter = Filter.parse(modelsVariable.getJSONArray("filter"));
        }
        List<String> properties = Collections.singletonList("*");
        if(CollectionUtils.isNotEmpty(modelsVariable.getJSONArray("properties"))) {
            properties = modelsVariable.getJSONArray("properties").toJavaList(String.class);
        }
        String modelName = context.getModelName();
        int limit = pages.getInteger("pageSize");
        int offset = pages.getInteger("offset");
        List<Map<String, Object>> result = new ArrayList<>();
        try {
//            log.info("pubSearchData , modelName= {},filter= {}, properties= {}, limit={}, offset={}",modelName,filter, properties, limit, offset);
            result = getMeta().get(modelName).search(filter, properties, limit, offset, null);
        } catch (Exception e) {
            log.error("pubSearchData error!",e);
            throw new ExecutionException(e.getMessage());
        }
        return result;
    }

    /**
     *
     * 其中variable的参数结构如下
     * {
     *      "pages":{
     *          "pageSize": 10000,
     *          "totalRecords": 100,
     *          “totalPages“：1,
     *          "currentPage": 1,
     *          "offset": 0
     *      },
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          “dataFilePath“：""
     *          "current": "";
     *      }
     * }
     * @param context 上下文
     */
    @MethodService(name ="exportAvroByPage" ,description = "导出Avro文件",auth = "search")
    public void exportAvroByPage(ExecutionContext context) {
        log.debug("exportAvroByPage,dag :{},node: {} pages: {}",context.getCurrentDag().getString("name"),context.getCurrentNode().getString("code"),context.getVariables().getJSONObject("pages").toJSONString());
        JSONObject pages = context.getJsonVariables("pages");
        JSONObject modelsVariable = context.getJsonVariables("models");
        JSONObject avroFilesVariable = context.getJsonVariables("avroFiles");
        Filter filter = Filter.parse(modelsVariable.getJSONArray("filter"));
        List<Map<String,Object>> propertiesList = JsonConvert.toMapList(modelsVariable.getJSONArray("metaProperties"));
        List<String> properties = propertiesList.stream().map(property -> MapUtils.getString(property,"name")).collect(Collectors.toList());
        String modelName = modelsVariable.getString("modelName");
        // 根据模型名、模型属性、属性类型构建Schema
        int limit = pages.getInteger("pageSize");
        int offset = pages.getInteger("offset");
        long currentPage = pages.getLong("currentPage");
        List<Map<String,Object>> records = getMeta().get(modelName).search(filter,properties,limit,offset,null);
        // 序列化数据到Avro文件，如果文件不存在或者record已达上限1w行则新创建文件，如果文件record不够1万行，则继续追加。
        String dataFilePath = avroFilesVariable.getString("dataFilePath");
        if(StringUtils.isEmpty(dataFilePath)) {
            File basePath = new File(ConfigConstant.APP_INSTALL_JAR_DIR_OR_APPS, "data");
            if(!basePath.exists()) {
                basePath.mkdir();
            }
            dataFilePath = basePath.getAbsolutePath();
            avroFilesVariable.put("dataFilePath",dataFilePath);
        }
        String avroFileName = String.format("%s_%s.avro",modelName,currentPage);
        File avroFile = new File(dataFilePath,avroFileName);
        if(avroFile.exists()) {
            avroFile.delete();
        }
        JSONArray jsonArray = avroFilesVariable.getJSONArray("avroFile");
        if(CollectionUtils.isEmpty(jsonArray)) {
            jsonArray = new JSONArray();
            avroFilesVariable.put("avroFile",jsonArray);
        }
        jsonArray.add(avroFileName);
        try {
            AvroUtil.serializeAvroFiles(avroFile.getAbsolutePath(), modelName, propertiesList, records);
        } catch (Exception e) {
            //因为在子任务中。
            throw new ExecutionException(e.getMessage());
        }
    }


    /**
     * 压缩打包avro文件
     * 其中variable的参数结构如下：
     * {
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          "dataFilePath":"",
     *      }
     * }
     * @param context 上下文
     */
    @MethodService(name = "zipAvro", description = "压缩打包avro文件", auth = "search")
    public void zipAvro(ExecutionContext context) {
        log.debug("zipAvro,dag :{},node: {},avroFile: {}", context.getCurrentDag().getString("name"), context.getCurrentNode().getString("code"), context.getVariables().getJSONObject("avroFiles").toJSONString());
        JSONObject avroFilesVariable = context.getJsonVariables("avroFiles");
        String dataFilePath = avroFilesVariable.getString("dataFilePath");
        JSONArray avroFileList = avroFilesVariable.getJSONArray("avroFile");
        List<String> avroFilePaths = new ArrayList<>();
        for (Object avroFile : avroFileList) {
            File avroFileObj = new File(dataFilePath, avroFile.toString());
            if(AvroUtil.hasRecords(avroFileObj.getAbsolutePath())) {
                avroFilePaths.add(avroFileObj.getAbsolutePath());
            }
        }

        //构建zipFile名称，并压缩
        String zipFileName = String.format("%s_%s.zip", context.getModelName(), System.currentTimeMillis());
        avroFilesVariable.put("zipFile", zipFileName);
        File zipFile = new File(dataFilePath, zipFileName);
        if (zipFile.exists()) {
            zipFile.delete();
        }
        if(avroFilePaths.isEmpty()) {
            throw new ValidationException("没有avro文件，请检查！");
        }
        //根据avroFile，dataFilePath 组装每一个压缩包
        AvroUtil.zipAvroFiles(zipFile.getAbsolutePath(), avroFilePaths);
        //删除avroFile
        for (String avroFilePath : avroFilePaths) {
            File avroFile = new File(avroFilePath);
            if (avroFile.exists()) {
                avroFile.delete();
            }
        }
    }

    /**
     * 上传压缩包
     * 其中variable的参数结构如下：
     *  {
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          “dataFilePath“：""
     *          "current": "";
     *          "md5": "校验码";
     *          "fileId": "上传minio的对象";
     *      }
     * }
     * @param context 上下文
     */
    @MethodService(name = "uploadAvroZip", description = "上传压缩包", auth = "search")
    public void uploadAvroZip(ExecutionContext context) {
        log.debug("uploadAvroZip,dag :{},node: {},avroFile: {}", context.getCurrentDag().getString("name"), context.getCurrentNode().getString("code"), context.getVariables().getJSONObject("avroFiles").toJSONString());
        JSONObject avroFiles = context.getJsonVariables("avroFiles");
        // 压缩包的绝对路径

        String dataFilePath = avroFiles.getString("dataFilePath");
        String zipFileName = avroFiles.getString("zipFile");
        File zipFile = new File(dataFilePath,zipFileName);
        if (zipFile.exists()) {
            // 上传minio
            Map<String, Object> result = uploadAppFile(zipFile,MapUtils.getString(context.getConfig(),MINIO_BUCKET_NAME));
            avroFiles.put("fileId", MapUtils.getString(result, "key"));
            avroFiles.put("md5", MapUtils.getString(result, "md5"));
            zipFile.delete();
        } else {
            throw new ValidationException("压缩包不存在！");
        }
    }

    /**
     * 全量备份数据
     * 其中variable的参数结构如下
     * {
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          “dataFilePath“：""
     *          "current": "";
     *      },
     *     "backupFiles": {
     *         "avroFile":[""],
     *         "zipFile":"",
     *         "fileId":"",
     *         "running":"1"
     *     }
     * }
     * @param context 上下文
     */
    @MethodService(name ="backupData" ,description = "全量备份",auth = "search")
    public void backupData(ExecutionContext context) {
        log.debug("backUpData,dag :{},node: {}",context.getCurrentDag().getString("name"),context.getCurrentNode().getString("code"));
        //优先执行数据库CREATE TABLE backup_table AS SELECT * FROM original_table;
        JSONObject modelsVariable = context.getJsonVariables("models");
        String tableName = modelsVariable.getString("tableName");
        List<String> tableNameList = Arrays.asList(StringUtils.split(tableName,COMMA));
        JSONObject backupFilesVariable = context.getJsonVariables("backupFiles");
        if(StringUtils.isEmpty(backupFilesVariable.getString("running"))) {
            List<String> backupTableNameList = createBackupTable(tableNameList);
            backupFilesVariable.put("tableName",backupTableNameList);
        }
//        getMeta().get(this.getModelName()).callAsync("backupTableData",context);
    }

    @MethodService(name ="pub_backupData" ,description = "全量备份",auth = "search")
    public ExecutionContext pubBackupData(ExecutionContext context) {
        backupData(context);
        return context;
    }

    @MethodService(name ="backupTableData" ,description = "全量备份",auth = "search")
    public void backupTableData(ExecutionContext context) {
        JSONObject backupFilesVariable = context.getJsonVariables("backupFiles");
        JSONObject modelsVariable = context.getJsonVariables("models");
        List<Map<String,Object>> propertiesList = JsonConvert.toMapList(modelsVariable.getJSONArray("metaProperties"));
        String tableName = modelsVariable.getString("tableName");
        List<String> tableNameList = Arrays.asList(StringUtils.split(tableName,COMMA));
        List<String> avroFiles = new ArrayList<>();
        backupFilesVariable.put("avroFile",avroFiles);
        String dataPath = backupFilesVariable.getString("dataFilePath");
        File dataPathFile = new File(Optional.ofNullable(dataPath).orElse(ConfigConstant.APP_INSTALL_JAR_DIR_OR_APPS),"backup");
        if(!dataPathFile.exists()) {
            dataPathFile.mkdir();
        }
        backupFilesVariable.put("dataFilePath",dataPathFile.getAbsolutePath());
        String zipFileName = String.format("%s_%s.zip",context.getModelName(),System.currentTimeMillis());
        File zipFile = new File(dataPathFile,zipFileName);
        try {
            //分页生成生成avro文件，
            long pageSize = 10000L;
            long count = (long)getMeta().get(context.getModelName()).call("count",Filter.EMPTY_FILTER);
            if(count == 0) {
                return ;
            }
            long pages = PaginationUtil.countTotalPage(pageSize,count);
            for(int i = 1 ; i <= pages ; i++) {
                String avroFileName = String.format("%s_%s.avro",context.getModelName(),i);
                avroFiles.add(avroFileName);
                List<Map<String,Object>> data = getMeta().get(context.getModelName()).search(Filter.EMPTY_FILTER, Collections.singletonList("*"),Integer.parseInt(String.valueOf(pageSize)),Integer.parseInt(String.valueOf(PaginationUtil.countOffset(pageSize,i))),null);
                File avroFile = new File(dataPathFile,String.format("%s_%s.avro",context.getModelName(),i));
                AvroUtil.serializeAvroFiles(avroFile.getAbsolutePath(),context.getModelName(),propertiesList,data);
            }
            //压缩文件
            AvroUtil.zipAvroFiles(zipFile.getAbsolutePath(),avroFiles);
            //上传minio即可
            Map<String,Object> result = uploadAppFile(zipFile,MapUtils.getString(context.getConfig(),MINIO_BUCKET_NAME));
            backupFilesVariable.put("fileId",MapUtils.getString(result,"key"));
            backupFilesVariable.put("md5",MapUtils.getString(result,"md5"));
        } catch (Exception e) {
            //处理异常备份的情况
            throw new ExecutionException("备份异常",e,context);
        } finally {
            //备份完成，删除备份表
            dropBackupTable(tableNameList);
            //删除文件
            for(String avroFile : avroFiles) {
                File file = new File(dataPathFile, avroFile );
                if(file.exists()) {
                    file.delete();
                }
            }
            if(zipFile.exists()) {
                zipFile.delete();
            }
            //解除状态
            backupFilesVariable.remove("running");
        }
    }

    /**
     * 全量恢复数据
     * 其中variable的参数结构如下
     * {
     *     "backupFiles": {
     *         "avroFile":[""],
     *         "zipFile":"",
     *         "running":"1"
     *         tableName:[""]
     *     }
     * }
     * @param context 上下文
     */
    @MethodService(name ="restoreData" ,description = "全量恢复",auth = "search")
    public void restoreData(ExecutionContext context,Exception throwable) {
        log.debug("restoreData,dag :{},node: {},avroFile: {}",context.getCurrentDag().getString("name"),context.getCurrentNode().getString("code"),context.getVariables().getJSONObject("avroFiles").toJSONString());
        //删除数据
        String zipFilePath = context.getJsonVariables("avroFiles").getString("zipFile");
        JSONObject backupFilesVariable = context.getJsonVariables("backupFiles");
        JSONArray backTableNames = backupFilesVariable.getJSONArray("tableName");
        List<String> backTableNameList = new ArrayList<>();
        if(CollectionUtils.isNotEmpty(backTableNames)) {
            backTableNameList.addAll(backTableNames.toJavaList(String.class));
        }
        //数据解压并恢复
        try {
            restoreBackupTable(backTableNameList);
            //删除模型数据
//            AvroUtil.unzipAndDeserializeAvroFiles(zipFilePath, "data", record -> {
//                getMeta().get(context.getModelName()).call("create", Collections.singletonList(record));
//            });
        } catch (Exception e) {
            throw new ExecutionException("全量恢复异常",e);
        }
    }

    /**
     * 对文件进行下载
     * 其中variable的参数结构如下
     * {
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          “dataFilePath“：""
     *          "current": "";
     *          "md5": "校验码";
     *          "fileId": "上传minio的对象";
     *      }
     * }
     * @param context 上下文
     */
    @MethodService(name = "downloadAvroZip", description = "下载数据文件", auth = "search")
    public void downloadAvroZip(ExecutionContext context) {
        log.debug("downloadAvroZip,dag :{},node: {},avroFile: {}", context.getCurrentDag().getString("name"), context.getCurrentNode().getString("code"), context.getVariables().getJSONObject("avroFiles").toJSONString());
        JSONObject receiver = context.getDataReceiver();
        JSONObject variableJson = context.getJsonVariables("avroFiles");
        // 发起端代理地址
        String cloudAddress = receiver.getString("myAddress");
        CloudEdgeProxy proxy = CloudEdgeProxy.proxy(cloudAddress, new DataSynchronizer());
        Map<String, Object> args = new HashMap<>();
        // 如果fileId存在，则为minio，否则为local
        if(StringUtils.isEmpty(variableJson.getString("fileId"))) {
            args.put("sourceType","local");
        } else {
            args.put("sourceType","minio");
        }
        args.put("fileId", variableJson.getString("fileId"));
        args.put("minioBucketName", MapUtils.getString(context.getConfig(),MINIO_BUCKET_NAME));
        args.put("zipFile", variableJson.getString("zipFile"));
        args.put("dataFilePath", variableJson.getString("dataFilePath"));

        // 从context中获取dataFilePath和zipFile来构建本地文件路径
        File baseFile = new File(ConfigConstant.APP_INSTALL_JAR_DIR_OR_APPS, "data");
        if(!baseFile.exists()) {
            baseFile.mkdir();
        }
        String localDataFilePath = baseFile.getAbsolutePath();
        File localDataFile = new File(localDataFilePath);
        if(!localDataFile.exists()) {
            localDataFile.mkdir();
        }
        variableJson.put("localDataFilePath",localDataFilePath);
        String zipFileName = variableJson.getString("zipFile");
        File localFile = new File(localDataFile, zipFileName);
        proxy.downloadZipProxy(args, inputStream -> {
            if (inputStream == null) {
                throw new RuntimeException("下载失败：输入流为空。");
            }
            try (FileOutputStream outputStream = new FileOutputStream(localFile)) {
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
            } catch (FileNotFoundException e) {
                log.error("指定的文件路径不存在或无法打开。", e);
                throw new ExecutionException("指定的文件路径不存在或无法打开。", e);
            } catch (IOException e) {
                log.error("读取输入流或写入文件时发生错误。", e);
                throw new ExecutionException("读取输入流或写入文件时发生错误。", e);
            } catch (Exception e) {
                log.error("保存ZIP文件到本地时发生未知错误。", e);
                throw new ExecutionException("保存ZIP文件到本地时发生未知错误。", e);
            }
        });
    }

    @MethodService(name = "pub_downloadAvroZip", description = "下载数据文件", auth = "search")
    public ExecutionContext pubDownloadAvroZip(ExecutionContext context) {
        downloadAvroZip(context);
        return context;
    }

    /**
     * 对文件进行解压缩
     * 其中variable的参数结构如下
     * {
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          “dataFilePath“："",
     *          "localDataFilePath":"下载目录"
     *          "current": "";
     *          "md5": "校验码";
     *          "fileId": "上传minio的对象";
     *      }
     * }
     * @param context 上下文
     */
    @MethodService(name ="unzipAvro" ,description = "解压avro数据",auth = "search")
    public void unzipAvro(ExecutionContext context) {
        log.debug("unzipAvro,dag :{},node: {},avroFile: {}",context.getCurrentDag().getString("name"),context.getCurrentNode().getString("code"),context.getVariables().getJSONObject("avroFiles").toJSONString());

        JSONObject avroFilesVariable = context.getJsonVariables("avroFiles");
        JSONObject modelsVariable = context.getJsonVariables("models");
        String dataFilePath = avroFilesVariable.getString("localDataFilePath");
        String zipFileName = avroFilesVariable.getString("zipFile");
        File zipFile = new File(dataFilePath, zipFileName);
        if(!zipFile.exists()) {
            throw new ValidationException("文件不存在");
        }
        List<String> avroFileList = avroFilesVariable.getJSONArray("avroFile").toJavaList(String.class);

        try {
            AvroUtil.unzipAvroFiles(zipFileName, dataFilePath);
            for(String avroFile : avroFileList) {
                File avroFilePath = new File(dataFilePath,avroFile);
                context.mergeVariable("avroFiles.current",avroFilePath.getAbsolutePath());
                String conflictResolution = MapUtils.getString(context.getConfig(),"conflictResolution","1");
                if(StringUtils.equals(conflictResolution,"0")) {
                    // 全量覆盖，删除模型的所有数据(删除全部数据）
                    String tableName = modelsVariable.getString("tableName");
                    List<String> tableNameList = Arrays.asList(StringUtils.split(tableName,COMMA));
                    // 使用 TRUNCATE TABLE 表名进行删除
                    truncateTable(tableNameList);
                }
                startSubDag(MapUtils.getString(context.getConfig(),"subDagCode"),context);
            }
            //清理文件
            if(zipFile.exists()) {
                zipFile.delete();
            }
            for(String avroFile : avroFileList) {
                File avroFilePath = new File(dataFilePath, avroFile);
                if(avroFilePath.exists()) {
                    avroFilePath.delete();
                }
            }
        } catch (Exception e) {
            throw new ExecutionException("执行解压异常",e);
        }

    }

    @MethodService(name ="pub_unzipAvro" ,description = "解压avro数据",auth = "search")
    public ExecutionContext pubUnzipAvro(ExecutionContext context) {
        unzipAvro(context);
        return context;
    }

    /**
     * 根据配置中的策略文件进行数据的导入操作
     * 其中variable的参数结构如下
     * {
     *      "avroFiles":{
     *          "avroFile":[""],
     *          "zipFile":"",
     *          “dataFilePath“：""
     *          "current": "";
     *          "md5": "校验码";
     *          "fileId": "上传minio的对象";
     *      }
     * }
     * @param context 上下
     */
    @MethodService(name ="importAvroData" ,description = "导入avro数据",auth = "search")
    public void importAvroData(ExecutionContext context) {
        log.debug("importAvroData,dag :{},node: {},avroFile: {}",context.getCurrentDag().getString("name"),context.getCurrentNode().getString("code"),context.getVariables().getJSONObject("avroFiles").toJSONString());
        //根据avro的文件名称进行数据入库，其中里面有数据规则的参数需要处理
        JSONObject avroFilesVariable = context.getJsonVariables("avroFiles");
        String avroFilePath = avroFilesVariable.getString("current");
        String conflictResolution = MapUtils.getString(context.getConfig(),"conflictResolution","1");
        AvroUtil.deserializeAvroFiles(avroFilePath,record -> {
            if(StringUtils.equals(conflictResolution,"0")) {
                //全量覆盖做插入即可
                // 分布式环境使用 RecordSet.create 有问题，暂时使用 call
                getMeta().get(context.getModelName()).call("create", Collections.singletonList(record));
            } else if(StringUtils.equals(conflictResolution,"1")) {
                //相同更新
                RecordSet rs = getMeta().get(context.getModelName()).browse(MapUtils.getString(record,"id"));
                if(null == rs || StringUtils.isEmpty(rs.getId())) {
                    getMeta().get(context.getModelName()).call("create", Collections.singletonList(record));
                } else {
                    rs.update(record); //相同覆盖
                }
            } else if(StringUtils.equals(conflictResolution,"2")) {
                //相同跳过
                RecordSet rs = getMeta().get(context.getModelName()).browse(MapUtils.getString(record,"id"));
                if(null == rs || StringUtils.isEmpty(rs.getId())) {
                    getMeta().get(context.getModelName()).call("create", Collections.singletonList(record));
                }
            }
        });
    }

    @MethodService(name ="pub_importAvroData" ,description = "解压avro数据",auth = "search")
    public ExecutionContext pubImportAvroData(ExecutionContext context) {
        importAvroData(context);
        return context;
    }

    @MethodService(name ="clearData" ,description = "清理数据",auth = "update")
    public void clearData(ExecutionContext context) {
        JSONObject modelsVariable = context.getJsonVariables("models");
        String conflictResolution = MapUtils.getString(context.getConfig(),"conflictResolution","1");
        if(StringUtils.equals(conflictResolution,"0")) {
            // 全量覆盖，删除模型的所有数据(删除全部数据）
            String tableName = modelsVariable.getString("tableName");
            List<String> tableNameList = Arrays.asList(StringUtils.split(tableName,COMMA));
            // 使用 TRUNCATE TABLE 表名进行删除
            truncateTable(tableNameList);
        }
    }

    @MethodService(name ="loadRemoteData" ,description = "查询入库",auth = "update")
    public void loadRemoteData(ExecutionContext context) {
        //通过直接查询云端的数据返回
        Map<String,Object> config = context.getConfig();
        String callbackAddressName = MapUtils.getString(config,"callbackAddressName","myAddress");
        Optional<String> callbackAddress = Optional.ofNullable(context.getDataReceiver()).map(item -> item.getString(callbackAddressName));
        if(!callbackAddress.isPresent()) {
            throw new ValidationException("没有找到回调地址！");
        }
        // DbUtils.batchCreate(data); 目前会失败
        String conflictResolution = MapUtils.getString(context.getConfig(),"conflictResolution","1");
        String searchAppName = MapUtils.getString(config,"appName");
        String searchModelName = MapUtils.getString(config,"modelName");
        JSONObject pages = context.getJsonVariables("pages");
        // 根据模型名、模型属性、属性类型构建Schema
        int limit = pages.getInteger("pageSize");
        long currentPage = pages.getLong("currentPage");
        long totalPages = pages.getLong("totalPages");
//        log.info("分布式测试1... limit={},currentPage={},totalPages={}",limit,currentPage,totalPages);
        for(long i = currentPage; i <= totalPages; i++) {
            // 在这里执行循环体内的操作
            pages.put("currentPage",i);
            pages.put("offset",PaginationUtil.countOffset(limit,i));
            Map<String,Object> proxyContext = new HashMap<>();
            JSONObject args = new JSONObject();
            args.put("context",context);
            JSONObject response = JsonRpcClientUtil.callService(callbackAddress.get(),searchAppName, searchModelName,"pub_searchData",null,args,proxyContext);
            List<Map<String,Object>> data = JsonRpcClientUtil.getListMapData(response);
            //对数据进行入库处理
            if (StringUtils.equals(conflictResolution, "0")) {
                getMeta().get(context.getModelName()).call("create",data);
            } else {
                for (Map<String, Object> record : data) {
                    if (StringUtils.equals(conflictResolution, "1")) {
                        //相同更新
                        RecordSet rs = getMeta().get(context.getModelName()).browse(MapUtils.getString(record, "id"));
                        if (null == rs || StringUtils.isEmpty(rs.getId())) {
                            getMeta().get(context.getModelName()).call("create", Arrays.asList(record));
                        } else {
                            rs.call("update", record); //相同覆盖
                        }
                    } else if (StringUtils.equals(conflictResolution, "2")) {
                        //相同跳过
                        RecordSet rs = getMeta().get(context.getModelName()).browse(MapUtils.getString(record, "id"));
                        if (null == rs || StringUtils.isEmpty(rs.getId())) {
                            getMeta().get(context.getModelName()).call("create", Arrays.asList(record));
                        }
                    }
                }
            }
            getMeta().commit();//每页做一次提交
        }
    }

    /**
     *     根据id列表获取模型列表，调用meta_model的search方法
     *     根据model_ids,也就是meta_model的id，获取模型的属性详情，调用meta_model_property模型的search方法
     *     根据模型名、模型属性、属性类型构建Schema
     *     1. 查询所有的模型数据列表，直接用new ArrayList替代即可
     *     2. for循环模型列表
     *      1. 调用模型的count()方法查询对应模型的count，指定页面大小为1000
     *      2，计算页数
     *      3. 定义schema
     *      3，for循环单个模型，进行分页查询，获取到List<Map<String,Object>>，直到最后一页
     *      1. 序列化数据到Avro文件，如果文件不存在或者record已达上限1w行则新创建文件，如果文件record不够1万行，则继续追加。
     * @throws IOException
     */
    @MethodService(name = "test", description = "测试同步方法", auth = "search")
    public void test() throws IOException {
        int pageSize = 10;
        // 测试ops_cloud_registration
        String property = "[\n  {\n    \"display_for_model\": false,\n    \"display\": true,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"云端地址\",\n    \"required\": true,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"cloudAddress\",\n    \"data_type\": \"String\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.cloudAddress@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": true,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"边端地址\",\n    \"required\": true,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"myAddress\",\n    \"data_type\": \"String\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.myAddress@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": true,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"边端前端地址\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"edgeProjectUrl\",\n    \"data_type\": \"String\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.edgeProjectUrl@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": true,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"申请项目名称\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"projectName\",\n    \"data_type\": \"String\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.projectName@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": true,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"联系人\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"contactPerson\",\n    \"data_type\": \"String\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.contactPerson@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": true,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"联系电话\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"contactPhone\",\n    \"data_type\": \"String\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.contactPhone@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": true,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"项目描述\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"projectDescription\",\n    \"data_type\": \"String\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.projectDescription@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": false,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"状态\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"status\",\n    \"data_type\": \"Selection\",\n    \"index_no\": -1,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.status@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": false,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"主键\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": true,\n    \"name\": \"id\",\n    \"data_type\": \"String\",\n    \"index_no\": 0,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.id@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": false,\n    \"description\": null,\n    \"default_value\": \"\",\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"租户ID\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": false,\n    \"name\": \"tenant_id\",\n    \"data_type\": \"String\",\n    \"index_no\": 0,\n    \"id\": \"iidp-cloud-edge.model.CloudRegistration.tenant_id@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": false,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"创建人\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": true,\n    \"name\": \"create_user\",\n    \"data_type\": \"ManyToOne\",\n    \"index_no\": 0,\n    \"id\": \"base.audit_model.create_user@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": false,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"创建时间\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": true,\n    \"name\": \"create_date\",\n    \"data_type\": \"DateTime\",\n    \"index_no\": 0,\n    \"id\": \"base.audit_model.create_date@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": false,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"更新人\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": true,\n    \"name\": \"update_user\",\n    \"data_type\": \"ManyToOne\",\n    \"index_no\": 0,\n    \"id\": \"base.audit_model.update_user@Property\"\n  },\n  {\n    \"display_for_model\": false,\n    \"display\": false,\n    \"description\": null,\n    \"default_value\": null,\n    \"source\": null,\n    \"store\": true,\n    \"display_name\": \"更新时间\",\n    \"required\": false,\n    \"model_ids\": \"iidp-cloud-edge.model.CloudRegistration\",\n    \"model_name\": \"ops_cloud_registration\",\n    \"read_only\": true,\n    \"name\": \"update_date\",\n    \"data_type\": \"DateTime\",\n    \"index_no\": 0,\n    \"id\": \"base.audit_model.update_date@Property\"\n  }\n]";
        JSONArray array = JSONObject.parseArray(property);
        List<Map<String, Object>> maps = AvroUtil.jsonArrayToListMap(array);
        // 生成对应的Schema
        Schema schema = AvroUtil.generateSchemaFromProperties(maps);
        AvroUtil avroUtil = new AvroUtil(schema);
        // 获取modelName，调用search和count方法，准备进行分页查询，然后开始序列化
        if (!array.isEmpty()) {
            JSONObject o = (JSONObject) array.get(0);
            String modelIds = o.getString("model_ids");
            String modelName = o.getString("model_name");
            String className = modelIds.substring(modelIds.lastIndexOf(".") + 1);
            // 总数
            long totalCount = getMeta().get(modelName).count(Filter.EMPTY_FILTER);
            // 分页查询数据
            List<Map<String, Object>> result = getMeta().get(modelName).search(Filter.EMPTY_FILTER, Collections.singletonList("*"), 0, 0, "create_date desc");
            String baseFilePath = "D:\\IdeaProjects\\sie-snest-cloud-edge\\apps";
            //序列化
            avroUtil.serializeData(result, baseFilePath);
            //关闭文件
            avroUtil.closeAvroFile();
        }
    }

    /**
     * redis 给模型上锁
     */
    public void lockModel(List<String> modelIds) {
        RedisHelper.addList(REDIS_LOCK_MODEL_KEY,modelIds,30*60L);
    }

    /**
     * redis 检查modelIds是否已经被锁
     */
    public boolean checkLockModel(List<String> modelIds) {
        List<String> list = RedisHelper.getList(REDIS_LOCK_MODEL_KEY);
        //比对两个list中是否有重复指处理
        for(String modelId: modelIds) {
            if(list.contains(modelId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * redis 解锁
     */
    public void unlockModel(List<String> modelIds) {
        RedisHelper.removeList(REDIS_LOCK_MODEL_KEY,modelIds);
    }

    public void truncateTable(List<String> tableNameList) {
        BussModelDataAccess bussModelDataAccess = (BussModelDataAccess) ModelDataAccessFactory.getDataAccess(ModelTypeEnum.Buss);
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        SqlProvider sqlProvider = dataAccessor.getSqlProvider();
        //执行sql
        for(String tableName : tableNameList) {
            dataAccessor.execute(String.format("TRUNCATE TABLE %s", sqlProvider.quote(tableName)));
        }
    }

    public List<String> createBackupTable(List<String> tableNameList) {
        BussModelDataAccess bussModelDataAccess = (BussModelDataAccess) ModelDataAccessFactory.getDataAccess(ModelTypeEnum.Buss);
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        SqlProvider sqlProvider = dataAccessor.getSqlProvider();
        //执行sql
        List<String> result = new ArrayList<>();
        for(String tableName : tableNameList) {
            String backTableName = sqlProvider.quote(tableName+ "_backup");
            result.add(tableName+ "_backup");
            try {
                dataAccessor.executeWithoutAuth(String.format("select id from %s where 1!=1",backTableName));
                dataAccessor.executeWithoutAuth(String.format("TRUNCATE TABLE %s",backTableName));
                dataAccessor.executeWithoutAuth(String.format("INSERT INTO %s SELECT * FROM %s", backTableName, sqlProvider.quote(tableName)));
            } catch (Exception e) {
                //如果不存在表的时候才能使用
                log.info("create backup table");
                dataAccessor.executeWithoutAuth(String.format("CREATE TABLE %s AS SELECT * FROM %s", backTableName, sqlProvider.quote(tableName)));
            }
        }
        return result;
    }

    public void restoreBackupTable(List<String> tableNameList) {
        BussModelDataAccess bussModelDataAccess = (BussModelDataAccess) ModelDataAccessFactory.getDataAccess(ModelTypeEnum.Buss);
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        SqlProvider sqlProvider = dataAccessor.getSqlProvider();
        for(String backupTableName : tableNameList) {
            String backTableName = sqlProvider.quote(backupTableName);
            String tableName = sqlProvider.quote(StringUtils.substringBefore(backupTableName,"_backup"));
            try {
                dataAccessor.executeWithoutAuth(String.format("select count(*) from %s",backTableName));
                long count = dataAccessor.fetchCount();
                dataAccessor.executeWithoutAuth(String.format("TRUNCATE TABLE %s", tableName));
                if(count > 0) {
                    dataAccessor.executeWithoutAuth(String.format("INSERT INTO %s SELECT * FROM %s", tableName, backTableName));
                }
            } catch (Exception e) {
                //如果不存在表的时候才能使用
               throw new ExecutionException(e);
            }
        }
    }

    public void dropBackupTable(List<String> tableNameList) {
        BussModelDataAccess bussModelDataAccess = (BussModelDataAccess) ModelDataAccessFactory.getDataAccess(ModelTypeEnum.Buss);
        RelationDBAccessor dataAccessor = bussModelDataAccess.getRelationDBAccessor();
        SqlProvider sqlProvider = dataAccessor.getSqlProvider();
        //执行sql
        for(String tableName : tableNameList) {
            try {
                dataAccessor.executeWithoutAuth(String.format("DROP TABLE %s", sqlProvider.quote(tableName + "_backup")));
            } catch (Exception e) {
                log.error("drop table error",e);
            }
        }
    }

    public Map<String, Object> uploadAppFile(File file,String minioBucketName) {
        Map<String, Object> result = new HashMap<>();
        String minioEndpoint = ConfigUtils.get("minio.endpoint");
        String minioAccessKey = ConfigUtils.get("minio.accessKey");
        String minioSecretKey = ConfigUtils.get("minio.secretKey");
        minioBucketName = Optional.ofNullable(minioBucketName).orElse(ConfigUtils.get("minio.bucketName"));
        String description = "";
        OssProperties ossProperties = new OssProperties(minioEndpoint, minioAccessKey, minioSecretKey, minioBucketName);
        //里面已经默认会建桶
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
            result.put("description", description);
        }
        log.debug("上传包{}成功",file.getAbsolutePath());
        return result;
    }

    //todo 目前封装的minio不支持删除对象方法
//    public void removeOldFile(MinioTemplate minioTemplate,String minioBucketName,String modelName) {
//        Iterable<Result<Item>> it = minioTemplate.listObjects(minioBucketName,true);
//        List<String> deleteObjectNames = new ArrayList<>();
//        it.forEach(result -> {
//            try {
//                Item item = result.get();
//                if(StringUtils.contains(item.objectName(),modelName)) {
//                    deleteObjectNames.add(item.objectName());
//                }
//            } catch (Exception e) {
//                 log.error("列出文件{}失败，失败原因:{}",modelName,e.getMessage());
//            }
//        });
//        if(deleteObjectNames.size() > 5) {
//            log.info("请删除文件");
//
//            //minioTemplate.removeObject(minioBucketName,zipFileName);
//        }
//
//
//    }

    @MethodService(name = "pub_downloadZip", description = "从minio下载文件")
    public void pubDownloadZip(Map<String,Object> values) {
        String minioBucketName = MapUtils.getString(values,"minioBucketName");
        String fileId = MapUtils.getString(values,"fileId");
        String zipFile = MapUtils.getString(values, "zipFile");
        String sourceType = MapUtils.getString(values,"sourceType");
        String dataFilePath = MapUtils.getString(values,"dataFilePath");
        ByteArrayOutputStream outputStream = getMeta().getResponse().getByteArrayoutputStream();
        try (InputStream inputStream = StringUtils.equals(sourceType,"local") ? downloadLocal(dataFilePath,zipFile):downloadMinio(minioBucketName, fileId)) {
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
        String encodedFileName = OkHttpUtil.encodedName(zipFile);
        // 设置Content-Disposition头，让浏览器以附件形式下载，并指定了文件名
        getMeta().getResponse().setHeader("Content-Disposition", "attachment; filename=\"" + encodedFileName + "\"");
        getMeta().getResponse().setContentType("application/zip");
        getMeta().addArgument("@file_return", "true");
    }

    private InputStream downloadLocal(String dataFilePath, String zipFile) {
        File localFile = new File(dataFilePath, zipFile);
        try {
            return new FileInputStream(localFile);
        } catch (FileNotFoundException e) {
            log.error("指定的文件路径不存在或无法打开。", e);
            throw new ExecutionException("指定的文件路径不存在或无法打开。", e);
        }
    }

    private InputStream downloadMinio(String minioBucketName, String key) {
        String minioEndpoint = ConfigUtils.get("minio.endpoint");
        String minioAccessKey = ConfigUtils.get("minio.accessKey");
        String minioSecretKey = ConfigUtils.get("minio.secretKey");
        String bucketName = StringUtils.isBlank(minioBucketName) ? ConfigUtils.get("minio.bucketName") : minioBucketName;
        OssProperties ossProperties = new OssProperties(minioEndpoint, minioAccessKey, minioSecretKey, bucketName);
        return MinioTemplate.getInstance(ossProperties).getObject(bucketName, key);
    }

}
