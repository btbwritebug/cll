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
public class UpdateConfirmStatusRequest {

    private String receiverRecordId;

    private String confirmStatus;
}
