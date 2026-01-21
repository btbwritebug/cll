package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.constant.EnumDagNodeType;
import com.sie.snest.cloudedge.constant.EnumDagStatus;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
import com.sie.snest.engine.exception.ValidationException;
import lombok.Data;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.sie.snest.cloudedge.constant.Constants.DEFAULT_PUB_PREFIX;
import static com.sie.snest.cloudedge.dag.DagConstants.*;

/**
 * @Description 正在的可执行节点,使用Wrapper结构完成
 * @Author kinven
 * @Date 2024/5/9 16:31
 */
@Data
public class ExecutionNode implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger log = LoggerFactory.getLogger(ExecutionNode.class);

    private static final String DEFAULT_NODE_TYPE = "model";
    private static final String DEFAULT_APP_NAME = "iidp-cloud-edge";
    private static final String DEFAULT_MODE_NAME = "dag_execution_node";
    private static final String DEFAULT_CREATE_SERVICE_NAME = "createRecord";
    private static final String DEFAULT_UPDATE_SERVICE_NAME = "updateRecord";
    private static final String DEFAULT_CALLBACK_ADDRESS_NAME = "myAddress";


    /**
     * 节点ID
     */
    private String id;
    /**
     * 节点编码
     */
    private String code;
    /**
     * 节点名称
     */
    private String name;
    /**
     * 节点描述
     */
    private String description;
    /**
     * 影响了执行引擎和执行方法
     * task 实现task接口的任务
     * model iidp引擎的模型
     * proxy 用于云边的代理模型
     */
    private String type;
    /**
     * 这里面可以配置app和模型，配置执行的方法，已经需要执行过程中的默认参数。
     */
    private Map<String, Object> config;


    public void init(Map<String,Object> config) {
        if(MapUtils.isEmpty(config)) {
            throw new ValidationException("must require config");
        }
        String  modelName = MapUtils.getString(config,"modelName");
        if(StringUtils.isBlank(modelName)) {
            throw new ValidationException("must require model name");
        }
        String initMethod = MapUtils.getString(config,"initMethod");
        if(StringUtils.isNotBlank(initMethod)) {
            try {
                DagEngine.me().getEngineMeta().get(modelName).call(initMethod, new Object[]{config});
            } catch (Exception e) {
                throw new ValidationException("load model error,no such method init",e);
            }
        }
    }

    public static void initCurrentNode(ExecutionNode node,ExecutionContext context) {
        JSONObject currentNode = Optional.ofNullable(context.getCurrentNode()).orElse(new JSONObject());
        currentNode.put("id",node.getId());
        currentNode.put("name",node.getName());
        currentNode.put("code",node.getCode());
        currentNode.put("type",node.getType());
        context.setCurrentNode(currentNode);
    }

    /**
     * 记录当前运行节点
     * @param node 节点
     * @param context 上下文
     */
    public void createRecord(DagGraph dag, ExecutionNode node, ExecutionContext context) {
        Map<String,Object> map = context.getConfig();
        Boolean hisEnable = MapUtils.getBoolean(map, EXECUTION_RECORD_ENABLED,true);
        Map<String,Object> config = context.getConfig();
        if(hisEnable) {
            String hisAppName = MapUtils.getString(config,EXECUTION_RECORD_APP_NAME,DEFAULT_APP_NAME);
            String hisNodeType = MapUtils.getString(config,EXECUTION_RECORD_NODE_TYPE,DEFAULT_NODE_TYPE);
            String hisProxyAddressName = MapUtils.getString(config,EXECUTION_RECORD_CALLBACK_ADDRESS_NAME,DEFAULT_CALLBACK_ADDRESS_NAME);
            Optional<String> hisProxyAddress = Optional.ofNullable(context.getDataReceiver()).map(item -> item.getString(hisProxyAddressName));
            String hisModelName = MapUtils.getString(DagEngine.me().getConfig(), EXECUTION_RECORD_MODEL_NAME, DEFAULT_MODE_NAME);
            String hisServiceName = MapUtils.getString(DagEngine.me().getConfig(), EXECUTION_RECORD_SERVICE_NAME, DEFAULT_CREATE_SERVICE_NAME);
            //先记录本地
            DagEngine.me().getEngineMeta().get(hisModelName).call(hisServiceName,node, context, EnumLogStatus.running.name());
            DagEngine.me().getEngineMeta().commit();
            //再记录远程
            if(StringUtils.contains(hisNodeType, EnumDagNodeType.proxy.name()) && hisProxyAddress.isPresent()) {
                JSONObject args = new JSONObject();
                args.put("context",context);
                args.put("status",EnumLogStatus.running.name());
                try {
                    JsonRpcClientUtil.callService(hisProxyAddress.get(), hisAppName, hisModelName, DEFAULT_PUB_PREFIX + hisServiceName, "", args, new HashMap<>());
                } catch (Exception e) {
                    log.warn("远程记录出错！,错误信息{}",e.getMessage());
                }
            }
        }
    }

    /**
     * 更新当前的节点状态
     * @param context 上下文
     */
    public void updateRecord(DagGraph dag, ExecutionNode node, ExecutionContext context, String status, String message) {
        Map<String,Object> map = context.getConfig();
        Boolean hisEnable = MapUtils.getBoolean(map,EXECUTION_RECORD_ENABLED,true);
        if(hisEnable) {
            String hisAppName = MapUtils.getString(map,EXECUTION_RECORD_APP_NAME,DEFAULT_APP_NAME);
            String hisNodeType = MapUtils.getString(map,EXECUTION_RECORD_NODE_TYPE,DEFAULT_NODE_TYPE);
            String callbackAddressName = MapUtils.getString(map,EXECUTION_RECORD_CALLBACK_ADDRESS_NAME,DEFAULT_CALLBACK_ADDRESS_NAME);
            Optional<String> hisProxyAddress = Optional.ofNullable(context.getDataReceiver()).map(item -> item.getString(callbackAddressName));
            String hisModelName = MapUtils.getString(map, EXECUTION_RECORD_MODEL_NAME, DEFAULT_MODE_NAME);
            String hisServiceName = MapUtils.getString(map, EXECUTION_RECORD_SERVICE_NAME, DEFAULT_UPDATE_SERVICE_NAME);
            DagEngine.me().getEngineMeta().get(hisModelName).call(hisServiceName, node,context,status,message);
            DagEngine.me().getEngineMeta().commit();
            //再记录远程
            if(StringUtils.contains(hisNodeType, EnumDagNodeType.proxy.name()) && hisProxyAddress.isPresent()) {
                JSONObject args = new JSONObject();
                args.put("context",context);
                args.put("status",EnumLogStatus.running.name());
                args.put("message",message);
                try {
                    JsonRpcClientUtil.callService(hisProxyAddress.get(), hisAppName, hisModelName, DEFAULT_PUB_PREFIX + hisServiceName, "", args, new HashMap<>());
                } catch (Exception e) {
                    log.warn("远程记录出错！,错误信息{}",e.getMessage());
                }
            }
        }
    }

    /**
     * 正确的执行系统
     * @param dag 当前执行的图
     * @param context 运行时候的信息
     * @return 返回当前的实例ID
     * @throws ExecutionException
     */
    public boolean execute(DagGraph dag, ExecutionContext context) throws ExecutionException {
        boolean nextFlag = true;
        if(Objects.isNull(context)) {
            throw new ValidationException("must require context");
        }
        Map<String,Object> config = context.getConfig();
        if(MapUtils.isEmpty(config)) {
            config = new HashMap<>();
        }
        //合并config，局部覆盖默认的全部
        config.putAll(Optional.of(this.config).orElse(new HashMap<>()));
        this.init(config);
        String appName = MapUtils.getString(this.config,"appName");
        String modelName = MapUtils.getString(this.config,"modelName");
        String serviceName = MapUtils.getString(this.config,"serviceName","execute");
        if(StringUtils.isBlank(modelName)) {
            throw new ValidationException("must require model name");
        }
        // 初始化当前节点到context
        initCurrentNode(this,context);
        try {
            //执行前，设置临时参数
//            context.setCurrentDag(dag.toJson());
//            context.setCurrentNode(this.toJson());
            // 执行前做历史记录
            if (StringUtils.equals(this.type, "model")) {
                createRecord(dag, this, context);
                DagEngine.me().getEngineMeta().get(modelName).call(serviceName, context);
                updateRecord(dag, this, context, EnumLogStatus.success.name(), "success");
            } else if (StringUtils.equals(this.type, "proxy")) {
                createRecord(dag, this, context);
                String proxyAddressName = MapUtils.getString(this.config,"proxyAddressName","address");
                Optional<String> proxyAddress = Optional.ofNullable(context.getDataReceiver()).map(item -> item.getString(proxyAddressName));
                if(!proxyAddress.isPresent()) {
                    throw new ValidationException(String.format("config [dataReceiver].[%s] is require for proxy",proxyAddressName));
                }
                Map<String, Object> proxyContext = new HashMap<>();
                //默认超时半个小时
                proxyContext.put(Constants.KEY_CONNECT_TIMEOUT, MapUtils.getInteger(config, Constants.KEY_CONNECT_TIMEOUT, 30 * 60));
                JSONObject proxyArgs = new JSONObject();
                proxyArgs.put("context", context);
                JSONObject response = JsonRpcClientUtil.callService(
                        proxyAddress.get(),
                        appName,
                        modelName,
                        serviceName,
                        null,
                        proxyArgs,
                        proxyContext
                );
                JSONObject dataJson = new JSONObject(JsonRpcClientUtil.getMapData(response));
                context.mergeVariable(dataJson.getJSONObject("variables"));
                updateRecord(dag, this, context, EnumLogStatus.success.name(), "success");
            } else if(StringUtils.equals(this.type, "engineProxy")) {
                //属于直接跳转到远端引擎执行
                createRecord(dag, this, context);
                String proxyAddressName = MapUtils.getString(this.config,"proxyAddressName","address");
                String proxyAddress = Optional.ofNullable(context.getDataReceiver()).map(item -> item.getString(proxyAddressName)).orElse("");
                if(StringUtils.isBlank(proxyAddress)) {
                    throw new ValidationException(String.format("config [dataReceiver].[%s] is require for engineProxy",proxyAddressName));
                }
                String callbackAddressName = MapUtils.getString(this.config,"callbackAddressName");
                context.mergeVariable("callbackAddressName",callbackAddressName);
                JSONObject proxyArgs = new JSONObject();
                proxyArgs.put("context", context);
                Map<String,Object> proxyContext = new HashMap<>();

                //请在执行的时候采用异步方法，让执行马上返回
                JSONObject response = JsonRpcClientUtil.callService(proxyAddress,appName,modelName,serviceName,null,proxyArgs,proxyContext);
                JSONObject dataJson = new JSONObject(JsonRpcClientUtil.getMapData(response));
                context.mergeVariable(dataJson.getJSONObject("variables"));
                context.setStatus(EnumDagStatus.breaked.name());
                updateRecord(dag, this, context, EnumLogStatus.success.name(), "success");
            } else if(StringUtils.equals(this.type, "sidecar")) {
                createRecord(dag, this, context);
                //边车模式，通过kafka进行发送通信处理
                nextFlag = false;
                context.setStatus(EnumDagStatus.breaked.name());
                updateRecord(dag, this, context, EnumLogStatus.success.name(), "success");
            } else {
                throw new ValidationException("task type is not support");
            }
        } catch (Exception e) {
            log.error("execute node error",e);
            updateRecord(dag,this,context,EnumLogStatus.failed.name(),e.getMessage());
            //异常处理策略
            throw new ExecutionException("execute node error:" + e.getMessage());
        } finally {
            //执行完成后，删除临时参数
//            context.setCurrentDag(new JSONObject());
//            context.setCurrentNode(new JSONObject());
        }
        return nextFlag;
    }
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        result = prime * result + ((code == null) ? 0 : code.hashCode());
        return result;
    }

    public boolean equals(Object o) {
        //只要比较id和code是否一致即可
        if(o instanceof ExecutionNode) {
            ExecutionNode node = (ExecutionNode) o;
            return Objects.equals(this.id,node.getId()) && Objects.equals(this.code,node.getCode());
        }
        return false;
    }


    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("id",this.id);
        json.put("code",this.code);
        json.put("name",this.name);
        json.put("description",this.description);
        json.put("type",this.type);
        json.put("config",this.config);
        return json;
    }


}
