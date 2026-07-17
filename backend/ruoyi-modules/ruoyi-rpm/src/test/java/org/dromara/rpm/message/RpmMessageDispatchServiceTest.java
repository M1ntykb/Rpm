package org.dromara.rpm.message;

import org.dromara.rpm.config.RpmMessageProperties;
import org.dromara.rpm.message.impl.RpmWebhookMessageChannel;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmMessageDispatchServiceTest {

    @Test
    void dispatchPeriodRemind_shouldInvokeConfiguredChannel() {
        RpmMessageProperties props = new RpmMessageProperties();
        props.getPeriodRemind().setChannels(List.of("LOG"));
        RpmMessageChannel logChannel = mock(RpmMessageChannel.class);
        when(logChannel.type()).thenReturn(RpmMessageChannelType.LOG);
        when(logChannel.isAvailable()).thenReturn(true);

        RpmMessageDispatchService service = new RpmMessageDispatchService(props, List.of(logChannel));
        assertTrue(service.isPeriodRemindEnabled());

        service.dispatchPeriodRemind(List.of(1L, 2L), "test message");
        verify(logChannel).send(any(RpmMessageDispatchRequest.class));
    }

    @Test
    void listPeriodRemindChannelStatuses_shouldMarkConfiguredAndAvailability() {
        RpmMessageProperties props = new RpmMessageProperties();
        props.getPeriodRemind().setChannels(List.of("SSE", "WEBHOOK"));
        RpmMessageChannel sseChannel = mock(RpmMessageChannel.class);
        when(sseChannel.type()).thenReturn(RpmMessageChannelType.SSE);
        when(sseChannel.isAvailable()).thenReturn(true);
        RpmMessageChannel webhookChannel = mock(RpmMessageChannel.class);
        when(webhookChannel.type()).thenReturn(RpmMessageChannelType.WEBHOOK);
        when(webhookChannel.isAvailable()).thenReturn(false);
        when(webhookChannel.unavailableReason()).thenReturn("Webhook URL 未配置");

        RpmMessageDispatchService service = new RpmMessageDispatchService(props, List.of(sseChannel, webhookChannel));
        var statuses = service.listPeriodRemindChannelStatuses();
        assertEquals(2, statuses.size());
        assertTrue(statuses.stream().anyMatch(v -> "SSE".equals(v.getChannel()) && v.isConfigured() && v.isAvailable()));
        assertTrue(statuses.stream().anyMatch(v ->
            "WEBHOOK".equals(v.getChannel()) && v.isConfigured() && !v.isAvailable()
                && "Webhook URL 未配置".equals(v.getUnavailableReason())));
    }

    @Test
    void dispatchPeriodRemindWithResults_shouldSkipUnavailableWithoutAttempt() {
        RpmMessageProperties props = new RpmMessageProperties();
        props.getPeriodRemind().setChannels(List.of("LOG", "WEBHOOK"));
        RpmMessageChannel logChannel = mock(RpmMessageChannel.class);
        when(logChannel.type()).thenReturn(RpmMessageChannelType.LOG);
        when(logChannel.isAvailable()).thenReturn(true);
        RpmMessageChannel webhookChannel = mock(RpmMessageChannel.class);
        when(webhookChannel.type()).thenReturn(RpmMessageChannelType.WEBHOOK);
        when(webhookChannel.isAvailable()).thenReturn(false);
        when(webhookChannel.unavailableReason()).thenReturn("Webhook 未启用");

        RpmMessageDispatchService service = new RpmMessageDispatchService(props, List.of(logChannel, webhookChannel));
        var results = service.dispatchPeriodRemindWithResults(List.of(1L), "probe");
        assertEquals(2, results.size());
        assertTrue(results.stream().anyMatch(r -> "LOG".equals(r.getChannel()) && r.isAttempted() && r.isSuccess()));
        assertTrue(results.stream().anyMatch(r ->
            "WEBHOOK".equals(r.getChannel()) && !r.isAttempted() && !r.isSuccess()));
        verify(webhookChannel, never()).send(any());
    }

    @Test
    void webhookSignature_shouldBeDeterministic() {
        String sig1 = RpmWebhookMessageChannel.buildSignature("secret-key", "{\"bizType\":\"RPM_PERIOD_REMIND\"}");
        String sig2 = RpmWebhookMessageChannel.buildSignature("secret-key", "{\"bizType\":\"RPM_PERIOD_REMIND\"}");
        assertTrue(sig1.startsWith("sha256="));
        assertEquals(sig1, sig2);
        assertFalse(sig1.equals(RpmWebhookMessageChannel.buildSignature("other", "{\"bizType\":\"RPM_PERIOD_REMIND\"}")));
    }
}
