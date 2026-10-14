// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class BookshelfRendererContractTest {
    @Test
    void realRendererAndRegisteredStorageDispatchEmitSourceVerticesForAllFourFacings() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
            net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/7000226"));
        var seed = new org.gt6modern.neoforge.machine.CatalogBookshelfRuntime(
            () -> {}, () -> {}, () -> true, (side, stack) -> true, (side, stack) -> true);
        for (int slot=0;slot<28;slot++) assertTrue(seed.itemHandler(null).insertItem(slot,
            new net.minecraft.world.item.ItemStack(slot%2==0 ? net.minecraft.world.item.Items.BOOK
                : net.minecraft.world.item.Items.ENCHANTED_BOOK),false).isEmpty());
        for (var facing : List.of(net.minecraft.core.Direction.NORTH,net.minecraft.core.Direction.EAST,
                net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.WEST)) {
            var state=block.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,facing);
            var host=new org.gt6modern.neoforge.machine.MachineBlockEntity(net.minecraft.core.BlockPos.ZERO,state);
            assertNotNull(host.bookshelf());
            var poses=new com.mojang.blaze3d.vertex.PoseStack();
            var before=new org.joml.Matrix4f(poses.last().pose());
            var empty=new Capture();
            BookshelfRenderer.render(host,poses,empty,0x00f000f0,0x000a000b);
            assertTrue(empty.seen.isEmpty());
            host.bookshelf().loadVisual(seed.saveVisual(registries),registries);
            var capture=new Capture();
            BookshelfRenderer.render(host,poses,capture,0x00f000f0,0x000a000b);
            assertEquals(before,poses.last().pose(),"renderer leaked pose transforms");
            assertEquals(28*3*4,capture.seen.size());
            for(int slot=0;slot<28;slot++) {
                var points=capture.seen.subList(slot*12,(slot+1)*12);
                boolean back=slot>=14;
                int col=slot%7;
                float x0=(back ? 13-2*col : 1+2*col)/16f, x1=x0+2/16f;
                float z0=(back ? 9 : 2)/16f,z1=z0+5/16f;
                float minX=switch(facing){case EAST->1-z1;case SOUTH->1-x1;case WEST->z0;default->x0;};
                float maxX=switch(facing){case EAST->1-z0;case SOUTH->1-x0;case WEST->z1;default->x1;};
                float minZ=switch(facing){case EAST->x0;case SOUTH->1-z1;case WEST->1-x1;default->z0;};
                float maxZ=switch(facing){case EAST->x1;case SOUTH->1-z0;case WEST->1-x0;default->z1;};
                assertEquals(minX,points.stream().mapToDouble(Seen::x).min().orElseThrow(),1e-6);
                assertEquals(maxX,points.stream().mapToDouble(Seen::x).max().orElseThrow(),1e-6);
                assertEquals(minZ,points.stream().mapToDouble(Seen::z).min().orElseThrow(),1e-6);
                assertEquals(maxZ,points.stream().mapToDouble(Seen::z).max().orElseThrow(),1e-6);
                var outward=back ? facing.getOpposite() : facing;
                for(int v=0;v<4;v++) {
                    assertEquals(outward.getStepX(),points.get(v).nx(),1e-6);
                    assertEquals(outward.getStepZ(),points.get(v).nz(),1e-6);
                }
                for(int v=0;v<12;v++) {
                    var point=points.get(v);
                    float expectedU=point.nx() < -0.5f ? point.z() : point.nx() > 0.5f ? 1-point.z()
                        : point.nz() < -0.5f ? 1-point.x() : point.x();
                    assertEquals(expectedU,point.u(),1e-6,"source face UV");
                    assertEquals(1-point.y(),point.v(),1e-6);
                    assertEquals(0x00f000f0,point.light());assertEquals(0x000a000b,point.overlay());
                    assertEquals(0xffffffff,point.argb());
                    String texture="gt6modern:textures/block/legacy/books/"+(slot%2==0?"book_vanilla":"book_enchanted")
                        +(v<4?"_back.png":"_side.png");
                    assertSame(net.minecraft.client.renderer.RenderType.entityCutout(
                        net.minecraft.resources.ResourceLocation.parse(texture)),point.type());
                }
                for(int start=0;start<12;start+=4) {
                    var a=points.get(start);var b=points.get(start+1);var c=points.get(start+2);
                    var ab=new org.joml.Vector3f(b.x()-a.x(),b.y()-a.y(),b.z()-a.z());
                    var ac=new org.joml.Vector3f(c.x()-a.x(),c.y()-a.y(),c.z()-a.z());
                    assertTrue(ab.cross(ac).dot(a.nx(),a.ny(),a.nz())>0,"source face wound inward");
                }
            }
            var dispatched=new Capture();
            var context=new net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context(null,null,null,null,null,null);
            new MassStorageRenderer<org.gt6modern.neoforge.machine.MachineBlockEntity>(context)
                .render(host,0,poses,dispatched,0x00f000f0,0x000a000b);
            assertEquals(capture.seen,dispatched.seen,"registered storage renderer skipped or changed bookshelf draw");
        }
    }

    private record Seen(net.minecraft.client.renderer.RenderType type,float x,float y,float z,float u,float v,
            int argb,int overlay,int light,float nx,float ny,float nz) {}
    private static final class Capture implements net.minecraft.client.renderer.MultiBufferSource,
            com.mojang.blaze3d.vertex.VertexConsumer {
        final java.util.List<Seen> seen=new java.util.ArrayList<>();
        net.minecraft.client.renderer.RenderType type;
        float x,y,z,u,v;int argb,overlay,light;
        @Override public com.mojang.blaze3d.vertex.VertexConsumer getBuffer(net.minecraft.client.renderer.RenderType type){this.type=type;return this;}
        @Override public com.mojang.blaze3d.vertex.VertexConsumer addVertex(float x,float y,float z){this.x=x;this.y=y;this.z=z;return this;}
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setColor(int r,int g,int b,int a){argb=(a<<24)|(r<<16)|(g<<8)|b;return this;}
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv(float u,float v){this.u=u;this.v=v;return this;}
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u,int v){overlay=u|(v<<16);return this;}
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u,int v){light=u|(v<<16);return this;}
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setNormal(float nx,float ny,float nz){seen.add(new Seen(type,x,y,z,u,v,argb,overlay,light,nx,ny,nz));return this;}
    }

    @Test
    void allTwentyEightSlotsHaveSourceBoundsThreeFacesAndNoTopOrBackFace() {
        for (int slot = 0; slot < 28; slot++) {
            var quads = BookshelfRenderer.quads(slot, 1);
            assertEquals(3, quads.size());
            boolean back = slot >= 14;
            int col = slot % 7;
            float x0 = (back ? 13 - 2 * col : 1 + 2 * col) / 16f;
            float y0 = (slot % 14 < 7 ? 9 : 1) / 16f;
            float z0 = (back ? 9 : 2) / 16f;
            var points = quads.stream().flatMap(q -> q.vertices().stream()).toList();
            assertEquals(x0, (float) points.stream().mapToDouble(BookshelfRenderer.Vertex::x).min().orElseThrow());
            assertEquals(x0 + 2/16f, (float) points.stream().mapToDouble(BookshelfRenderer.Vertex::x).max().orElseThrow());
            assertEquals(y0, (float) points.stream().mapToDouble(BookshelfRenderer.Vertex::y).min().orElseThrow());
            assertEquals(y0 + 6/16f, (float) points.stream().mapToDouble(BookshelfRenderer.Vertex::y).max().orElseThrow());
            assertEquals(z0, (float) points.stream().mapToDouble(BookshelfRenderer.Vertex::z).min().orElseThrow());
            assertEquals(z0 + 5/16f, (float) points.stream().mapToDouble(BookshelfRenderer.Vertex::z).max().orElseThrow());
            assertEquals(back ? 1f : -1f, quads.getFirst().nz());
            for (var q : quads) {
                assertEquals(slot, q.slot()); assertEquals(0f, q.ny()); assertEquals(4,q.vertices().size());
                for (var v : q.vertices()) {
                    assertTrue(v.u() >= 0 && v.u() <= 1); assertTrue(v.v() >= 0 && v.v() <= 1);
                }
            }
        }
    }

    @Test
    void blankSlotsDrawNothingAndEverySourceTierUsesItsRealDisplayClass() {
        assertTrue(BookshelfRenderer.quads(0, 0).isEmpty());
        assertEquals("book_vanilla", BookshelfRenderer.textureStem(1));
        assertEquals("book_enchanted", BookshelfRenderer.textureStem(2));
        assertEquals("folder_red", BookshelfRenderer.textureStem(26));
        assertEquals("record", BookshelfRenderer.textureStem(30));
        assertEquals("cobblestone", BookshelfRenderer.textureStem(255));
        assertEquals("minecraft:textures/block/cobblestone.png", BookshelfRenderer.quads(27,255).getFirst().texture().toString());
        for (int tier : List.of(1,2,3,4,5,6,7,8,9,10,11,12,13,18,25,26,27,28,30,34,43,45,48,49,53,54,55,57,58,59,255)) {
            assertEquals(3, BookshelfRenderer.quads(0, tier).size(), "tier " + tier);
        }
    }

    @Test
    void sourceDyesAndExplicitLogoFreeTierTwelveExceptionAreStable() {
        assertEquals(0xff202020, BookshelfRenderer.color(3));
        assertEquals(0xffffffff, BookshelfRenderer.color(4));
        assertEquals(0xffff8000, BookshelfRenderer.color(48));
        assertEquals(0xff800080, BookshelfRenderer.color(49));
        assertEquals("book_colored", BookshelfRenderer.textureStem(12));
        assertEquals(0xff000099, BookshelfRenderer.color(12));
        for (var q : BookshelfRenderer.quads(0,12)) assertFalse(q.texture().toString().contains("book_gt_"));
    }
}
