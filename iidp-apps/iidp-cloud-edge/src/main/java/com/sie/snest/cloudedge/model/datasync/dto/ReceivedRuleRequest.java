package com.sie.snest.cloudedge.model.datasync.dto;

import com.sie.snest.cloudedge.model.datasync.DataReceiver;
import lombok.Data;

import java.sql.Timestamp;

/**
 * @author Kris
 */
@Data
public class ReceivedRuleRequest {
    /**
     * 如果有 ID，就是更新
     */
    private String id;
    /**
     * @see DataReceiver#RECEIVER_TYPE_CLOUD
     * @see DataReceiver#RECEIVER_TYPE_EDGE
     */
    private String senderType;
    /**
     * 如果是边端，就是边端的 applicationId
     * 如果是云端，这里为 null
     */
    private String applicationId;
    private String ruleName;
    private String ruleDescription;
    private String ruleCode;
    private String model;

    private Boolean manualSync;

    private Boolean scheduledSync;

    private Boolean realTimeSync;

    private String distributionRange;

    private String issueMethod;
    private String syncField;

    private String scope;

    private String limited;

    private Timestamp startTime;

    private Timestamp endTime;

    private String receiverStrategy;

    private String conflictResolution;

    private String exceptionHandling;

    private String backupSetting;
    private Integer retryTimes;
    private Integer retryInterval;
    private Integer version;
    private String auditConfig;
    private String modelIds;
    private String receiverRecordId;
}

