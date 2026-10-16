// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Map;

/** Narrow addition to the existing generated translation catalog. */
public final class AdvancedButtonTranslations {
    private AdvancedButtonTranslations() {}
    public static void add(Map<String, String> map, String locale) {
        boolean zh = locale.equals("zh_cn");
        map.put("message.gt6modern.advanced_button.status", zh
            ? "%1$s；信号强度：%2$s；时长：%3$s；反向输出：%4$s；反向发光：%5$s；图案：%6$s/%7$s"
            : "%1$s; strength: %2$s; duration: %3$s; inverted output: %4$s; inverted glow: %5$s; design: %6$s/%7$s");
        map.put("message.gt6modern.advanced_button.button", zh ? "按钮模式" : "Button mode");
        map.put("message.gt6modern.advanced_button.switch", zh ? "开关模式" : "Switch mode");
        map.put("message.gt6modern.advanced_button.lamp", zh ? "灯模式" : "Lamp mode");
        map.put("tooltip.gt6modern.advanced_button.tools", zh
            ? "螺丝刀：时长；剪线钳：强度；软锤：反向；活动扳手：模式；凿子：图案。潜行以调整另一设置。"
            : "Screwdriver: duration; cutter: strength; soft hammer: inversion; monkey wrench: mode; chisel: design. Sneak for alternate settings.");
        map.put("tooltip.gt6modern.advanced_button.recovery", zh
            ? "无法读取的原始数据已保留；此按钮停用，拆下后仍保留数据。"
            : "Unreadable original data preserved; this button is inactive and retains its data when removed.");
    }
}
