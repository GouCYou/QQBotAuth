package cn.cctstudio.qqbotauth.command;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CommandManagerTest {
    @Test
    void parsesBindWithOrWithoutSpace() {
        assertParsed("绑定 ABC123", "绑定", List.of("ABC123"));
        assertParsed("绑定ABC123", "绑定", List.of("ABC123"));
    }

    @Test
    void parsesCompactBindAfterMentionAndSlash() {
        assertEquals(new CommandManager.ParsedCommand("绑定", List.of("ABC123")), CommandManager.parse("<@!bot-id>绑定ABC123", true));
        assertParsed("/绑定ABC123", "绑定", List.of("ABC123"));
    }

    @Test
    void acceptsBareCodesAndTypedBotName() {
        assertParsed("abC234", "绑定", List.of("ABC234"));
        assertParsed("@CCTStudio Bot ABC234", "绑定", List.of("ABC234"));
        assertParsed("@CCTStudio Bot 绑定ABC234", "绑定", List.of("ABC234"));
        assertEquals(new CommandManager.ParsedCommand("绑定", List.of("ABC234")), CommandManager.parse("<@!bot-id> ABC234", true));
    }

    @Test
    void ignoresMentionsOfOtherMembersAndEveryone() {
        for (String raw : List.of("<@other-id>", "<@!other-id>", "@其他玩家", "@全体成员", "<@everyone>", "<@other-id> 帮助", "@全体成员 ABC234", "", "   ", "/"))
            assertNull(CommandManager.parse(raw), raw);
    }

    @Test
    void onlyBotMentionDefaultsToHelp() {
        assertParsed("@CCTStudio Bot", "帮助", List.of());
        assertEquals(new CommandManager.ParsedCommand("帮助", List.of()),CommandManager.parse("<@!bot-id>",true));
        assertEquals(new CommandManager.ParsedCommand("帮助", List.of()),CommandManager.parse("",true));
    }

    @Test
    void ignoresEveryoneEvenWhenEventMarksBotAsMentioned() {
        for (String mention : List.of("@全体成员", "@everyone", "@all", "<@everyone>", "<@!everyone>", "<@all>", "<@!all>", "<@0>")) {
            for (String suffix : List.of("", " ", " 群公告", " 帮助", " ABC234", " 绑定ABC234",
                    "\u2005群公告", "\u00a0帮助", "\u3000ABC234")) {
                assertNull(CommandManager.parse(mention + suffix, true), mention + suffix);
                assertNull(CommandManager.parse(mention + suffix, false), mention + suffix);
            }
        }
    }

    @Test
    void explicitBotCommandsStillWork() {
        for (String name : List.of("帮助", "查询", "解绑")) {
            assertEquals(new CommandManager.ParsedCommand(name, List.of()),
                    CommandManager.parse("<@!bot-id> " + name, true));
            assertParsed(name, name, List.of());
        }
        // Do not mistake IDs or names that merely start with "all" for @everyone.
        assertEquals(new CommandManager.ParsedCommand("帮助", List.of()),
                CommandManager.parse("<@all-bot-id>", true));
        assertEquals(new CommandManager.ParsedCommand("帮助", List.of()),
                CommandManager.parse("@allison", true));
    }

    @Test
    void leavesOtherCommandsUnchanged() {
        assertParsed("查询绑定", "查询绑定", List.of());
        assertParsed("帮助", "帮助", List.of());
    }

    private static void assertParsed(String input, String command, List<String> arguments) {
        CommandManager.ParsedCommand parsed = CommandManager.parse(input);
        assertEquals(command, parsed.name());
        assertEquals(arguments, parsed.arguments());
    }
}
