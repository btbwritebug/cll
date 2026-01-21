package com.sie.snest.cloudedge.model.dag;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.DataType;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import org.apache.commons.collections.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * @Description
 * @Author kinven
 * @Date 2024/5/10 15:49
 */
@Model(name = "dag_template", tableName = "dag_template", type  = Model.ModelType.Buss, displayName = "DAG模版",description = "DAG模版",isAutoLog = Bool.True)
public class DagTemplate extends BaseModel<DagTemplate> {
    @Property(displayName = "编码")
    private String code;

    @Property(displayName = "名称")
    private String name;

    @Property(displayName = "描述")
    private String description;

    @Property(displayName = "类型", defaultValue = "auto")
    @Selection(values = {
            @Option(value = "auto", label = "自动编排"),
            @Option(value = "custom", label = "手工编排")
    })
    private String type;

    @Property(displayName = "配置", dataType = DataType.TEXT)
    private Map<String,Object> config;

    @Property(displayName = "节点", dataType = DataType.TEXT)
    private List<JSONObject> nodes;

    @Property(displayName = "边", dataType = DataType.TEXT)
    private List<JSONObject> edges;

    @Property(displayName = "配置", store = false)
    private List<String> subDagCodes;


    /**
     * 重规则引擎进行入口
     * @param code dagCode编码
     * @return dag模版
     */
    public Optional<DagTemplate> findByCode(String code) {
        List<DagTemplate> list = this.search(Filter.equal("code",code), Collections.singletonList("*"),1,0,null);
        if(CollectionUtils.isEmpty(list)) {
            return Optional.empty();
        }
        return Optional.of(list.get(0));
    }

}
