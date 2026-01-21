package com.sie.snest.cloudedge.dag;

/**
 * @Description 相关任务的接口模型，在iidp中暂时不用处理。暂时没有开发
 * @Author kinven
 * @Date 2024/5/11 15:22
 */
public interface ExecutionTask {

    void init(ExecutionContext context) throws ExecutionException;

    void execute(ExecutionContext context) throws ExecutionException;

    void rollback(ExecutionContext context) throws ExecutionException;
}
