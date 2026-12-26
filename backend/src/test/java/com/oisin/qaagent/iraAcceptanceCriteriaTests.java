package com.oisin.qaagent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class JiraAcceptanceCriteriaTests {

    private final JiraRequirementMapper mapper =
            new JiraRequirementMapper();

    private final JsonMapper jsonMapper =
            JsonMapper.builder().build();

    private JiraRequirementPreview createPreview(String description) {
        JsonNode issue = jsonMapper.valueToTree(Map.of(
                "key", "SCRUM-4",
                "fields", Map.of(
                        "summary", "Add a task",
                        "description", description
                )
        ));

        return mapper.toPreview(issue);
    }

    @Test
    void extractsBulletPointAcceptanceCriteria() {
        String description = """
                A user can add a task.

                Acceptance criteria:
                - A valid title creates a task.
                - An empty title does not create a task.
                """;

        JiraRequirementPreview preview = createPreview(description);

        assertEquals("SCRUM-4", preview.ticketKey());
        assertEquals("Add a task", preview.title());
        assertEquals("A user can add a task.", preview.description());

        assertEquals(
                "- A valid title creates a task.\n"
                + "- An empty title does not create a task.",
                preview.acceptanceCriteria()
        );
    }

    @Test
    void extractsNumberedAcceptanceCriteria() {
        String description = """
                A user can add a task.

                Acceptance criteria:
                1. Enter a valid title.
                2. Select Add.
                """;

        JiraRequirementPreview preview = createPreview(description);

        assertEquals("A user can add a task.", preview.description());

        assertEquals(
                "1. Enter a valid title.\n2. Select Add.",
                preview.acceptanceCriteria()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Acceptance criteria:",
            "Acceptance Criteria",
            "ACCEPTANCE CRITERIA:",
            "acceptance criteria"
    })
    void recognisesDifferentHeadingFormats(String heading) {
        String description =
                "A user can add a task.\n\n"
                + heading
                + "\n- The task is created.";

        JiraRequirementPreview preview = createPreview(description);

        assertEquals("A user can add a task.", preview.description());
        assertEquals("- The task is created.", preview.acceptanceCriteria());
    }

    @Test
    void preservesDescriptionWithoutAcceptanceCriteria() {
        String description = "A user can add a task.";

        JiraRequirementPreview preview = createPreview(description);

        assertEquals(description, preview.description());
        assertEquals("", preview.acceptanceCriteria());
    }

    @Test
    void preservesDescriptionWithEmptyAcceptanceCriteria() {
        String description = """
                A user can add a task.

                Acceptance criteria:
                """.strip();

        JiraRequirementPreview preview = createPreview(description);

        assertEquals(description, preview.description());
        assertEquals("", preview.acceptanceCriteria());
    }

    @Test
    void preservesDescriptionWithAdditionalSections() {
        String description = """
                A user can add a task.

                Acceptance criteria:
                - The task is created.

                Notes:
                This feature requires further review.
                """.strip();

        JiraRequirementPreview preview = createPreview(description);

        assertEquals(description, preview.description());
        assertEquals("", preview.acceptanceCriteria());
    }

    @Test
    void preservesDescriptionWithDuplicateHeadings() {
        String description = """
                A user can add a task.

                Acceptance criteria:
                - The task is created.

                Acceptance criteria:
                - The input is cleared.
                """.strip();

        JiraRequirementPreview preview = createPreview(description);

        assertEquals(description, preview.description());
        assertEquals("", preview.acceptanceCriteria());
    }
}