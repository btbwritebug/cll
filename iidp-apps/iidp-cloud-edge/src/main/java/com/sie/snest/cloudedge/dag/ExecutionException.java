package com.sie.snest.cloudedge.dag;

/**
 * @Description
 * @Author kinven
 * @Date 2024/5/9 16:05
 */
public class ExecutionException extends RuntimeException {

    ExecutionContext context;

    public ExecutionException(String message) {
        super(message);
    }
    public ExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
    public ExecutionException(Throwable cause) {
        super(cause);
    }

    public ExecutionException(String message,ExecutionContext context) {
        super(message);
        this.context = context;
    }
    public ExecutionException(String message, Throwable cause,ExecutionContext context) {
        super(message, cause);
        this.context = context;
    }
    public ExecutionException(Throwable cause,ExecutionContext context) {
        super(cause);
        this.context = context;
    }
    public ExecutionContext getContext() {
        return context;
    }
}
