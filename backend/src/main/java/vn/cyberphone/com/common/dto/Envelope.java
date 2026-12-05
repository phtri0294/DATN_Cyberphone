package cyberphone.com.common.dto;

import java.util.UUID;
/** Contract for new Sprint2 API responses, never serializes JPA Entities directly. */
public record Envelope<T>(T data,Meta meta) {
    public record Meta(String requestId) {}
    public Envelope(T data){this(data,new Meta(UUID.randomUUID().toString()));}
}
