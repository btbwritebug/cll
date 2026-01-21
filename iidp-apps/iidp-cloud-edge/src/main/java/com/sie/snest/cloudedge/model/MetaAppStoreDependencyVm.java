package com.sie.snest.cloudedge.model;

import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.JoinColumn;
import com.sie.snest.sdk.annotation.orm.ManyToOne;

import java.util.List;
import java.util.Map;


@Model(name = "meta_app_store_dependency_vm", displayName = "应用依赖", type = Model.ModelType.Data, isAutoLog = Bool.True, isAbstract = Bool.True)
public class MetaAppStoreDependencyVm extends BaseModel<MetaAppStoreDependencyVm> {
    @Property(displayName = "应用")
    String name;
    @Property(displayName = "标签")
    String tag;
    @Property(displayName = "名称")
    String displayName;
    @Property(displayName = "版本")
    String version;
    @ManyToOne(displayName = "应用ID", targetModel = "ops_cloud_app_store")
    @JoinColumn
    String meta_app_store_id;
    @Property(displayName = "软删除", defaultValue = "false")
    Boolean is_delete;


    public List<Map<String, Object>> search(RecordSet rs, Filter filter, List<String> properties, Integer limit, Integer offset, String order) {
        filter = filter.remove("app_market");
        return getMeta().get("meta_app_store_dependency").search(filter, properties, limit, offset, order);
    }

    @Override
    public long count(Filter filter) {
        filter = filter.remove("app_market");
        return getMeta().get("meta_app_store_dependency").count(filter);
    }
}
