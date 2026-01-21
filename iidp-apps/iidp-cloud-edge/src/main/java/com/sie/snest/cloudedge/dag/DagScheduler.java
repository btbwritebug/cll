package com.sie.snest.cloudedge.dag;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.EnumDagStatus;
import com.sie.snest.cloudedge.constant.EnumLogStatus;
import com.sie.snest.engine.exception.ValidationException;
import com.sie.snest.engine.utils.IdGenerator;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Iterator;
import java.util.Optional;

/**
 * @Description 调度与执行：设计一个调度器来管理DAG中各个节点的执行顺序和依赖关系。可以采用拓扑排序算法来确定节点的执行顺序，同时考虑节点间的并发执行和失败重试等情况
 * @Author kinven
 * @Date 2024/5/12 16:30
 */
public class DagScheduler {
    private static final Logger log = LoggerFactory.getLogger(DagScheduler.class);

    public DagScheduler() {
    }

    /**
     * 执行context中的dag，依赖context必须含有DagTemplate的结构
     * @param dagCode Dag编码
     * @param context 上下文
     */
    public void schedule(String dagCode,ExecutionContext context) {
        this.schedule(dagCode,context,null,false);
    }

    /**
     * 执行context中的dag，依赖context必须含有DagTemplate的结构
     * @param dagCode dagCode
     * @param context 上下文
     * @param startNodeId 开始节点
     * @param skip 是否跳过
     */
    public void schedule(String dagCode,ExecutionContext context,String startNodeId,boolean skip) {
        //通过引擎context直接执行
        if(StringUtils.isBlank(dagCode)) {
            throw new ValidationException("dagCode不能为空");
        }
        if(null == context || null == context.getDagTemplate()) {
            throw new ValidationException("dagTemplate不能为空");
        }
        JSONObject dagGraph = context.getDagTemplate();
        JSONObject currentDag = Optional.ofNullable(context.getCurrentDag()).orElse(new JSONObject());
        DagGraph dag = currentDag.isEmpty()?DagEngine.me().getDagParser().createDagFromTemplate(dagGraph): DagEngine.me().getDagParser().parseDag(dagGraph);
        if(StringUtils.equals(dagCode,dag.getCode())) {
            currentDag.put("id",dag.getId());
            currentDag.put("code",dag.getCode());
            currentDag.put("topDagId",dag.getId());
            currentDag.put("topDagCode",dag.getCode());
            context.setCurrentDag(currentDag);
        } else {
            JSONArray subDags = Optional.ofNullable(dagGraph.getJSONArray("subDags")).orElse(new JSONArray());
            Optional<JSONObject> subDag = subDags.toJavaList(JSONObject.class).stream().filter(
                    o -> StringUtils.equals(dagCode, o.getString("code"))).findAny();
            if (subDag.isPresent()) {
                dag = DagEngine.me().getDagParser().createDagFromTemplate(subDag.get());
                currentDag.put("id", dag.getId());
                currentDag.put("code", dag.getCode());
                context.setCurrentDag(currentDag);
            }
        }
        JSONObject currentNode = Optional.ofNullable(context.getCurrentNode()).orElse(new JSONObject());
        if(currentNode.isEmpty() || StringUtils.isBlank(startNodeId)) {
            if (!dag.iterator().hasNext()) {
                // 抛出异常，没有实例
                log.warn("dag not has nodes！");
                throw new ExecutionException("dag not has nodes！");
            }
            ExecutionNode startNode = dag.iterator().next();
            startNodeId = startNode.getId();
            currentNode.put("id",startNode.getId());
            currentNode.put("code",startNode.getCode());
            currentNode.put("name",startNode.getName());
            currentNode.put("type",startNode.getType());
        }
        this.schedule(dag,context,startNodeId,skip);
    }
    /**
     * 执行Dag，有可能Dag是子图，需要进行调整
     * @param dag Dag图或者子图
     * @param context 上下文
     */
    public void schedule(DagGraph dag, ExecutionContext context) {
        // 使用拓扑排序算法确定节点的执行顺序，并考虑节点间的并发执行和失败重试等情况
        this.validate(dag);
        if(!dag.iterator().hasNext()) {
            // 抛出异常，没有实例
            log.warn("dag not has content！");
            throw new ExecutionException("dag not has content！");
        }
        ExecutionNode startNode = dag.iterator().next();
        this.schedule(dag,context,startNode);
    }

