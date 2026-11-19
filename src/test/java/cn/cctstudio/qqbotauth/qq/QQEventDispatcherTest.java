package cn.cctstudio.qqbotauth.qq;

import cn.cctstudio.qqbotauth.qq.event.GroupMemberRemoveEvent;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QQEventDispatcherTest {
    @Test
    void unclassifiedFullMentionDoesNotSuppressExplicitBotEvent() {
        QQEventDispatcher dispatcher = new QQEventDispatcher(message -> {});
        var received = new java.util.ArrayList<cn.cctstudio.qqbotauth.qq.event.GroupMessageEvent>();
        dispatcher.register(cn.cctstudio.qqbotauth.qq.event.GroupMessageEvent.class, event -> {
            received.add(event); return java.util.concurrent.CompletableFuture.completedFuture(null);
        });
        JsonObject data = new JsonObject(); data.addProperty("id", "message"); data.addProperty("group_openid", "group");
        data.addProperty("content", "<@bot-id>"); data.addProperty("timestamp", "2026-10-06T10:00:00Z");
        JsonObject author = new JsonObject(); author.addProperty("member_openid", "member");data.add("author", author);
        dispatcher.dispatch("GROUP_MESSAGE_CREATE", "full", data).toCompletableFuture().join();
        dispatcher.dispatch("GROUP_AT_MESSAGE_CREATE", "at", data).toCompletableFuture().join();
        dispatcher.dispatch("GROUP_AT_MESSAGE_CREATE", "at-duplicate", data).toCompletableFuture().join();
        assertEquals(2, received.size());org.junit.jupiter.api.Assertions.assertTrue(received.get(1).mentioned());
    }

    @Test
    void distinguishesBotMentionInFullMessagesBeforeDuplicateAtEvent() {
        QQEventDispatcher dispatcher = new QQEventDispatcher(message -> {});
        var received = new java.util.ArrayList<cn.cctstudio.qqbotauth.qq.event.GroupMessageEvent>();
        dispatcher.register(cn.cctstudio.qqbotauth.qq.event.GroupMessageEvent.class, event -> {
            received.add(event);
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        });
        JsonObject data = new JsonObject();
        data.addProperty("id", "self-message"); data.addProperty("group_openid", "group");
        data.addProperty("content", "<@bot-id>"); data.addProperty("timestamp", "2026-10-06T10:00:00Z");
        JsonObject author = new JsonObject(); author.addProperty("member_openid", "member"); data.add("author", author);
        JsonObject mention = new JsonObject(); mention.addProperty("id", "bot-id"); mention.addProperty("is_you", true);
        com.google.gson.JsonArray mentions = new com.google.gson.JsonArray(); mentions.add(mention); data.add("mentions", mentions);
        dispatcher.dispatch("GROUP_MESSAGE_CREATE", "full", data).toCompletableFuture().join();
        dispatcher.dispatch("GROUP_AT_MESSAGE_CREATE", "at", data).toCompletableFuture().join();
        assertEquals(1, received.size()); org.junit.jupiter.api.Assertions.assertTrue(received.get(0).mentioned());
        data.addProperty("id", "other-message"); mention.addProperty("is_you", false);
        dispatcher.dispatch("GROUP_MESSAGE_CREATE", "other", data).toCompletableFuture().join();
        org.junit.jupiter.api.Assertions.assertFalse(received.get(1).mentioned());
    }

    @Test
    void receivesUnmentionedFullGroupMessagesAndDeduplicatesThem() {
        QQEventDispatcher dispatcher = new QQEventDispatcher(message -> {});
        var messages = new java.util.ArrayList<cn.cctstudio.qqbotauth.qq.event.GroupMessageEvent>();
        dispatcher.register(cn.cctstudio.qqbotauth.qq.event.GroupMessageEvent.class, event -> {
            messages.add(event);
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        });
        JsonObject data = new JsonObject();
        data.addProperty("id", "message");
        data.addProperty("group_openid", "group");
        data.addProperty("content", "ABC234");
        data.addProperty("timestamp", "2026-10-04T10:00:00Z");
        JsonObject author = new JsonObject();
        author.addProperty("member_openid", "member");
        data.add("author", author);
        dispatcher.dispatch("GROUP_MESSAGE_CREATE", "event", data).toCompletableFuture().join();
        dispatcher.dispatch("GROUP_MESSAGE_CREATE", "event", data).toCompletableFuture().join();
        assertEquals(1, messages.size());
        org.junit.jupiter.api.Assertions.assertFalse(messages.get(0).mentioned());
        assertEquals("ABC234", messages.get(0).content());
    }

    @Test
    void parsesOfficialGroupMemberRemovePayload() {
        QQEventDispatcher dispatcher = new QQEventDispatcher(message -> { });
        AtomicReference<GroupMemberRemoveEvent> received = new AtomicReference<>();
        dispatcher.register(GroupMemberRemoveEvent.class, event -> {
            received.set(event);
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        });
        JsonObject data = new JsonObject();
        data.addProperty("timestamp", 1_784_276_759L);
        data.addProperty("group_openid", "group");
        data.addProperty("member_openid", "member");
        data.addProperty("user_openid", "user");

        dispatcher.dispatch("GROUP_MEMBER_REMOVE", "event", data).toCompletableFuture().join();

        assertEquals(new GroupMemberRemoveEvent(
                "event", "group", "member", "user", Instant.ofEpochSecond(1_784_276_759L)), received.get());
    }
}
