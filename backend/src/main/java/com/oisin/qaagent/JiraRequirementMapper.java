package com.oisin.qaagent;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

@Component
public class JiraRequirementMapper {

    public JiraRequirementPreview toPreview(JsonNode issue) {
        if (issue == null || !issue.isObject()) {
            throw invalidResponse();
        }

        String ticketKey = requiredText(issue.path("key"));
        JsonNode fields = issue.path("fields");

        if (!fields.isObject()) {
            throw invalidResponse();
        }

        String title = requiredText(fields.path("summary"));
        String description = readDescription(fields.path("description"));

        return new JiraRequirementPreview(
                ticketKey,
                title,
                description,
                ""
        );
    }

    private String readDescription(JsonNode description) {
        if (description.isMissingNode() || description.isNull()) {
            return "";
        }

        if (description.isTextual()) {
            return description.asString().strip();
        }

        if (!description.isObject()
                || !"doc".equals(description.path("type").asString(""))
                || description.path("version").asInt(0) != 1
                || !description.path("content").isArray()) {
            throw invalidResponse();
        }

        return render(description).strip();
    }

    private String render(JsonNode node) {
        if (!node.isObject()) {
            throw invalidResponse();
        }

        String type = requiredText(node.path("type"));

        return switch (type) {
            case "text" -> {
                if (!node.path("text").isTextual()) {
                    throw invalidResponse();
                }

                yield node.path("text").asString();
            }

            case "hardBreak" -> "\n";

            case "doc", "blockquote", "listItem" -> renderChildren(node);

            case "paragraph", "heading", "codeBlock" ->
                    renderChildren(node) + "\n";

            case "bulletList" -> renderList(node, false);

            case "orderedList" -> renderList(node, true);

            default -> newUnsupportedContent(type);
        };
    }

    private String renderChildren(JsonNode node) {
        JsonNode content = node.path("content");

        if (content.isMissingNode()) {
            return "";
        }

        if (!content.isArray()) {
            throw invalidResponse();
        }

        StringBuilder text = new StringBuilder();

        for (JsonNode child : content) {
            text.append(render(child));
        }

        return text.toString();
    }

    private String renderList(JsonNode node, boolean ordered) {
        JsonNode content = node.path("content");

        if (!content.isArray()) {
            throw invalidResponse();
        }

        int number = node.path("attrs").path("order").asInt(1);
        StringBuilder text = new StringBuilder();

        for (JsonNode item : content) {
            if (!"listItem".equals(item.path("type").asString(""))) {
                throw invalidResponse();
            }

            String prefix = ordered ? number++ + ". " : "- ";
            String itemText = renderChildren(item).strip();
            String indentation = " ".repeat(prefix.length());

            text.append(prefix)
                    .append(itemText.replace("\n", "\n" + indentation))
                    .append("\n");
        }

        return text.toString();
    }

    private String requiredText(JsonNode value) {
        if (!value.isTextual() || value.asString().isBlank()) {
            throw invalidResponse();
        }

        return value.asString().strip();
    }

    private String newUnsupportedContent(String type) {
        throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "The Jira description contains unsupported content: "
                        + type
                        + ". Review the original ticket before importing."
        );
    }

    private ResponseStatusException invalidResponse() {
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Jira returned an invalid ticket response."
        );
    }
}
