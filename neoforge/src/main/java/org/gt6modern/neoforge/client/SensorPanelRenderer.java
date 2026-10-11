// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.SensorPanelCodec;

/**
 * Renders the dynamic B04 sensor panel over the existing cover surface.
 *
 * <p>Text only. No custom textures, no global render state. The existing
 * {@link SideAttachmentRenderer} is always invoked first so covers keep
 * rendering exactly as before.</p>
 */
public final class SensorPanelRenderer<T extends BlockEntity>
    implements BlockEntityRenderer<T> {

    private static final float PANEL_OFFSET = 0.506F;
    private static final float PIXEL_SCALE = 1.0F / 128.0F;

    /** Panel pixel-space layout (128 x 128 texture space, origin top-left). */
    private static final float PANEL_WIDTH = 128.0F;
    private static final float DISPLAY_X = 16.0F;
    private static final float DISPLAY_Y = 16.0F;
    private static final float DISPLAY_WIDTH = 96.0F;

    private static final float STEP_LABEL_X = 32.0F;
    private static final float MINUS_X = 80.0F;
    private static final float PLUS_X = 104.0F;
    private static final float ROW_TOP_Y = 56.0F;
    private static final float ROW_MID_Y = 80.0F;
    private static final float ROW_BOT_Y = 104.0F;

    private static final float AVERAGING_X = 16.0F;
    private static final float AVERAGING_Y = 116.0F;
    private static final float AVERAGING_WIDTH = 96.0F;

    private final SideAttachmentRenderer<T> coversRenderer;
    private final Font font;

    public SensorPanelRenderer(BlockEntityRendererProvider.Context context) {
        this.coversRenderer = new SideAttachmentRenderer<>(context);
        this.font = context.getFont();
    }

    @Override
    public void render(
        T blockEntity,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        coversRenderer.render(
            blockEntity,
            partialTick,
            poseStack,
            buffers,
            packedLight,
            packedOverlay
        );
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return;
        }
        SensorPanelCodec.Visual visual = machine.sensorPanelVisual();
        if (visual == null) {
            return;
        }
        MachineCatalogEntry entry = machine.entry();
        poseStack.pushPose();
        transformPanel(poseStack, visual.front());
        renderPanel(poseStack, buffers, visual, entry, packedLight);
        poseStack.popPose();
    }

    private void renderPanel(
        PoseStack poseStack,
        MultiBufferSource buffers,
        SensorPanelCodec.Visual visual,
        MachineCatalogEntry entry,
        int packedLight
    ) {
        String displayText = formatDisplay(visual);
        Optional<String> unit = unitSymbol(entry);
        boolean appendUnit = unit.isPresent() && showsUnit(visual);
        String displayLine = appendUnit ? displayText + " " + unit.get() : displayText;
        drawCenteredLine(
            poseStack,
            buffers,
            displayLine,
            DISPLAY_X,
            DISPLAY_Y,
            DISPLAY_WIDTH,
            packedLight
        );

        boolean hexadecimal = visual.hexadecimal();
        drawStepGlyphs(poseStack, buffers, hexadecimal, packedLight);

        Component averaging = Component.translatable(
            "gui.gt6modern.sensor.averaging",
            visual.averagingLength()
        );
        drawFittedText(
            poseStack,
            buffers,
            averaging,
            AVERAGING_X,
            AVERAGING_Y,
            AVERAGING_WIDTH,
            packedLight
        );
    }

    private void drawStepGlyphs(
        PoseStack poseStack,
        MultiBufferSource buffers,
        boolean hexadecimal,
        int packedLight
    ) {
        float[] rows = {ROW_TOP_Y, ROW_MID_Y, ROW_BOT_Y};
        for (float row : rows) {
            float minusCenter = MINUS_X;
            float plusCenter = PLUS_X;
            drawCenteredGlyph(poseStack, buffers, "-", minusCenter, row, packedLight);
            drawCenteredGlyph(poseStack, buffers, "+", plusCenter, row, packedLight);
        }
        for (int row = 0; row < 3; row++) {
            float y = 56.0F + 24.0F * row;
            String label = row == 0 ? "100" : row == 1 ? "10" : "1";
            drawCenteredGlyph(poseStack, buffers, label, STEP_LABEL_X, y, packedLight);
        }
        if (hexadecimal) {
            drawCenteredGlyph(poseStack, buffers, "H", 20.0F, ROW_BOT_Y, packedLight);
        }
    }

    private void drawCenteredGlyph(
        PoseStack poseStack,
        MultiBufferSource buffers,
        String glyph,
        float centerX,
        float centerY,
        int packedLight
    ) {
        float halfWidth = font.width(glyph) / 2.0F;
        float halfHeight = font.lineHeight / 2.0F;
        drawText(poseStack, buffers, Component.literal(glyph), centerX - halfWidth, centerY - halfHeight, packedLight);
    }

    private void drawCenteredLine(
        PoseStack poseStack,
        MultiBufferSource buffers,
        String text,
        float regionX,
        float regionY,
        float regionWidth,
        int packedLight
    ) {
        float width = font.width(text);
        float x = regionX + Math.max(0.0F, (regionWidth - width) / 2.0F);
        drawText(poseStack, buffers, Component.literal(text), x, regionY, packedLight);
    }

    private void drawFittedText(
        PoseStack poseStack,
        MultiBufferSource buffers,
        Component text,
        float regionX,
        float regionY,
        float regionWidth,
        int packedLight
    ) {
        int width = font.width(text);
        if (width <= 0) {
            return;
        }
        float fit = Math.min(1.0F, regionWidth / (float) width);
        poseStack.pushPose();
        poseStack.translate(regionX, regionY, 0.0F);
        poseStack.scale(fit, fit, 1.0F);
        font.drawInBatch(
            text.getVisualOrderText(),
            0.0F,
            0.0F,
            -1,
            false,
            poseStack.last().pose(),
            buffers,
            Font.DisplayMode.NORMAL,
            0,
            packedLight
        );
        poseStack.popPose();
    }

    private void drawText(
        PoseStack poseStack,
        MultiBufferSource buffers,
        Component text,
        float x,
        float y,
        int packedLight
    ) {
        font.drawInBatch(
            text.getVisualOrderText(),
            x,
            y,
            -1,
            false,
            poseStack.last().pose(),
            buffers,
            Font.DisplayMode.NORMAL,
            0,
            packedLight
        );
    }

    private static void transformPanel(PoseStack poseStack, Direction direction) {
        poseStack.translate(
            0.5D + direction.getStepX() * PANEL_OFFSET,
            0.5D + direction.getStepY() * PANEL_OFFSET,
            0.5D + direction.getStepZ() * PANEL_OFFSET
        );
        switch (direction) {
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case SOUTH -> { }
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
        poseStack.translate(-0.5F, 0.5F, 0.0F);
        poseStack.scale(PIXEL_SCALE, -PIXEL_SCALE, PIXEL_SCALE);
    }

    private static boolean showsUnit(SensorPanelCodec.Visual visual) {
        SensorMode mode = SensorMode.ofLegacyByte(visual.mode());
        return switch (mode) {
            case DISPLAY, GREATER, EQUAL, SMALLER, SCALE -> true;
            case PERCENT, FULL, NOT_FULL -> false;
        };
    }

    /** Pure formatting used by tests and by {@link #renderPanel}. */
    public static String formatDisplay(SensorPanelCodec.Visual visual) {
        SensorMode mode = SensorMode.ofLegacyByte(visual.mode());
        boolean hexadecimal = visual.hexadecimal();
        int displayed = visual.displayed() & 0xFFFF;
        return switch (mode) {
            case FULL -> "=100%";
            case NOT_FULL -> "<100%";
            case DISPLAY, PERCENT -> {
                String body = hexadecimal
                    ? String.format(Locale.ROOT, "H%04X", displayed)
                    : String.format(Locale.ROOT, "%05d", displayed);
                yield mode == SensorMode.PERCENT ? body + "%" : body;
            }
            case GREATER, EQUAL, SMALLER, SCALE -> {
                String prefix = switch (mode) {
                    case GREATER -> ">";
                    case EQUAL -> "=";
                    case SMALLER -> "<";
                    case SCALE -> "~";
                    default -> "?";
                };
                String body = hexadecimal
                    ? String.format(Locale.ROOT, "%04X", displayed)
                    : String.format(Locale.ROOT, "%04d", displayed % 10000);
                yield prefix + body;
            }
        };
    }

    /**
     * Stable compact unit symbol derived from the machine catalog legacy class
     * name. Items/stacks have no legacy class and therefore no unit.
     */
    public static Optional<String> unitSymbol(MachineCatalogEntry entry) {
        if (entry == null) {
            return Optional.empty();
        }
        return unitSymbol(entry.legacyClass());
    }

    /** Testable legacy-class based unit mapping. Unknown classes yield empty. */
    public static Optional<String> unitSymbol(String legacyClass) {
        if (legacyClass == null) {
            return Optional.empty();
        }
        return switch (legacyClass) {
            case "MultiTileEntityThermometer" -> Optional.of("K");
            case "MultiTileEntityFluidometer" -> Optional.of("L");
            case "MultiTileEntityBucketometer" -> Optional.of("m\u00B3");
            case "MultiTileEntityKiloBucketometer" -> Optional.of("dam\u00B3");
            case "MultiTileEntityWeightometerLight" -> Optional.of("g");
            case "MultiTileEntityWeightometerMedium" -> Optional.of("kg");
            case "MultiTileEntityWeightometerHeavy" -> Optional.of("t");
            case "MultiTileEntityWeightometerSuperHeavy" -> Optional.of("kt");
            case "MultiTileEntityChronometer", "MultiTileEntityTPSmeter" -> Optional.of("\u03B8");
            case "MultiTileEntityElectrometer" -> Optional.of("EU");
            case "MultiTileEntityLaserometer" -> Optional.of("LU");
            case "MultiTileEntityTachometer" -> Optional.of("RU");
            case "MultiTileEntityGibblometer", "MultiTileEntityKiloGibblometer" -> Optional.of("G");
            case "MultiTileEntityGeigerCounter" -> Optional.of("N");
            case "MultiTileEntityProgressmeter" -> Optional.of("~");
            case "MultiTileEntityPlayerCounter" -> Optional.of("\u263A");
            case "MultiTileEntityLuminometer" -> Optional.of("\u2600");
            default -> Optional.empty();
        };
    }
}
