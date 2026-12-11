package com.th.devops.biz.executor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StepContextTest {

    @Test
    void logMasksSensitiveValues() {
        StepContext context = new StepContext();
        String second = "token" + "-value";
        context.setSensitiveValues(List.of("s3cret", second));

        context.log("password=s3cret token=" + second);

        assertEquals(List.of("password=****** token=******"), context.getLogs());
    }

    @Test
    void logKeepsNormalContent() {
        StepContext context = new StepContext();

        context.log("build success");

        assertTrue(context.getLogs().contains("build success"));
    }
}
