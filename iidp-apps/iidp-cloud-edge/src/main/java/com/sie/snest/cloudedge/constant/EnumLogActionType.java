package com.sie.snest.cloudedge.constant;

/**
 * @Description
 * @Author kinven
 * @Date 2024/4/1 14:38
 */
public enum EnumLogActionType {
    install("安装"),

    uninstall("卸载"),

    update("更新"),
    manualSync("手动同步"),
    scheduledSync("定时同步"),
    realTimeSync("实时同步"),
    ;

    private final String message;

    EnumLogActionType(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }


}
