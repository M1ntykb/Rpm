package org.dromara.rpm.service.support;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.common.core.domain.dto.StartProcessDTO;

import java.util.HashMap;
import java.util.Map;

/**
 * Outbox 载荷编解码。使用独立 {@link ObjectMapper}，避免单测依赖 Spring {@code JsonUtils}。
 */
public final class RpmWorkflowOutboxPayloadCodec {

    private static final ObjectMapper MAPPER = new ObjectMapper()
        .findAndRegisterModules()
        .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    private RpmWorkflowOutboxPayloadCodec() {
    }

    public static String encode(StartProcessDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("StartProcessDTO is required");
        }
        try {
            Payload payload = new Payload();
            payload.setBusinessId(dto.getBusinessId());
            payload.setFlowCode(dto.getFlowCode());
            payload.setHandler(dto.getHandler());
            payload.setVariables(dto.getVariables() == null ? Map.of() : new HashMap<>(dto.getVariables()));
            return MAPPER.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("encode outbox payload failed", ex);
        }
    }

    public static StartProcessDTO decode(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("payload json is required");
        }
        try {
            Payload payload = MAPPER.readValue(json, Payload.class);
            StartProcessDTO dto = new StartProcessDTO();
            dto.setBusinessId(payload.getBusinessId());
            dto.setFlowCode(payload.getFlowCode());
            dto.setHandler(payload.getHandler());
            dto.setVariables(payload.getVariables() == null ? new HashMap<>() : new HashMap<>(payload.getVariables()));
            return dto;
        } catch (Exception ex) {
            throw new IllegalStateException("decode outbox payload failed", ex);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Payload {
        private String businessId;
        private String flowCode;
        private String handler;
        private Map<String, Object> variables;

        public String getBusinessId() {
            return businessId;
        }

        public void setBusinessId(String businessId) {
            this.businessId = businessId;
        }

        public String getFlowCode() {
            return flowCode;
        }

        public void setFlowCode(String flowCode) {
            this.flowCode = flowCode;
        }

        public String getHandler() {
            return handler;
        }

        public void setHandler(String handler) {
            this.handler = handler;
        }

        public Map<String, Object> getVariables() {
            return variables;
        }

        public void setVariables(Map<String, Object> variables) {
            this.variables = variables;
        }
    }
}
