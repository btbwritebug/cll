package com.sie.snest.cloudedge.dag;


import com.sie.snest.engine.container.Meta;
import com.sie.snest.engine.container.manger.IMetaManager;
import com.sie.snest.engine.container.manger.IMetaType;
import com.sie.snest.engine.container.manger.factory.IMetaFactory;
import com.sie.snest.engine.utils.ConfigUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import static com.sie.snest.cloudedge.dag.DagConstants.MINIO_BUCKET_NAME;


/**
 * @Description Dag引擎，该实例是一个单例。全部采用DagEngine.me() 完成实例化。里面结合IIDP引擎进行实例化处理。
 * 1. DAG的定义与解析：首先需要定义DAG的数据结构，包括节点、边和依赖关系等信息。然后需要编写解析器来解析用户输入的DAG描述文件，将其转换为内部数据结构。
 * 采用JGraphT类库，扩展定义DagGraph，ExecutionNode，ExecutionEdge
 * 并增加DagParser解析器完成Dag的数据的加载
 * 2. 调度与执行：设计一个调度器来管理DAG中各个节点的执行顺序和依赖关系。可以采用拓扑排序算法来确定节点的执行顺序，同时考虑节点间的并发执行和失败重试等情况。
 * 采用DagScheduler调度器完成逻辑，根据各种关系进行重载
 * 3. 资源管理：在执行DAG过程中需要考虑资源的管理，包括CPU、内存、存储等资源的分配和释放。可以设计资源调度器来动态分配资源，避免资源的浪费和不足。
 * 利用xxl-job调度完成资源的分配，2.0版本实现
 * 4. 监控与日志：为了方便用户监控DAG的执行情况，可以设计监控系统来实时展示节点的执行状态和运行日志。同时可以设计日志系统来记录DAG的执行历史，方便排查问题和优化性能。
 * 5. 扩展与定制：考虑到不同用户的需求可能不同，可以设计插件系统来支持用户自定义节点类型和执行逻辑。同时可以提供API接口来方便用户与编排引擎进行交互。
 * 利用dag引擎，编写配置温家呢解析器，就可以实现相关的扩展，2.0版本实现
 * @Author kinven
 * @Date 2024/5/9 16:56
 * @since 1.0
 */
public class DagEngine {

    private static final ThreadLocal<Meta> engineMeta = new ThreadLocal<>();

    private DagParser dagParser;

    private DagScheduler dagScheduler;

    private DagLogger dagLogger;

    private ExecutionExceptionHandler executionExceptionHandler;
    private static DagEngine INSTANCE;

    private static final Map<String,Object> config = new HashMap<>();

    private DagEngine() {

    }

    /**
     * 单例模式
     * @return
     */
    public static DagEngine me() {
        if(Objects.isNull(INSTANCE)) {
            INSTANCE = new DagEngine();
            INSTANCE.start();
        }
        return INSTANCE;
    }

    private void start() {
        createEngineMeta();
        dagParser = new DagParser();
        dagScheduler = new DagScheduler();
        dagLogger = new DagLogger();
        executionExceptionHandler = new ExecutionExceptionHandler();
    }

    public void initConfig(Properties properties) {
        // 默认初始换配置
        config.put(MINIO_BUCKET_NAME, ConfigUtils.getOrDefault(MINIO_BUCKET_NAME,"data_sync"));
        if(null != properties) {
            for (Map.Entry<Object, Object> entry : properties.entrySet()) {
                config.put(entry.getKey().toString(), entry.getValue());
            }
        }
    }

    public void createEngineMeta() {
        if(Objects.isNull(engineMeta.get())) {
            ConfigUtils.loadAllConfig();
            String metaStoreType = ConfigUtils.get("engine.store.meta.mode");
            IMetaManager metaManager = IMetaFactory.getMetaStoreManager(IMetaType.fromString(metaStoreType));
            engineMeta.set(metaManager.meta);
        }
    }

    public Meta getEngineMeta() {
        if(Objects.isNull(engineMeta.get())) {
            createEngineMeta();
        }
        return engineMeta.get();
    }

    public DagParser getDagParser() {
        return dagParser;
    }

    public DagScheduler getDagScheduler() {
        return dagScheduler;
    }


   public DagLogger getDagLogger() {
        return dagLogger;
    }

    public Map<String,Object> getConfig() {
        return config;
    }

    public ExecutionExceptionHandler getExecutionExceptionHandler() {
        return executionExceptionHandler;
    }

    public ExecutionContext createContext() {
        ExecutionContext context = new ExecutionContext();
        context.mergerConfig(config);
        return context;
    }

}