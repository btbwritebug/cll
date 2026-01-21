package com.sie.snest.cloudedge.model;

import com.sie.snest.cloudedge.constant.EnumConfirmStatus;
import com.sie.snest.engine.container.load.WebMode;
import com.sie.snest.engine.data.RecordSet;
import com.sie.snest.engine.data.service.BaseService;
import com.sie.snest.engine.model.Bool;
import com.sie.snest.engine.rule.Filter;
import com.sie.snest.engine.utils.ConfigUtils;
import com.sie.snest.sdk.BaseModel;
import com.sie.snest.sdk.annotation.meta.MethodService;
import com.sie.snest.sdk.annotation.meta.Model;
import com.sie.snest.sdk.annotation.meta.Property;
import com.sie.snest.sdk.annotation.orm.Option;
import com.sie.snest.sdk.annotation.orm.Selection;
import com.sie.snest.sdk.annotation.validate.Validate;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.*;

/**
 * @Description 云端注册信息模型，在边端进行维护
 * @Author kinven
 * @Date 2024/1/31 17:23
 */
@Model(name = "ops_cloud_registration", tableName = "ops_cloud_registration", type  = Model.ModelType.Buss, displayName = "云端信息模型@边端", description = "维护边端中的云端信息",isAutoLog = Bool.True)
public class CloudRegistration extends BaseModel<CloudRegistration> {

    public static final String DRAFT_STR = "-1";
    public static final String APPLYING_STR = "0";
    public static final String REGISTED_STR = "1";
    public static final String CANCELED_STR = "2";
    public static final Integer DRAFT = Integer.valueOf(DRAFT_STR);
    public static final Integer APPLYING = Integer.valueOf(APPLYING_STR);
    public static final Integer REGISTED = Integer.valueOf(REGISTED_STR);
    public static final Integer CANCELED = Integer.valueOf(CANCELED_STR);

    /**
     * 云端地址（必填）
     */
    @Property(displayName = "云端地址")
    @Validate.NotBlank
    @Validate.Pattern(regexp = "^http\\S*$")
    private String cloudAddress;

    /**
     * 边端别名
     */
    @Property(displayName = "边端别名",length = 20)
    private String edgeAlias;

    /**
     * 我的地址（必填）
     */
    @Property(displayName = "边端地址")
    @Validate.NotBlank
    @Validate.Pattern(regexp = "^http\\S*$")
    private String myAddress;
    /**
     * 前端跳转地址，页面不显示
     */
    @Property(displayName = "边端前端地址")
    private String edgeProjectUrl;

    /**
     * 申请项目名称（必填）
     */
    @Property(displayName = "申请项目名称")
    @Validate.Pattern(regexp = "^[A-Za-z][A-Za-z0-9-]*$")
    private String projectName;

    /**
     * 联系人
     */
    @Property(displayName = "联系人")
    private String contactPerson;

    /**
     * 联系电话
     */
    @Property(displayName = "联系电话")
    private String contactPhone;

    /**
     * 项目描述
     */
    @Property(displayName = "项目描述",length = 2000)
    private String projectDescription;


    @Property(displayName = "状态", display = false)
    @Selection(values = {
            @Option(label = "草稿", value = DRAFT_STR),
            @Option(label = "已申请", value = APPLYING_STR),
            @Option(label = "已注册", value = REGISTED_STR),
            @Option(label = "已注销", value = CANCELED_STR)
    })
    private Integer status;

    public String getCloudAddress() {
        return this.getStr("cloudAddress");
    }

    public void setCloudAddress(String cloudAddress) {
        this.set("cloudAddress",cloudAddress);
    }

    public String getEdgeAlias() {
        return this.getStr("edgeAlias");
    }

    public void setEdgeAlias(String edgeAlias) {
        this.set("edgeAlias",edgeAlias);
    }

    public String getMyAddress() {
        return this.getStr("myAddress");
    }

    public void setMyAddress(String myAddress) {
        this.set("myAddress",myAddress);
    }

    public String getProjectName() {
        return this.getStr("projectName");
    }

