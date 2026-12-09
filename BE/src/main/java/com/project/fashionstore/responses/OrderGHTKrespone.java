package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@Data
@Builder
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)

public class OrderGHTKrespone {

    @JsonProperty("partner_id")
    private String partnerId;
    private String label;
    private int area;
    private int fee;
    @JsonProperty("insurance_fee")
    private int insuranceFee;
    @JsonProperty("estimated_pick_time")
    private String estimatedPickTime;
    @JsonProperty("estimated_deliver_time")
    private String estimatedDeliverTime;
    private Object[] products;
    @JsonProperty("status_id")
    private int statusId;
    @JsonProperty("tracking_id")
    private int trackingId;
    @JsonProperty("sorting_code")
    private String sortingCode;
    @JsonProperty("date_to_delay_pick")
    private String dateToDelayPick;
    @JsonProperty("pick_work_shift")
    private int pickWorkShift;
    @JsonProperty("date_to_delay_deliver")
    private String dateToDelayDeliver;
    @JsonProperty("deliver_work_shift")
    private int deliverWorkShift;
    @JsonProperty("pkg_draft_id")
    private int pkgDraftId;
    @JsonProperty("is_xfast")
    private int isXfast;
}


