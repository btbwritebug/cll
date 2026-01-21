package com.sie.snest.cloudedge.model.datasync.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Kris
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QuerySenderInfoResponse {

    private String name;
    private String alias;
    private String type;
    private String address;
}
