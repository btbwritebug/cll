package com.sie.snest.cloudedge.constant;

/**
 * @Description
 * @Author kinven
 * @Date 2024/4/3 10:54
 */
public enum EnumAppStatus {
    installable("可安装"),
    installing("安装中"),
    updatable("可更新"),
    failed("安装失败"),
    installed("已安装"),
    uninstalled("已卸载"),
    ;

    private final String label;

    EnumAppStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }


}
