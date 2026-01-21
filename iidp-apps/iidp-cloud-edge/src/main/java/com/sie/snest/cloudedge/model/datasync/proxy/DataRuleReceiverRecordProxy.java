package com.sie.snest.cloudedge.model.datasync.proxy;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.model.CloudEdgeProxy;
import com.sie.snest.cloudedge.model.datasync.DataRuleReceiverRecord;
import com.sie.snest.cloudedge.model.datasync.dto.UpdateConfirmStatusRequest;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
import io.vavr.control.Try;
import lombok.AllArgsConstructor;

/**
 * @author Kris
 */
@AllArgsConstructor
public class DataRuleReceiverRecordProxy {

    public static final String PUB_QUERY_ENABLE_STATUS = "pub_QueryEnableStatus";
    public static final String PUB_UPDATE_CONFIRM_STATUS = "pub_UpdateConfirmStatus";
    private String address;

    /**
     * 查询发送端-接收端记录启用禁用状态
     *
     * @param recordId 记录ID
     * @return 启用禁用状态
     */
    public Try<String> queryEnableStatus(String recordId) {
        JSONObject args = new JSONObject();
        args.put("recordId", recordId);
        return CloudEdgeProxy.proxy(address, new DataRuleReceiverRecord())
                .call(PUB_QUERY_ENABLE_STATUS, args, JsonRpcClientUtil::getStringData);
    }

    /**
     * 接收端确认或拒绝策略后，通知发送端
     *
     * @param request 请求
     */
    public Try<Void> updateConfirmStatus(UpdateConfirmStatusRequest request) {
        JSONObject args = new JSONObject();
        args.put("request", JSONObject.toJSON(request));
        return CloudEdgeProxy.proxy(address, new DataRuleReceiverRecord())
                .call(PUB_UPDATE_CONFIRM_STATUS, args, null);
    }
}
