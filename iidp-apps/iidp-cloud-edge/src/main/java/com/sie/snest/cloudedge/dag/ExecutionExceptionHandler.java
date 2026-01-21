package com.sie.snest.cloudedge.dag;

import org.apache.commons.collections.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

import static com.sie.snest.cloudedge.dag.DagConstants.*;

/**
 * @Description 异常处理类，包括执行节点重试策略
 * @Author kinven
 * @Date 2024/5/15 21:19
 */
public class ExecutionExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ExecutionExceptionHandler.class);

    private static final String DEFAULT_NODE_TYPE = "model";
    private static final String DEFAULT_APP_NAME = "iidp-cloud-edge";
    private static final String DEFAULT_MODE_NAME = "ops_data_synchronizer";
    private static final String DEFAULT_SERVICE_NAME = "restoreData";

    public boolean handle(ExecutionNode executionNode ,ExecutionContext context,Exception exception) {
        log.error("node:{} context:{} fail！error:",executionNode.getName(),context,exception);
        Map<String,Object> map = executionNode.getConfig();
        Boolean exceptionEnable = MapUtils.getBoolean(map,EXCEPTION_HANDLE_ENABLED,false);
        Boolean stopExecute = MapUtils.getBoolean(map,EXCEPTION_HANDLE_STOP,true);
        if(exceptionEnable) {
            String modelName = MapUtils.getString(map, EXCEPTION_HANDLE_MODEL_NAME, "ops_data_synchronizer");
            String serviceName = MapUtils.getString(map, EXCEPTION_HANDLE_SERVICE_NAME, "restoreData");
            try {
                DagEngine.me().getEngineMeta().get(modelName).call(serviceName, context, exception);
            } catch (Exception rollbackException) {
                log.error("node:{} context:{} rollback,error:",executionNode.getName(),context,rollbackException);
                return true;
            }
        }
        return stopExecute;
    }
}
