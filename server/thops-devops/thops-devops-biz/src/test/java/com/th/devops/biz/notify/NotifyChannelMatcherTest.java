package com.th.devops.biz.notify;

import com.th.devops.api.entity.NotifyChannel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotifyChannelMatcherTest {

    @Test
    void matchesGlobalChannelAnyEvent() {
        assertTrue(NotifyChannelMatcher.matches(channel(null, ""), 3, 1));
    }

    @Test
    void rejectsDifferentEnvironmentType() {
        assertFalse(NotifyChannelMatcher.matches(channel(2, ""), 3, 1));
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

    private NotifyChannel channel(Integer envType, String events) {
        NotifyChannel channel = new NotifyChannel();
        channel.setEnabled(1);
        channel.setEnvType(envType);
        channel.setEvents(events);
        return channel;
    }
}
