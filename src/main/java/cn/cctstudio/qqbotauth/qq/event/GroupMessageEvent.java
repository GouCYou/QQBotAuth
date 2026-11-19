package cn.cctstudio.qqbotauth.qq.event;

import java.time.Instant;

public record GroupMessageEvent(
        String eventId,
        String messageId,
        String messageIndex,
        String groupOpenId,
        String memberOpenId,
        String memberRole,
        String content,
        Instant timestamp,
        boolean mentioned
) implements QQEvent {
    public GroupMessageEvent(String eventId, String messageId, String messageIndex, String groupOpenId,
            String memberOpenId, String memberRole, String content, Instant timestamp) {
        this(eventId, messageId, messageIndex, groupOpenId, memberOpenId, memberRole, content, timestamp, true);
    }
}
