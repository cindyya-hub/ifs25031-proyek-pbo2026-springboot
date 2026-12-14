package org.delcom.ifs25031springbootkantincheck.framework.web;

import tools.jackson.databind.JsonNode;

/**
 * Helper pembacaan body JSON agar semantiknya sama dengan versi Node.js
 * (mis. String(req.body?.x ?? '') dan Number(req.body?.x)).
 */
public final class JsonBody {

    private JsonBody() {
    }

    public static String text(JsonNode body, String field) {
        if (body == null) {
            return "";
        }
        return body.path(field).asText("");
    }

    public static String textOrNull(JsonNode body, String field) {
        if (body == null || body.path(field).isMissingNode()) {
            return null;
        }
        return body.path(field).asText("");
    }

    public static boolean has(JsonNode body, String field) {
        return body != null && !body.path(field).isMissingNode();
    }

    public static boolean isText(JsonNode body, String field) {
        if (body == null) {
            return false;
        }
        JsonNode node = body.path(field);
        return node.isString();
    }

    public static Integer integerOrNull(JsonNode body, String field) {
        if (body == null) {
            return null;
        }
        JsonNode node = body.path(field);
        if (node.isMissingNode()) {
            return null;
        }
        if (node.isNull() || node.isMissingNode()) {
            return 0;
        }
        if (node.isNumber()) {
            return node.asInt();
        }

        String raw = node.asText("").trim();
        if (raw.isEmpty()) {
            return 0;
        }
        try {
            return (int) Math.round(Double.parseDouble(raw));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    public static long longValue(JsonNode body, String field) {
        Integer value = integerOrNull(body, field);
        return value == null ? 0L : value.longValue();
    }
}
