package com.oisin.qaagent;

public record JiraRequirementPreview(
        String ticketKey,
        String title,
        String description,
        String acceptanceCriteria
) {
}
