package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.EnumDagNodeType;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static com.sie.snest.cloudedge.constant.Constants.DEFAULT_PUB_PREFIX;
import static com.sie.snest.cloudedge.dag.DagConstants.*;

/**
 * @Description
 * @Author kinven
 * @Date 2024/5/12 19:23
 */
public class DagLogger {
    private static final Logger log = LoggerFactory.getLogger(DagLogger.class);
    private static final String DEFAULT_NODE_TYPE = "model";
    private static final String DEFAULT_APP_NAME = "iidp-cloud-edge";
    private static final String DEFAULT_MODE_NAME = "ops_log_data_rule";
    private static final String DEFAULT_DAG_SERVICE_NAME = "logDagRecord";
    private static final String DEFAULT_NODE_SERVICE_NAME = "logNodeRecord";
    private static final String DEFAULT_CALLBACK_ADDRESS_NAME = "myAddress";

    // 监控Dag的执行情况，实时展示节点的执行情况
    public void dagLog(DagGraph dag, ExecutionContext context, String status, String message) {
        log.debug("dag:{} status:{} message:{}",dag.getName(),status,message);
        dagLog(context,status,message);
    }

    public void dagLog(ExecutionContext context, String status, String message) {
        log.debug("dag:{} status:{} message:{}",context.getCurrentDag().getString("code"),status,message);
        Map<String,Object> config = context.getConfig();
        Boolean dagLogEnable = MapUtils.getBoolean(config,LOG_DAG_ENABLED,false);
        if(dagLogEnable) {
            String nodeType = MapUtils.getString(config,LOG_DAG_NODE_TYPE,DEFAULT_NODE_TYPE);
            String callbackAddressName = MapUtils.getString(config,LOG_DAG_CALLBACK_ADDRESS_NAME,DEFAULT_CALLBACK_ADDRESS_NAME);
            Optional<String> callbackAddress = Optional.ofNullable(context.getDataReceiver()).map(item->item.getString(callbackAddressName));
            String logAppName = MapUtils.getString(config, LOG_DAG_APP_NAME, DEFAULT_APP_NAME);
            String logModelName = MapUtils.getString(config, LOG_DAG_MODEL_NAME, DEFAULT_MODE_NAME);
            String logServiceName = MapUtils.getString(config, LOG_DAG_SERVICE_NAME, DEFAULT_DAG_SERVICE_NAME);
            //默认要记录本地的日志
            DagEngine.me().getEngineMeta().get(logModelName).call(logServiceName, context, status, message);
            DagEngine.me().getEngineMeta().commit();
            //如果是含有proxy，并且proxy地址不为空则进行远程代理
            if(StringUtils.contains(nodeType, EnumDagNodeType.proxy.name()) && callbackAddress.isPresent()) {
                JSONObject args = new JSONObject();
                args.put("context",context);
                args.put("status",status);
                args.put("message",message);
                JsonRpcClientUtil.callService(callbackAddress.get(),logAppName,logModelName, DEFAULT_PUB_PREFIX +logServiceName,"",args,new HashMap<>());
            }
        }
    }

    // 记录dag的节点执行情况，可能会出现子图，dag是子图的情况
    public void nodeLog(DagGraph dag, ExecutionNode node, ExecutionContext context, String status, String message) {
        log.debug("dag:{} node:{} status:{} message:{}",dag.getName(),node.getName(),status,message);
        nodeLog(context,status,message);
    }

    public void nodeLog(ExecutionContext context, String status, String message) {
        // 记录节点的执行日志，包括执行历史和异常信息
        log.debug("dag:{} node:{} status:{} message:{}",context.getCurrentDag().getString("code"),context.getCurrentNode().getString("code"),status,message);
        Map<String,Object> config = context.getConfig();
        Boolean nodeLogEnable = MapUtils.getBoolean(config,LOG_NODE_ENABLED,false);
        if(nodeLogEnable) {
            String nodeType = MapUtils.getString(config,LOG_NODE_NODE_TYPE,DEFAULT_NODE_TYPE);
            String callbackAddressName = MapUtils.getString(config,LOG_NODE_CALLBACK_ADDRESS_NAME,DEFAULT_CALLBACK_ADDRESS_NAME);
            Optional<String> callbackAddress = Optional.ofNullable(context.getDataReceiver()).map(item->item.getString(callbackAddressName));
            String logAppName = MapUtils.getString(config, LOG_NODE_APP_NAME, DEFAULT_APP_NAME);
            String logModelName = MapUtils.getString(config, LOG_NODE_MODEL_NAME, DEFAULT_MODE_NAME);
            String logServiceName = MapUtils.getString(config, LOG_NODE_SERVICE_NAME, DEFAULT_NODE_SERVICE_NAME);
            //默认记录本地节点
            DagEngine.me().getEngineMeta().get(logModelName).call(logServiceName, context, status, message);
            DagEngine.me().getEngineMeta().commit();
            //如果是含有proxy，并且proxy地址不为空则进行远程代理
            if(StringUtils.contains(nodeType, EnumDagNodeType.proxy.name()) && callbackAddress.isPresent()) {
                JSONObject args = new JSONObject();
                args.put("context",context);
                args.put("status",status);
                args.put("message",message);
                JsonRpcClientUtil.callService(callbackAddress.get(),logAppName,logModelName, DEFAULT_PUB_PREFIX +logServiceName,"",args,new HashMap<>());
            }

        }

    }

}
