package com.sie.snest.cloudedge.model.datasync.proxy;

import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.model.CloudEdgeProxy;
import com.sie.snest.cloudedge.model.datasync.DataRuleReceiverSide;
import com.sie.snest.cloudedge.model.datasync.dto.QueryReceiverConfirmStatusRequest;
import com.sie.snest.cloudedge.model.datasync.dto.QuerySenderInfoResponse;
import com.sie.snest.cloudedge.model.datasync.dto.ReceivedRuleRequest;
import com.sie.snest.cloudedge.utils.JsonRpcClientUtil;
import io.vavr.control.Try;
import lombok.AllArgsConstructor;

import java.util.Objects;

/**
 * @author Kris
 */
@AllArgsConstructor
public class DataRuleReceiverSideProxy {

    public static final String PUB_QUERY_CONFIRM_STATUS = "pub_QueryConfirmStatus";
    public static final String PUB_QUERY_SENDER_INFO = "pub_querySenderInfo";
    public static final String PUB_HANDLE_RECEIVED_RULE = "pub_HandleReceivedRule";
    private final String address;

    /**
     * 发送数据同步规则到接收端
     *
     * @param rule 规则
     */
    public Try<Void> sendDataRuleToReceiver(ReceivedRuleRequest rule) {
        JSONObject args = new JSONObject();
        args.put("request", JSONObject.toJSON(rule));
        return CloudEdgeProxy.proxy(address, new DataRuleReceiverSide())
                .call(PUB_HANDLE_RECEIVED_RULE, args, null);
    }

    /**
     * 查询接收端是否已经确认或拒绝策略
     *
     * @param request 规则ID
     * @return 确认或拒绝状态
     */
    public Try<String> queryReceiverConfirmStatus(QueryReceiverConfirmStatusRequest request) {
        JSONObject args = new JSONObject();
        args.put("request", JSONObject.toJSON(request));
        return CloudEdgeProxy.proxy(address, new DataRuleReceiverSide())
                .call(PUB_QUERY_CONFIRM_STATUS, args, JsonRpcClientUtil::getStringData);
    }

    /**
     * 查询对于接收端来说，发送端的信息
     *
     * @param ruleId 规则 ID
     * @return 发送端信息
     */
    public Try<QuerySenderInfoResponse> querySenderInfo(String ruleId) {
        JSONObject args = new JSONObject();
        args.put("ruleId", ruleId);
        return CloudEdgeProxy.proxy(address, new DataRuleReceiverSide())
                .call(PUB_QUERY_SENDER_INFO, args, JsonRpcClientUtil::getMapData)
                .map(senderInfo -> {
                    QuerySenderInfoResponse result = new QuerySenderInfoResponse();
                    result.setName(Objects.toString(senderInfo.get("name"), null));
                    result.setAlias(Objects.toString(senderInfo.get("alias"), null));
                    result.setType(Objects.toString(senderInfo.get("type"), null));
                    result.setAddress(Objects.toString(senderInfo.get("address"), null));
                    return result;
                });
    }
}
