package com.th.devops.biz.notify;

import com.th.devops.api.entity.NotifyChannel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotifyChannelMatcherTest {

    @Test
    void matchesGlobalChannelAnyEvent() {
        assertTrue(NotifyChannelMatcher.matches(channel(null, ""), 3, 1L));
    }

    @Test
    void rejectsDifferentEnvironment() {
        assertFalse(NotifyChannelMatcher.matches(channel(2L, ""), 3, 1L));
    }

    @Test
    void matchesSubscribedEvent() {
        assertTrue(NotifyChannelMatcher.matches(channel(null, "2,3"), 3, null));
    }

    @Test
    void rejectsUnsubscribedEvent() {
        assertFalse(NotifyChannelMatcher.matches(channel(null, "2"), 3, null));
    }

    @Test
    void rejectsDisabledChannel() {
        NotifyChannel channel = channel(null, "");
        channel.setEnabled(0);
        assertFalse(NotifyChannelMatcher.matches(channel, 3, null));
    }

    private NotifyChannel channel(Long envId, String events) {
        NotifyChannel channel = new NotifyChannel();
        channel.setEnabled(1);
        channel.setEnvId(envId);
        channel.setEvents(events);
        return channel;
    }
}
