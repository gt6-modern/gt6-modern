// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;
import java.util.Map;
public final class UsbSwitchTranslations {
    private UsbSwitchTranslations() { }
    public static void add(Map<String,String> translations,String locale) {
        boolean zh = locale.equals("zh_cn");
        translations.put("gui.gt6modern.usb_switch",zh?"USB 切换器":"USB Switch");
        translations.put("gui.gt6modern.hdd_switch",zh?"硬盘切换器":"HDD Switch");
        translations.put("tooltip.gt6modern.usb_switch",zh?"选择器覆板选择 16 个数据位置之一；手持 USB 存储器点击可复制数据，空白存储器清除数据。":"Selector covers choose one of 16 data positions. Click with a USB stick to copy its data; a blank stick clears it.");
    }
}
