package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.entity.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown=true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AnalysisRfmResponse {

    private Long userId;

    private User user;
    @JsonProperty("last_order_date")
    private String lastOrderDate;
    private Long recency;
    private Long frequency;
    private Double monetary;
    @JsonProperty("frequency_percent")
    private Double frequencyPercent;
    @JsonProperty("monetary_percent")
    private Double monetaryPercent;
    @JsonProperty("recency_rank")
    private Integer recencyRank;
    @JsonProperty("frequency_rank")
    private Long frequencyRank;
    @JsonProperty("monetary_rank")
    private Long monetaryRank;
    @JsonProperty("rfm_rank")
    private String rfmRank;
    @JsonProperty("rfm_segment")
    private String rfmSegment;

    @JsonProperty("first_month")
    private String firstMonth;

    @JsonProperty("month_no")
    private Long retentionMonthNo;

    @JsonProperty("new_users")
    private Long newUsers;

    @JsonProperty("retained_users")
    private Long retainedUsers;

    @JsonProperty("retention_rate_percent")
    private Double value;
}