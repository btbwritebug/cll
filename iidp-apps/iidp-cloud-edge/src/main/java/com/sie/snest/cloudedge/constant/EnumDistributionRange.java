package com.sie.snest.cloudedge.constant;

/**
 * @Description 下发为，使用增量还是全量进行
 * @Author kinven
 * @Date 2024/5/14 19:10
 */
public enum EnumDistributionRange {

    //全量
    FULL("0"),
    //增量
    INCREMENTAL("1");

    private String code;

    EnumDistributionRange(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }





}
