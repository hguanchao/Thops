package com.th.devops.biz.executor;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SshScriptResolverTest {

    @Test
    void resolvesRemotePath() {
        StepContext context = new StepContext();
        context.setScriptMode(1);
        context.setScriptPath("/opt/deploy.sh");
        SshScriptResolver.ResolvedScript script = SshScriptResolver.resolve(context);
        assertEquals(1, script.mode());
        assertEquals("/opt/deploy.sh", script.path());
        assertEquals("bash", script.shell());
    }

    @Test
    void resolvesInlineScript() {
        StepContext context = new StepContext();
        context.setScriptMode(2);
        context.setScript("echo ok");
        SshScriptResolver.ResolvedScript script = SshScriptResolver.resolve(context);
        assertEquals("echo ok", script.script());
    }

    @Test
    void resolvesTaskScriptBeforeDeployParams() {
        StepContext context = new StepContext();
        context.setTaskParams(Map.of("script", "task-script"));
        context.setDeployParams(Map.of("script", "env-script"));
        assertEquals("task-script", SshScriptResolver.resolve(context).script());
    }

    @Test
    void rejectsMissingRemotePath() {
        StepContext context = new StepContext();
        context.setScriptMode(1);
        assertThrows(Exception.class, () -> SshScriptResolver.resolve(context));
    }
}
