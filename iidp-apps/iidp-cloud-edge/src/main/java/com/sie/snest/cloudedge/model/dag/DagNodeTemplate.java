package com.sie.snest.cloudedge.model.dag;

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
 * @Description 默认的dag节点模版，用于配置参数，可以根据结果动态配置
 * @Author kinven
 * @Date 2024/5/9 16:08
 */
@Model(name = "dag_node_template", tableName = "dag_node_template", type  = Model.ModelType.Buss, displayName = "DAG节点模版",description = "DAG节点模版",isAutoLog = Bool.True)
public class DagNodeTemplate extends BaseModel<DagNodeTemplate> {

    @Property(displayName = "编码")
    private String code;

    @Property(displayName = "名称")
    private String name;

    @Property(displayName = "描述")
    private String description;

    /**
     * 影响了执行引擎和执行方法
     * task 实现task接口的任务
     * model iidp引擎的模型
     * proxy 用于云边的代理模型
     */
    @Property(displayName = "类型", defaultValue = "model")
    @Selection(values = {
            @Option(value = "task", label = "任务类"),
            @Option(value = "model", label = "模型类"),
            @Option(value = "proxy", label = "代理类")
    })
    private String type;

    /**
     * 这里面可以配置app和模型，配置执行的方法，已经需要执行过程中的默认参数。
     */
    @Property(displayName = "配置",dataType = DataType.MAP)
    private Map<String, Object> config;

    public Optional<DagNodeTemplate> findByCode(String code) {
        List<DagNodeTemplate> list = this.search(Filter.equal("code", code), Collections.singletonList("*"),1,0,null);
        if(CollectionUtils.isEmpty(list)) {
            return Optional.empty();
        }
        return Optional.of(list.get(0));
    }

    public static DagNodeTemplate instance() {
        return new DagNodeTemplate();
    }
}
