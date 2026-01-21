package com.sie.snest.cloudedge.model.datasync;


import com.sie.snest.cloudedge.utils.JsonConvert;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.model.access.InjectedDataFacadeAccess;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Model(name = "ops_meta_model_vm", type = Model.ModelType.Data, description = "模型", displayName = "模型", isAbstract = Bool.True, isAutoLog = Bool.True)
public class MetaModelVm extends BaseModel<MetaModelVm> {
    @Property(displayName = "模型")
    private String name;
    @Property(displayName = "显示名称")
    private String display_name;
    @Property(displayName = "模型Id")
    private String model_id;
    @Property(displayName = "appName")
    private String appName;
    @Property(displayName = "app显示名称")
    private String appDisplayName;
    @Property(displayName = "类型")
    private String type;

    @Property(displayName = "表名")
    private String tableName;

    public String getName() {
        return getStr("name");
    }

    public MetaModelVm setName(String name) {
        this.set("name", name);
        return this;
    }

    public String getDisplay_name() {
        return getStr("display_name");
    }

    public MetaModelVm setDisplay_name(String display_name) {
        this.set("display_name", display_name);
        return this;
    }

    public String getModel_id() {
        return getStr("model_id");
    }

    public MetaModelVm setModel_id(String model_id) {
        this.set("model_id", model_id);
        return this;
    }


    public String getType() {
        return getStr("type");
    }

    public MetaModelVm setType(String type) {
        this.set("type", type);
        return this;
    }

    public String getAppName() {
        return getStr("appName");
    }

    public MetaModelVm setAppName(String appName) {
        this.set("appName", appName);
        return this;
    }

    public String getAppDisplayName() {
        return getStr("appDisplayName");
    }

    public MetaModelVm setAppDisplayName(String appDisplayName) {
        this.set("appDisplayName", appDisplayName);
        return this;
    }

    public String getTableName() {
        return getStr("tableName");
    }

    public MetaModelVm setTableName(String tableName) {
        this.set("tableName", tableName);
        return this;
    }

    /**
     * 创建对象
     * @param type
     * @param displayName
     * @param name
     * @param appName
     * @param modelId
     * @return
     */
    private MetaModelVm createMetaModelVm(String type, String appDisplayName, String name, String appName, String modelId,String displayName,String tableName) {
        MetaModelVm metaModelVm = new MetaModelVm();
        metaModelVm.setType(type);
        metaModelVm.setAppDisplayName(appDisplayName);
        metaModelVm.setName(name);
        metaModelVm.setAppName(appName);
        metaModelVm.setModel_id(modelId);
        metaModelVm.setDisplay_name(displayName);
        metaModelVm.setTableName(tableName);
        return metaModelVm;
    }
    /**
     * 获取所有模型信息
     */
    @MethodService
    public List<MetaModelVm> loadNodes() {
        List<MetaModelVm> result = new ArrayList<>();
        Map<String, String> appNameToDisplayNameMap = new HashMap<>();

        // 获取所有的app信息并添加到Map和结果列表
        Optional.ofNullable(InjectedDataFacadeAccess.listAppInfo())
                .ifPresent(appDataInfos -> appDataInfos.forEach(appDataInfo -> {
                    MetaModelVm appMetaModelVm = createMetaModelVm("App", appDataInfo.getDisplayName(), appDataInfo.getName(), appDataInfo.getName(), null, null, null);
                    appNameToDisplayNameMap.put(appDataInfo.getName(), appDataInfo.getDisplayName());
                    result.add(appMetaModelVm);
                }));

        // 查询出所有模型信息，并添加到结果列表
        Optional.ofNullable(InjectedDataFacadeAccess.getAllModelsWithoutCheck())
                .ifPresent(modelMetas -> modelMetas.forEach(modelMeta -> {
                    MetaModelVm modelMetaModelVm = createMetaModelVm("Model", null, modelMeta.getName(), modelMeta.getAppName(), modelMeta.getId(), modelMeta.getDisplayName(),modelMeta.getTableName());
                    // 直接从Map中获取displayName
                    modelMetaModelVm.setAppDisplayName(appNameToDisplayNameMap.get(modelMeta.getAppName()));
                    result.add(modelMetaModelVm);
                }));

        return result;
    }

    @MethodService(description = "根据model_id获取模型全部信息包括app")
    public List<MetaModelVm> loadNodesByModelIds(Filter filter) {
        List<MetaModelVm> metaModelVms = loadNodes();
        List<String> modelIds = (List<String>) filter.getParameter("modelIds");
        if (CollectionUtils.isNotEmpty(modelIds)) {
            List<MetaModelVm> collect = metaModelVms.stream().filter(metaModelVm -> modelIds.contains(metaModelVm.getModel_id())).collect(Collectors.toList());
            return collect;
        }
        return metaModelVms;
    }

    @MethodService(description = "根据modelName和appName获取模型信息，包括properties")
    public Map<String, Object> getModelByNameAndAppName(String modelName, String appName) {
        // 根据modelName和appName获取模型信息
        List<MetaModelVm> metaModelVms = loadNodes().stream().filter(metaModelVm -> metaModelVm.getName().equals(modelName) && metaModelVm.getAppName().equals(appName)).collect(Collectors.toList());
        Map<String, Object> modelMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(metaModelVms)) {
            modelMap = JsonConvert.toMap(metaModelVms.get(0));
            if (StringUtils.isNotBlank(MapUtils.getString(modelMap, "model_id"))) {
                List<Map<String, Object>> properties = getMeta()
                        .get("meta_model_property")
                        .search(Filter.equal("model_ids", MapUtils.getString(modelMap, "model_id")), Collections.singletonList("*"), Integer.MAX_VALUE, 0, null);
                modelMap.put("properties", properties);
            }
        }
        return modelMap;
    }

    @MethodService(description = "根据modelIds获取对应的model，包括properties")
    public List<Map<String, Object>> getModelByIds(List<String> modelIds) {
        // 根据modelName和appName获取模型信息
        List<MetaModelVm> metaModelVms = loadNodesByModelIds(Filter.in("modelIds", modelIds));

        if (CollectionUtils.isEmpty(metaModelVms)) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for(MetaModelVm metaModelVm : metaModelVms) {
            Map<String, Object> modelMap = JsonConvert.toMap(metaModelVm);
            if (StringUtils.isNotBlank(MapUtils.getString(modelMap, "model_id"))) {
                List<Map<String, Object>> properties = getMeta()
                        .get("meta_model_property")
                        .search(Filter.equal("model_ids", MapUtils.getString(modelMap, "model_id")), Collections.singletonList("*"), Integer.MAX_VALUE, 0, null);
                modelMap.put("properties", properties);
            }
            result.add(modelMap);
        }
        return result;
    }

    @MethodService(name = "pub_getModelInfo", description = "获取接收端模型信息(代理)", auth = "search")
    public Map<String, Object> pubGetModelInfo(String modelName, String appName) {
        return getModelByNameAndAppName(modelName, appName);
    }




}