    public void setProjectName(String projectName) {
        this.set("projectName",projectName);
    }

    public String getContactPerson() {
        return this.getStr("contactPerson");
    }

    public void setContactPerson(String contactPerson) {
        this.set("contactPerson",contactPerson);
    }

    public String getContactPhone() {
        return this.getStr("contactPhone");
    }

    public void setContactPhone(String contactPhone) {
        this.set("contactPhone",contactPhone);
    }

    public String getProjectDescription() {
        return this.getStr("projectDescription");
    }

    public void setProjectDescription(String projectDescription) {
        this.set("projectDescription",projectDescription);
    }

    public Integer getStatus() {
        return this.getInt("status");
    }

    public void setStatus(Integer status) {
        this.set("status",status);
    }

    public String getEdgeProjectUrl() {
        return this.getStr("edgeProjectUrl");
    }

    public void setEdgeProjectUrl(String edgeProjectUrl) {
        this.set("edgeProjectUrl", edgeProjectUrl);
    }

    public static CloudRegistration instance() {
        return new CloudRegistration();
    }


    // register方法：向云端注册
    @MethodService(name="cloudRegister" ,description = "向云端注册", auth="update")
    public CloudRegistration cloudRegister(RecordSet rs) {
        CloudRegistration instance = new CloudRegistration();
        CloudRegistration cloudRegistration = instance.findOnlyOne(); //确保只有一个

        //1 校验记录是否合法
        validateCloudRegister(rs,cloudRegistration);
        String cloudAddress = rs.getMeta().getArgumentStr("cloudAddress", null);
        cloudAddressCannotExistOnEdgeList(cloudAddress);
        //更新云端地址
        cloudRegistration.setCloudAddress(cloudAddress);
        String edgeAddress = rs.getMeta().getArgumentStr("myAddress", null);
        //更新本地地址
        cloudRegistration.setMyAddress(edgeAddress);
        // 注册记录
        Map<String,Object> registerRecord = convertEdgeRegistrationMap(rs);
        cloudRegistration.setProjectName(rs.getMeta().getArgumentStr("projectName",""));
        cloudRegistration.setEdgeAlias(rs.getMeta().getArgumentStr("edgeAlias",""));
        cloudRegistration.setProjectDescription(rs.getMeta().getArgumentStr("projectDescription",""));
        cloudRegistration.setContactPerson(rs.getMeta().getArgumentStr("contactPerson",""));
        cloudRegistration.setContactPhone(rs.getMeta().getArgumentStr("contactPhone",""));
        cloudRegistration.setEdgeProjectUrl(rs.getMeta().getArgumentStr("edgeProjectUrl",""));
        //申请状态
        cloudRegistration.setStatus(0);
        CloudRegistration copyCloudRegistration = copyCloudRegistration(cloudRegistration);
        //不用管以前的，每次都进行新增记录
        copyCloudRegistration.create();
        //申请ID
        registerRecord.put("applicationId",copyCloudRegistration.getId());
        //申请状态
        registerRecord.put("confirmStatus",EnumConfirmStatus.WAITING_APPROVAL.name());
        CloudEdgeProxy cloudProxy = CloudEdgeProxy.proxyAndCheck(cloudAddress,new EdgeRegistration());
        //远程注册
        cloudProxy.registerProxy(registerRecord);
        //4 如果云端没有记录
        return copyCloudRegistration;
    }

    private static void cloudAddressCannotExistOnEdgeList(String cloudAddress) {
        List<EdgeRegistration> edgeRegistrations = new EdgeRegistration()
                .search(Filter.equal("edgeAddress", cloudAddress), Collections.singletonList("id"), 1, 0, null);
        if (CollectionUtils.isNotEmpty(edgeRegistrations)) {
            throw new IllegalArgumentException("云端地址已经作为边端注册");
        }
    }

