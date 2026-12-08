package com.oisin.qaagent;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jira/requirements")
public class JiraRequirementController {

    private final JiraClient jiraClient;
    private final JiraRequirementMapper jiraRequirementMapper;

    public JiraRequirementController(
            JiraClient jiraClient,
            JiraRequirementMapper jiraRequirementMapper) {
        this.jiraClient = jiraClient;
        this.jiraRequirementMapper = jiraRequirementMapper;
    }

    @GetMapping("/preview")
    public JiraRequirementPreview preview(
            @RequestParam("ticketKey") String ticketKey) {
        var issue = jiraClient.getIssue(ticketKey);
        return jiraRequirementMapper.toPreview(issue);
    }
}