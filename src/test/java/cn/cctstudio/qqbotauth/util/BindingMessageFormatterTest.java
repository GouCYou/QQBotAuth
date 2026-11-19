package cn.cctstudio.qqbotauth.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class BindingMessageFormatterTest {
    @Test
    void supportsBothDeployedPlaceholderFormats() {
        assertEquals("请加入 QQ 群 640906149 绑定 QQ", BindingMessageFormatter.render(
                "请加入 QQ 群 <group> 绑定 QQ", "640906149"));
        assertEquals("QQ 群 640906149，群号 640906149", BindingMessageFormatter.render(
                "QQ 群 {group}，群号 <group>", "640906149"));
    }
}
