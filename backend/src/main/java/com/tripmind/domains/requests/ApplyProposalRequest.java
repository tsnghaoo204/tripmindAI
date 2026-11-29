package com.tripmind.domains.requests;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplyProposalRequest {

    @NotBlank(message = "Proposal ID is required")
    private String proposalId;
}
