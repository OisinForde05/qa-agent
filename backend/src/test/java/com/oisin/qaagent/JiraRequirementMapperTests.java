package com.oisin.qaagent;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JiraRequirementMapperTests {

    private final JsonMapper json = JsonMapper.builder().build();
    private final JiraRequirementMapper mapper = new JiraRequirementMapper();

    @Test
    void mapsTextParagraphsAndLineBreaks() {
        JsonNode issue = ticket("""
                {
                  "type": "doc",
                  "version": 1,
                  "content": [
                    {
                      "type": "paragraph",
                      "content": [
                        {"type": "text", "text": "Add "},
                        {
                          "type": "text",
                          "text": "a task.",
                          "marks": [{"type": "strong"}]
                        },
                        {"type": "hardBreak"},
                        {"type": "text", "text": "Use a title."}
                      ]
                    },
                    {
                      "type": "paragraph",
                      "content": [
                        {"type": "text", "text": "Show the saved task."}
                      ]
                    }
                  ]
                }
                """);

        JiraRequirementPreview preview = mapper.toPreview(issue);

        assertEquals("QA-12", preview.ticketKey());
        assertEquals("Add a task", preview.title());
        assertEquals(
                "Add a task.\nUse a title.\nShow the saved task.",
                preview.description()
        );
        assertEquals("", preview.acceptanceCriteria());
    }

    @Test
    void preservesBulletAndNumberedLists() {
        JsonNode issue = ticket("""
                {
                  "type": "doc",
                  "version": 1,
                  "content": [
                    {
                      "type": "bulletList",
                      "content": [
                        {
                          "type": "listItem",
                          "content": [
                            {
                              "type": "paragraph",
                              "content": [
                                {"type": "text", "text": "Enter a title."}
                              ]
                            }
                          ]
                        }
                      ]
                    },
                    {
                      "type": "orderedList",
                      "attrs": {"order": 3},
                      "content": [
                        {
                          "type": "listItem",
                          "content": [
                            {
                              "type": "paragraph",
                              "content": [
                                {"type": "text", "text": "Select Add."}
                              ]
                            }
                          ]
                        },
                        {
                          "type": "listItem",
                          "content": [
                            {
                              "type": "paragraph",
                              "content": [
                                {"type": "text", "text": "Check the list."}
                              ]
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
                """);

        assertEquals(
                "- Enter a title.\n3. Select Add.\n4. Check the list.",
                mapper.toPreview(issue).description()
        );
    }

    @Test
    void acceptsPlainTextDescriptions() {
        JiraRequirementPreview preview = mapper.toPreview(
                ticket("\"  A user can add a task.  \"")
        );

        assertEquals("A user can add a task.", preview.description());
        assertEquals("", preview.acceptanceCriteria());
    }

    @Test
    void leavesMissingOrNullDescriptionsEmpty() {
        JsonNode missingDescription = json.readTree("""
                {
                  "key": "QA-12",
                  "fields": {
                    "summary": "Add a task"
                  }
                }
                """);

        assertEquals(
                "",
                mapper.toPreview(missingDescription).description()
        );

        assertEquals(
                "",
                mapper.toPreview(ticket("null")).description()
        );
    }

    @Test
    void rejectsMissingRequiredTicketFields() {
        JsonNode missingSummary = json.readTree("""
                {
                  "key": "QA-12",
                  "fields": {}
                }
                """);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> mapper.toPreview(missingSummary)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
    }

    @Test
    void rejectsUnsupportedContentInsteadOfSilentlyDroppingIt() {
        JsonNode issue = ticket("""
                {
                  "type": "doc",
                  "version": 1,
                  "content": [
                    {
                      "type": "table",
                      "content": []
                    }
                  ]
                }
                """);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> mapper.toPreview(issue)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertTrue(exception.getReason().contains("unsupported content: table"));
    }

    private JsonNode ticket(String descriptionJson) {
        return json.readTree("""
                {
                  "key": "QA-12",
                  "fields": {
                    "summary": "  Add a task  ",
                    "description": %s
                  }
                }
                """.formatted(descriptionJson));
    }
}
