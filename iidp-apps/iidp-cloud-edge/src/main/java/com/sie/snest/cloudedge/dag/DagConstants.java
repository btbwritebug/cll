package com.sie.snest.cloudedge.dag;

/**
 * @Description
 * @Author kinven
 * @Date 2024/5/15 13:54
 */
public interface DagConstants {

    public static final String EXECUTION_PROXY_ADDRESS = "dagEngine.execution.proxyAddress";
    /**
     * DAG日志开关
     */
    public static final String LOG_DAG_ENABLED = "dagEngine.execution.dagLog.enabled";
    public static final String LOG_DAG_NODE_TYPE = "dagEngine.execution.dagLog.nodeType";
    public static final String LOG_DAG_CALLBACK_ADDRESS_NAME = "dagEngine.execution.dagLog.callbackAddressName";
    public static final String LOG_DAG_APP_NAME = "dagEngine.execution.dagLog.appName";
    /**
     * DAG日志对应的模型名称
     */
    public static final String LOG_DAG_MODEL_NAME = "dagEngine.execution.dagLog.modelName";
    /**
     * DAG日志对应的服务名称
     */
    public static final String LOG_DAG_SERVICE_NAME = "dagEngine.execution.dagLog.serviceName";

    /**
     * NODE日志开关
     */
    public static final String LOG_NODE_ENABLED = "dagEngine.execution.nodeLog.enabled";
    public static final String LOG_NODE_NODE_TYPE = "dagEngine.execution.nodeLog.nodeType";
    public static final String LOG_NODE_CALLBACK_ADDRESS_NAME = "dagEngine.execution.nodeLog.callbackAddressName";
    public static final String LOG_NODE_APP_NAME = "dagEngine.execution.nodeLog.appName";
    /**
     * NODE日志对应的模型名称
     */
    public static final String LOG_NODE_MODEL_NAME = "dagEngine.execution.nodeLog.modelName";
    /**
     * NODE日志对应的服务名称
     */
    public static final String LOG_NODE_SERVICE_NAME = "dagEngine.execution.nodeLog.serviceName";

    /**
     * 执行记录开关
     */
    public static final String EXECUTION_RECORD_ENABLED = "dagEngine.execution.record.enabled";
    public static final String EXECUTION_RECORD_NODE_TYPE = "dagEngine.execution.record.nodeType";
    public static final String EXECUTION_RECORD_CALLBACK_ADDRESS_NAME = "dagEngine.execution.record.callbackAddressName";
    public static final String EXECUTION_RECORD_APP_NAME = "dagEngine.execution.record.appName";
    public static final String EXECUTION_RECORD_MODEL_NAME = "dagEngine.execution.record.modelName";
    public static final String EXECUTION_RECORD_SERVICE_NAME = "dagEngine.execution.record.serviceName";


    public static final String EXCEPTION_HANDLE_ENABLED = "dagEngine.exception.handle.enabled";
    public static final String EXCEPTION_HANDLE_MODEL_NAME = "dagEngine.exception.handle.modelName";
    public static final String EXCEPTION_HANDLE_SERVICE_NAME = "dagEngine.exception.handle.serviceName";

    public static final String EXCEPTION_HANDLE_STOP = "dagEngine.exception.handle.stop";
    public static final String MINIO_BUCKET_NAME = "dagEngine.minio.bucketName";

    public static final String CONFLICT_RESOLUTION = "conflictResolution";


}
