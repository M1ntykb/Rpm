package org.dromara.rpm.message;

import org.dromara.rpm.config.RpmMessageProperties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmMessageDispatchServiceAnnouncementTest {

    @Test
    void dispatchAnnouncement_shouldInvokeConfiguredChannel() {
        RpmMessageProperties props = new RpmMessageProperties();
        props.getAnnouncement().setChannels(List.of("LOG"));
        RpmMessageChannel logChannel = mock(RpmMessageChannel.class);
        when(logChannel.type()).thenReturn(RpmMessageChannelType.LOG);
        when(logChannel.isAvailable()).thenReturn(true);

        RpmMessageDispatchService service = new RpmMessageDispatchService(props, List.of(logChannel));
        assertTrue(service.isAnnouncementEnabled());

        service.dispatchAnnouncement(List.of(1L), "announce");
        verify(logChannel).send(any(RpmMessageDispatchRequest.class));
    }

    @Test
    void dispatchMilestoneRemind_shouldInvokeConfiguredChannel() {
        RpmMessageProperties props = new RpmMessageProperties();
        props.getMilestoneRemind().setChannels(List.of("LOG"));
        RpmMessageChannel logChannel = mock(RpmMessageChannel.class);
        when(logChannel.type()).thenReturn(RpmMessageChannelType.LOG);
        when(logChannel.isAvailable()).thenReturn(true);

        RpmMessageDispatchService service = new RpmMessageDispatchService(props, List.of(logChannel));
        assertTrue(service.isMilestoneRemindEnabled());

        service.dispatchMilestoneRemind(List.of(9L), "ms remind");
        verify(logChannel).send(any(RpmMessageDispatchRequest.class));
    }
}
