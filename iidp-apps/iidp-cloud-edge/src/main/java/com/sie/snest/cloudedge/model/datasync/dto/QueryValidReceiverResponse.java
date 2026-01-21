package com.sie.snest.cloudedge.model.datasync.dto;

import lombok.Data;

/**
 * @author Kris
 */
@Data
public class QueryValidReceiverResponse {

    private String id;
    private String name;
    private String alias;
    private String type;
    private String applicationId;
    private String address;
    private Boolean selected;
}
