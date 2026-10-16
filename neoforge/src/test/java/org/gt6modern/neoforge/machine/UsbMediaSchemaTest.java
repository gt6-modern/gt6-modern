// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
class UsbMediaSchemaTest {
    @Test void modernEnvelopeIsVersionedAndDoesNotInventPayloadInterpretation() {
        CompoundTag tag=new CompoundTag();tag.putInt(UsbMedia.SCHEMA,1);
        tag.putByte(UsbMedia.TIER,(byte)3);CompoundTag opaque=new CompoundTag();
        opaque.putLong("unknown.application.format",Long.MIN_VALUE);tag.put(UsbMedia.DATA,opaque);
        assertTrue(UsbMedia.readable(tag,UsbMedia.Kind.STICK));
        tag.putInt(UsbMedia.SCHEMA,2);assertFalse(UsbMedia.readable(tag,UsbMedia.Kind.STICK));
        tag.remove(UsbMedia.SCHEMA);assertFalse(UsbMedia.readable(tag,UsbMedia.Kind.STICK));
    }
    @Test void allSixteenDriveRecordsUseSourceSuffixesAndExactTypes() {
        CompoundTag root=new CompoundTag(),drive=new CompoundTag();root.putInt(UsbMedia.SCHEMA,1);
        for(int mode=0;mode<16;mode++) {drive.putByte(UsbMedia.TIER+mode,(byte)(mode%5));drive.put(UsbMedia.DATA+mode,new CompoundTag());}
        root.put(UsbMedia.DRIVE,drive);assertTrue(UsbMedia.readable(root,UsbMedia.Kind.DRIVE));
        drive.putInt(UsbMedia.TIER+"7",3);assertFalse(UsbMedia.readable(root,UsbMedia.Kind.DRIVE));
        drive.putByte(UsbMedia.TIER+"7",(byte)3);drive.put(UsbMedia.DATA+"16",new CompoundTag());
        assertFalse(UsbMedia.readable(root,UsbMedia.Kind.DRIVE));
    }
    @Test void unrelatedItemDataIsOpaqueWhileMalformedOwnedDataIsRejectedWithoutMutation() {
        CompoundTag root=new CompoundTag();root.putString("third_party","keep");
        assertTrue(UsbMedia.readable(root,UsbMedia.Kind.STICK));
        root.putInt(UsbMedia.SCHEMA,1);root.putString(UsbMedia.DATA,"malformed");var before=root.copy();
        assertFalse(UsbMedia.readable(root,UsbMedia.Kind.STICK));assertEquals(before,root);
    }
}