    /**
     * 执行Dag，有可能Dag是子图，需要进行调整
     * @param dag Dag图或者子图
     * @param context 上下文
     * @param startNode 开始节点
     */
    public void schedule(DagGraph dag, ExecutionContext context, ExecutionNode startNode) {
        this.schedule(dag,context,startNode.getId());
    }

    /**
     * 执行Dag，有可能Dag是子图，需要进行调整
     * @param dag Dag图或者子图
     * @param context 上下文
     * @param startNodeId 开始节点Id
     */
    public void schedule(DagGraph dag, ExecutionContext context, String startNodeId) {
        schedule(dag,context,startNodeId,false);
    }

    /**
     * 执行Dag，有可能Dag是子图，需要进行调整
     * @param dag dag
     * @param context 上下文
     * @param startNodeId 开始节点
     * @param skip 是否跳过节点
     */
    public void schedule(DagGraph dag, ExecutionContext context, String startNodeId,boolean skip) {
        // 使用拓扑排序算法确定节点的执行顺序，并考虑节点间的并发执行和失败重试等情况
        this.validate(dag);
        if(StringUtils.isEmpty(context.getTraceId())) {
            context.setTraceId(IdGenerator.nextId());
        }
        // 记录日志，并开始执行每一个节点
        DagEngine.me().getDagLogger().dagLog(dag,context, EnumLogStatus.running.name(),"start dag");
        Iterator<ExecutionNode> iterator = dag.iterator();
        boolean failedFlag = false;
        boolean continueFlag = false;
        String errorMessage = "";
        while (iterator.hasNext()) {
            ExecutionNode currentNode = iterator.next();
            if(StringUtils.equals(context.getStatus(), EnumDagStatus.failed.name())
                    || StringUtils.equals(context.getStatus(), EnumDagStatus.breaked.name())) {
                break;
            }
            if(!continueFlag) {
                if (StringUtils.equals(startNodeId, currentNode.getId())) {
                    continueFlag = true;
                    if(skip) {
                        continue;
                    }
                } else {
                    continue;
                }
            }
            try {
                //未来扩展为错误重试 优先再执行3词，3次失败后再继续处理。
                DagEngine.me().getDagLogger().nodeLog(dag, currentNode, context, EnumLogStatus.running.name(), "start node");
                //执行
                boolean nextFlag = currentNode.execute(dag, context);
                DagEngine.me().getDagLogger().nodeLog(dag, currentNode, context, EnumLogStatus.success.name(), "finish node");
                if (!nextFlag) {
                    break;
                }
            } catch (Exception e) {
                //异常处理
                errorMessage = String.format("执行节点[%s]失败，异常信息：\n%s",currentNode.getCode(),e.getMessage());
                DagEngine.me().getDagLogger().nodeLog(dag, currentNode, context, EnumLogStatus.failed.name(), errorMessage);
                DagEngine.me().getDagLogger().dagLog(dag, context, EnumLogStatus.failed.name(), errorMessage);
                boolean stopFlag = DagEngine.me().getExecutionExceptionHandler().handle(currentNode, context, e);
                if (stopFlag) {
                    failedFlag = true;
                    context.setStatus(EnumDagStatus.breaked.name());
                    throw new ExecutionException(errorMessage,e);
                }
            }
        }
        //dag全体完成
        DagEngine.me().getDagLogger().dagLog(dag,context, failedFlag?EnumLogStatus.failed.name():EnumLogStatus.success.name(), errorMessage);
    }

    public void validate(DagGraph dag) throws ExecutionException {
        if(null == dag || StringUtils.isEmpty(dag.getId())) {
            // 抛出异常，没有实例
            log.warn("dag is null");
            throw new ExecutionException("dag is null");
        }
    }

}
