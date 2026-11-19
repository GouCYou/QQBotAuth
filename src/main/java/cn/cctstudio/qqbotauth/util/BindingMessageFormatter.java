package cn.cctstudio.qqbotauth.util;

public final class BindingMessageFormatter {
    private BindingMessageFormatter() { }

    public static String render(String message, String group) {
        return message.replace("{group}", group).replace("<group>", group);
    }
}
