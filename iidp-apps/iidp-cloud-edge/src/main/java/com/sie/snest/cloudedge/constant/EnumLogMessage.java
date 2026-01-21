package com.sie.snest.cloudedge.constant;

/**
 * @Description 安装消息
 * @Author kinven
 * @Date 2024/3/8 15:03
 */
public enum EnumLogMessage {
    installed("安装成功"),
    installing("安装中"),

    installing_send("安装指令下发成功"),
    installing_receive("边端接收安装指令成功"),

    installing_failed("安装失败"),


    updating_send("更新指令下发成功"),

    updating_receive("边端接收更新指令成功"),


    updating_failed("应用更新失败"),

    updating_succeeded("应用更新成功"),

    uninstalling_send("卸载指令下发成功"),

    uninstalling_receive("边端接收更新指令成功"),

    uninstalling_failed("应用卸载失败"),

    uninstalling_succeeded("应用卸载成功"),

    failed_canceled("取消安装"),
    failed_timeout("安装超时"),
    failed_call("安装失败,边端安装调用失败"),

    step_down_and_up("云端下载和上传至本地应用"),

    step_up_app("上架应用"),

    step_installing_call("安装调用，请到控制台查看启动情况..."),

    step_updating_call("更新调用，请到控制台查看启动情况..."),

    step_uninstalling_call("卸载调用成功，请到控制台查看启动情况..."),

    response_message("安装指令下发成功，请在【历史】中查看安装进度"),

    response_update_message("更新指令下发成功，请在【历史】中查看更新进度"),

    response_uninstall_message("卸载指令下发成功，请在【历史】中查看更新进度"),
    ;

    private final String message;

    EnumLogMessage(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

}