    private void validateCloudRegister(RecordSet rs,CloudRegistration cloudRegistration) {
        //1 确认云端地址是否合法
        String cloudAddress = rs.getMeta().getArgumentStr("cloudAddress", null);
        if(null == cloudAddress) {
            throw new IllegalArgumentException("云端地址为空！");
        }
        CloudEdgeProxy cloudProxy = CloudEdgeProxy.proxy(cloudAddress,new EdgeRegistration());
        if(!cloudProxy.connect()) {
            //云端不存在
            throw new IllegalArgumentException("云端地址不能成功连接！");
        }
        //2 校验边端地址是否合法
        String edgeAddress = rs.getMeta().getArgumentStr("myAddress", null);
        if(null == edgeAddress) {
            throw new IllegalArgumentException("边端地址为空！");
        }
        //直接向边端申请ID，看看是否存在对应的记录是否合法
        CloudEdgeProxy edgeProxy = CloudEdgeProxy.proxy(edgeAddress,new CloudRegistration());
        try {
            Map<String, Object> remoteEdgeRecord = edgeProxy.findOnlyOneProxy();
            if (!StringUtils.equals(String.valueOf(remoteEdgeRecord.get("id")),cloudRegistration.getId())) {
                throw new IllegalArgumentException("边端地址不合法，请确认边端的是否是本申请的服务器地址,或断开云端连接！");
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("边端地址不能成功连接！",e);
        }

        if(cloudAddress.equals(edgeAddress)) {
            throw new IllegalArgumentException("边端地址和云端地址不能相同！");
        }
        //3 检验云端状态是否一致
        List<Map<String,Object>> proxyResultList = cloudProxy.searchProxy(Filter.equal("applicationId",cloudRegistration.getId()), Collections.singletonList("*"), 0, 0, null);
        Map<String, Object> remoteCloudRecordMap = new HashMap<>();
        if(CollectionUtils.isNotEmpty(proxyResultList)) {
            remoteCloudRecordMap = proxyResultList.get(0);
        }
        if(StringUtils.equals(EnumConfirmStatus.REGISTERED.name(),MapUtils.getString(remoteCloudRecordMap,"confirmStatus"))) {
            //边端已经注册，请先到云端断开连接！
            throw new IllegalArgumentException(String.format("边端申请(ID:%S)已经注册，请先到云端断开连接！",cloudRegistration.getId()));
        }
    }

    @MethodService(name="findOnlyOne",description = "获取唯一的配置", auth = "search")
    public CloudRegistration findOnlyOne() {
        CloudRegistration cloudRegistration = new CloudRegistration();
        List<CloudRegistration> list = cloudRegistration.search(Filter.EMPTY_FILTER,Collections.singletonList("*"), 1, 0, "create_date desc");
        if(CollectionUtils.isEmpty(list)) {
            //没有记录的时候创建
            cloudRegistration.setMyAddress("http://edgeServer:port/api");
            cloudRegistration.setCloudAddress("http://cloudServer:port/api");
            cloudRegistration.setProjectName("ProjectA");
            cloudRegistration.setStatus(-1);
            cloudRegistration.create();
            return cloudRegistration;
        }
        return list.get(0);
    }

    @MethodService(name="pub_findOnlyOne",description = "获取唯一的配置(代理)", auth = "search")
    public CloudRegistration pubFindOnlyOne() {
        return this.findOnlyOne();
    }


    /**
     * 下发云端申请状态,如果下发的云端中有多条已经连接的状态，并且连接不可达，则强制更新状态。
     * @param rs 请求参数模型
     * @return 成功或者失败
     */
    @MethodService(name="pub_applyStatus",description = "下发云端申请状态(代理)", auth = "update")
    public boolean applyStatus(RecordSet rs) {
        String id = rs.getMeta().getArgumentStr("id",null);
        String strStatus = rs.getMeta().getArgumentStr("status",null);
        int status = Optional.ofNullable(strStatus).map(Integer::parseInt).orElse(-1);
        if(null == id || -1 == status) {
            return false;
        }
        //最新的记录是否与现有的ID比对。
        CloudRegistration cloudRegistration = this.findOnlyOne();
        if(id.equals(cloudRegistration.getId())) {
            cloudRegistration.setStatus(status);
            //更新
            rs.browse(id).callSuper(CloudRegistration.class, "update", cloudRegistration);
            return true;
        }
        return false;
    }

    public CloudRegistration findByApplicationId(String applicationId) {
        CloudRegistration cloudRegistration = findOnlyOne();
        if(!StringUtils.equals(applicationId,cloudRegistration.getId())) {
            throw new IllegalArgumentException("边端没有已经申请注册的记录！");
        }
        return cloudRegistration;
    }

    /**
     * 不受权限控制的公开方法搜索
     * @param filter 过滤器
     * @param properties 多个属性
     * @param limit limit
     * @param offset offset
     * @param order order
     * @return 实体信息
     */
    @MethodService(name = "pub_search", description = "搜索方法(代理)", auth = "search")
    public List<CloudRegistration> pubSearch(@BaseService.Spec(doc = "过滤器") Filter filter,
                                            @BaseService.Spec(doc = "多个属性") List<String> properties,
                                            @BaseService.Spec(doc = "limit") Integer limit,
                                            @BaseService.Spec(doc = "offset") Integer offset,
                                            @BaseService.Spec(doc = "order") String order) {

        return this.search(filter, properties, limit, offset, order);
    }

    /**
     * 拷贝一个新的记录
     * @param cloudRecord 云记录
     * @return 拷贝的记录
     */
    private CloudRegistration copyCloudRegistration(CloudRegistration cloudRecord) {
        CloudRegistration copyCloudRegistration = new CloudRegistration();
        copyCloudRegistration.setCloudAddress(cloudRecord.getCloudAddress());
        copyCloudRegistration.setMyAddress(cloudRecord.getMyAddress());
        copyCloudRegistration.setEdgeAlias(cloudRecord.getEdgeAlias());
        copyCloudRegistration.setProjectName(cloudRecord.getProjectName());
        copyCloudRegistration.setContactPerson(cloudRecord.getContactPerson());
        copyCloudRegistration.setContactPhone(cloudRecord.getContactPhone());
        copyCloudRegistration.setProjectDescription(cloudRecord.getProjectDescription());
        copyCloudRegistration.setEdgeProjectUrl(cloudRecord.getEdgeProjectUrl());
        copyCloudRegistration.setStatus(cloudRecord.getStatus());
        return copyCloudRegistration;
    }

    /**
     * 把请求参数转换为云端的记录集合
     * @param rs 请求参数模型
     * @return 返回Map对象
     */
    private Map<String, Object> convertEdgeRegistrationMap(RecordSet rs) {
        Map<String, Object> edgeRegistrationMap = new HashMap<>();
        edgeRegistrationMap.put("applicationId",rs.getMeta().getArgumentStr("id",null));
        edgeRegistrationMap.put("edgeAlias",rs.getMeta().getArgumentStr("edgeAlias",null));
        edgeRegistrationMap.put("edgeProjectName",rs.getMeta().getArgumentStr("projectName",null));
        edgeRegistrationMap.put("edgeProjectDescription",rs.getMeta().getArgumentStr("projectDescription",null));
        edgeRegistrationMap.put("contactPerson",rs.getMeta().getArgumentStr("contactPerson",null));
        edgeRegistrationMap.put("contactPhone",rs.getMeta().getArgumentStr("contactPhone",null));
        edgeRegistrationMap.put("edgeAddress",rs.getMeta().getArgumentStr("myAddress",null));
        edgeRegistrationMap.put("cloudAddress",rs.getMeta().getArgumentStr("cloudAddress",null));
        edgeRegistrationMap.put("edgeProjectUrl",rs.getMeta().getArgumentStr("edgeProjectUrl",null));
        edgeRegistrationMap.put("edgeDeployType", WebMode.of(ConfigUtils.get("engine.run.mode")).name());
        edgeRegistrationMap.put("edgeVersion",ConfigUtils.get("git.build.version"));
        return edgeRegistrationMap;
    }


    @MethodService(name = "pub_checkHealth", description = "检查健康状态", auth = "search")
    public void pubCheckHealth() {
    }

    public boolean isConfirmed() {
        return REGISTED.equals(this.getStatus());
    }
}