package com.sie.snest.cloudedge.constant;

/**
 * @Description
 * @Author kinven
 * @Date 2024/3/8 15:03
 */
public enum EnumLogStatus {
    installing("安装中"),
    installed("安装成功"),
    failed("处理失败"),

    updating("更新中"),

    updated("更新成功"),

    uninstalling("卸载中"),

    uninstalled("卸载成功"),

    canceled("取消处理"),
    timeout("处理超时"),

    success("成功"),

    running("运行中"),
    ;

    private final String message;

    EnumLogStatus(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

}
