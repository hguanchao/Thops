package com.th.devops.biz.util;

import com.th.common.core.utils.JsonUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;


import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class JsonSchemaValidatorTest {

    @BeforeAll
    static void initJson() {
        new JsonUtil(JsonMapper.builder().build());
    }


    private static final String SCHEMA = """
            {"type":"object","required":["url"],"properties":{
              "url":{"type":"string"},
              "expectStatus":{"type":"integer","minimum":100,"maximum":599}
            }}
            """;

    @Test
    void validParams() {
        assertNull(JsonSchemaValidator.validate(Map.of("url", "/health", "expectStatus", 200), SCHEMA));
    }

    @Test
    void missingRequired() {
        assertNotNull(JsonSchemaValidator.validate(Map.of(), SCHEMA));
    }

    @Test
    void typeMismatch() {
        assertNotNull(JsonSchemaValidator.validate(Map.of("url", 1), SCHEMA));
    }

    @Test
    void belowMinimum() {
        assertNotNull(JsonSchemaValidator.validate(Map.of("url", "/health", "expectStatus", 99), SCHEMA));
    }
}
