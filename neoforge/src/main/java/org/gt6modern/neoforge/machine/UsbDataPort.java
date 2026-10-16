// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;
import net.minecraft.nbt.CompoundTag;
/** B04 opaque data boundary. Side selection belongs to the capability context, not the payload.
 * Reads and writes copy data. Null means unavailable; an empty compound is a present empty stick.
 * Consumers own interpretation (autocrafting/printer/replicator are separate B02 work).
 */
public interface UsbDataPort {
    CompoundTag read(int tier);
    boolean write(int tier, CompoundTag data);
}
