package org.gt6modern.core.machine.storage;

import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MassStorageCoverToolRoutingTest {

    private static AttachmentId id(String path) {
        return AttachmentId.gt6Modern(path);
    }

    @Test
    void nullCoverRoutesToHostForAllTools() {
        String[] tools = {"wrench", "cutter", "magnifyingglass", "ducttape", "pincers"};
        for (String tool : tools) {
            assertEquals(MassStorageCoverToolRouting.Route.HOST,
                    MassStorageCoverToolRouting.route(null, tool));
        }
    }

    @Test
    void redstoneConductorsRouteToHostForAllTools() {
        AttachmentId in = id("cover_redstone_conductor_in");
        AttachmentId out = id("cover_redstone_conductor_out");
        String[] tools = {"wrench", "cutter", "magnifyingglass", "ducttape", "pincers"};
        for (String tool : tools) {
            assertEquals(MassStorageCoverToolRouting.Route.HOST,
                    MassStorageCoverToolRouting.route(in, tool));
            assertEquals(MassStorageCoverToolRouting.Route.HOST,
                    MassStorageCoverToolRouting.route(out, tool));
        }
    }

    @Test
    void redstoneEmitterCoverRoutesByTool() {
        AttachmentId emitter = id("redstone_emitter_cover");
        assertEquals(MassStorageCoverToolRouting.Route.EMITTER_CUTTER,
                MassStorageCoverToolRouting.route(emitter, "cutter"));
        assertEquals(MassStorageCoverToolRouting.Route.EMITTER_MAGNIFIER,
                MassStorageCoverToolRouting.route(emitter, "magnifyingglass"));
        String[] hostTools = {"wrench", "screwdriver", "ducttape"};
        for (String tool : hostTools) {
            assertEquals(MassStorageCoverToolRouting.Route.HOST,
                    MassStorageCoverToolRouting.route(emitter, tool));
        }
    }

    @Test
    void unknownCoversAreBlockedForAllTools() {
        AttachmentId[] covers = {
                id("shutter_cover"),
                id("item_filter_cover"),
                id("cover_controller"),
                id("cover_unknown")
        };
        String[] tools = {"wrench", "cutter", "magnifyingglass", "ducttape", "pincers"};
        for (AttachmentId cover : covers) {
            for (String tool : tools) {
                assertEquals(MassStorageCoverToolRouting.Route.BLOCKED,
                        MassStorageCoverToolRouting.route(cover, tool));
            }
        }
    }

    @Test
    void itemFilterOwnActionsCostAndHostSide() {
        AttachmentId filter = id("item_filter_cover");
        MassStorageCoverToolRouting.Selection screw =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.NORTH, AttachmentSide.NORTH, AttachmentSide.EAST,
                        filter, "screwdriver");
        assertEquals(MassStorageCoverToolRouting.Route.ITEM_FILTER_SCREWDRIVER, screw.route());
        assertEquals(1000, screw.route().workCost());
        assertEquals(AttachmentSide.EAST, screw.coverSide());
        assertEquals(AttachmentSide.NORTH, screw.hostSide());

        MassStorageCoverToolRouting.Selection soft =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.NORTH, AttachmentSide.NORTH, AttachmentSide.EAST,
                        filter, "softhammer");
        assertEquals(MassStorageCoverToolRouting.Route.ITEM_FILTER_SOFTHAMMER, soft.route());
        assertEquals(10000, soft.route().workCost());
        assertEquals(AttachmentSide.EAST, soft.coverSide());
        assertEquals(AttachmentSide.NORTH, soft.hostSide());

        MassStorageCoverToolRouting.Selection mag =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.NORTH, AttachmentSide.NORTH, AttachmentSide.EAST,
                        filter, "magnifyingglass");
        assertEquals(MassStorageCoverToolRouting.Route.ITEM_FILTER_MAGNIFIER, mag.route());
        assertEquals(1, mag.route().workCost());
        assertEquals(AttachmentSide.EAST, mag.coverSide());
        assertEquals(AttachmentSide.NORTH, mag.hostSide());
    }

    @Test
    void shutterOwnActionsCostAndHostSide() {
        AttachmentId shutter = id("shutter_cover");
        MassStorageCoverToolRouting.Selection screw =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.SOUTH, AttachmentSide.SOUTH, AttachmentSide.WEST,
                        shutter, "screwdriver");
        assertEquals(MassStorageCoverToolRouting.Route.SHUTTER_SCREWDRIVER, screw.route());
        assertEquals(1000, screw.route().workCost());
        assertEquals(AttachmentSide.WEST, screw.coverSide());
        assertEquals(AttachmentSide.SOUTH, screw.hostSide());

        MassStorageCoverToolRouting.Selection mag =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.SOUTH, AttachmentSide.SOUTH, AttachmentSide.WEST,
                        shutter, "magnifyingglass");
        assertEquals(MassStorageCoverToolRouting.Route.SHUTTER_MAGNIFIER, mag.route());
        assertEquals(1, mag.route().workCost());
        assertEquals(AttachmentSide.WEST, mag.coverSide());
        assertEquals(AttachmentSide.SOUTH, mag.hostSide());
    }

    @Test
    void filterAndShutterUnsupportedToolsAreBlocked() {
        String[] tools = {"wrench", "cutter", "monkeywrench", "pincers", "knife",
                "ducttape", "unknown", null};
        for (AttachmentId cover : new AttachmentId[]{
                id("item_filter_cover"), id("shutter_cover")}) {
            for (String tool : tools) {
                MassStorageCoverToolRouting.Selection s =
                        MassStorageCoverToolRouting.controllerRoute(
                                AttachmentSide.DOWN, AttachmentSide.DOWN, AttachmentSide.EAST,
                                cover, tool);
                assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, s.route());
                assertEquals(0, s.route().workCost());
                assertEquals(AttachmentSide.EAST, s.coverSide());
                assertEquals(AttachmentSide.DOWN, s.hostSide());
            }
        }
    }

    @Test
    void shutterSofthammerIsBlocked() {
        MassStorageCoverToolRouting.Selection s =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.DOWN, AttachmentSide.DOWN, AttachmentSide.EAST,
                        id("shutter_cover"), "softhammer");
        assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, s.route());
        assertEquals(0, s.route().workCost());
        assertEquals(AttachmentSide.EAST, s.coverSide());
        assertEquals(AttachmentSide.DOWN, s.hostSide());
    }

    @Test
    void directFilterAndShutterRoutesAreBlocked() {
        for (AttachmentId cover : new AttachmentId[]{
                id("item_filter_cover"), id("shutter_cover")}) {
            for (String tool : new String[]{"screwdriver", "softhammer", "magnifyingglass"}) {
                assertEquals(MassStorageCoverToolRouting.Route.BLOCKED,
                        MassStorageCoverToolRouting.route(cover, tool));
            }
        }
    }

    @Test
    void ownCenterGuardWinsForFilterAndShutter() {
        for (AttachmentId cover : new AttachmentId[]{
                id("item_filter_cover"), id("shutter_cover")}) {
            MassStorageCoverToolRouting.Selection screw =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.UP,
                            cover, "screwdriver");
            assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_SCREWDRIVER, screw.route());
            assertEquals(AttachmentSide.UP, screw.coverSide());
            assertEquals(AttachmentSide.UP, screw.hostSide());

            MassStorageCoverToolRouting.Selection mag =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.UP,
                            cover, "magnifyingglass");
            assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_MAGNIFIER, mag.route());
            assertEquals(AttachmentSide.UP, mag.coverSide());
            assertEquals(AttachmentSide.UP, mag.hostSide());

            MassStorageCoverToolRouting.Selection soft =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.UP,
                            cover, "softhammer");
            assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, soft.route());
            assertEquals(AttachmentSide.UP, soft.coverSide());
            assertEquals(AttachmentSide.UP, soft.hostSide());
        }
    }

    @Test
    void originalClickedSideMismatchWinsForFilterAndShutter() {
        for (AttachmentId cover : new AttachmentId[]{
                id("item_filter_cover"), id("shutter_cover")}) {
            MassStorageCoverToolRouting.Selection screw =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.DOWN, AttachmentSide.UP, AttachmentSide.EAST,
                            cover, "screwdriver");
            assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_SCREWDRIVER, screw.route());
            assertEquals(AttachmentSide.DOWN, screw.coverSide());
            assertEquals(AttachmentSide.UP, screw.hostSide());

            MassStorageCoverToolRouting.Selection mag =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.DOWN, AttachmentSide.UP, AttachmentSide.WEST,
                            cover, "magnifyingglass");
            assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_MAGNIFIER, mag.route());
            assertEquals(AttachmentSide.DOWN, mag.coverSide());
            assertEquals(AttachmentSide.UP, mag.hostSide());

            MassStorageCoverToolRouting.Selection soft =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.DOWN, AttachmentSide.UP, AttachmentSide.NORTH,
                            cover, "softhammer");
            assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, soft.route());
            assertEquals(AttachmentSide.DOWN, soft.coverSide());
            assertEquals(AttachmentSide.UP, soft.hostSide());
        }
    }

    @Test
    void progressScaleCoverRoutesByTool() {
        AttachmentId progress = id("cover_scale_progress");
        assertEquals(MassStorageCoverToolRouting.Route.PROGRESS_CUTTER,
                MassStorageCoverToolRouting.route(progress, "cutter"));
        assertEquals(MassStorageCoverToolRouting.Route.PROGRESS_SCREWDRIVER,
                MassStorageCoverToolRouting.route(progress, "screwdriver"));
        assertEquals(MassStorageCoverToolRouting.Route.PROGRESS_MAGNIFIER,
                MassStorageCoverToolRouting.route(progress, "magnifyingglass"));
        String[] hostTools = {"wrench", "ducttape", "pincers"};
        for (String tool : hostTools) {
            assertEquals(MassStorageCoverToolRouting.Route.HOST,
                    MassStorageCoverToolRouting.route(progress, tool));
        }
    }

    @Test
    void progressScaleAndEmitterRoutesEncodeWorkCosts() {
        assertEquals(1000, MassStorageCoverToolRouting.Route.PROGRESS_CUTTER.workCost());
        assertEquals(1000, MassStorageCoverToolRouting.Route.PROGRESS_SCREWDRIVER.workCost());
        assertEquals(1, MassStorageCoverToolRouting.Route.PROGRESS_MAGNIFIER.workCost());
        assertEquals(1000, MassStorageCoverToolRouting.Route.EMITTER_CUTTER.workCost());
        assertEquals(1, MassStorageCoverToolRouting.Route.EMITTER_MAGNIFIER.workCost());
    }

    @Test
    void hostAndBlockedRoutesConsumeNoWork() {
        assertEquals(0, MassStorageCoverToolRouting.Route.HOST.workCost());
        assertEquals(0, MassStorageCoverToolRouting.Route.BLOCKED.workCost());
    }
    @Test
    void controllerRouteValuesEncodeWorkCosts() {
        assertEquals(1000, MassStorageCoverToolRouting.Route.CONTROLLER_SCREWDRIVER.workCost());
        assertEquals(1, MassStorageCoverToolRouting.Route.CONTROLLER_MAGNIFIER.workCost());
        assertEquals(0, MassStorageCoverToolRouting.Route.BLOCKED.workCost());
    }

    @Test
    void ownControllerFromEverySideHandlesScrewdriverAndMagnifier() {
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            MassStorageCoverToolRouting.Selection screw =
                    MassStorageCoverToolRouting.controllerRoute(
                            side, side, side, id("cover_controller"), "screwdriver");
            assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_SCREWDRIVER, screw.route());
            assertEquals(side, screw.coverSide());
            assertEquals(side, screw.hostSide());
            MassStorageCoverToolRouting.Selection mag =
                    MassStorageCoverToolRouting.controllerRoute(
                            side, side, side, null, "magnifyingglass");
            assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_MAGNIFIER, mag.route());
            assertEquals(side, mag.coverSide());
            assertEquals(side, mag.hostSide());
        }
    }

    @Test
    void ownControllerPinnedWhenOriginalClickedSideDiffers() {
        for (AttachmentSide controller : AttachmentSide.stableOrder()) {
            for (AttachmentSide clicked : AttachmentSide.stableOrder()) {
                if (clicked == controller) {
                    continue;
                }
                MassStorageCoverToolRouting.Selection s =
                        MassStorageCoverToolRouting.controllerRoute(
                                controller, clicked, controller, id("cover_controller"), "screwdriver");
                assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_SCREWDRIVER, s.route());
                assertEquals(controller, s.coverSide());
                assertEquals(clicked, s.hostSide());
            }
        }
    }

    @Test
    void ownControllerOtherToolsAreBlocked() {
        for (String tool : new String[]{"wrench", "cutter", "ducttape", "pincers"}) {
            MassStorageCoverToolRouting.Selection s =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.UP, null, tool);
            assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, s.route());
            assertEquals(AttachmentSide.UP, s.coverSide());
            assertEquals(AttachmentSide.UP, s.hostSide());
        }
    }

    @Test
    void selectedSideEqualToControllerPinsToOwnController() {
        MassStorageCoverToolRouting.Selection s =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.UP,
                        id("cover_scale_progress"), "magnifyingglass");
        assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_MAGNIFIER, s.route());
        assertEquals(AttachmentSide.UP, s.coverSide());
        assertEquals(AttachmentSide.UP, s.hostSide());
    }

    @Test
    void nullSelectedCoverIsBlockedNeverHost() {
        for (String tool : new String[]{"wrench", "cutter", "magnifyingglass", "ducttape", "pincers", "screwdriver"}) {
            MassStorageCoverToolRouting.Selection s =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.DOWN, AttachmentSide.DOWN, AttachmentSide.NORTH, null, tool);
            assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, s.route());
            assertEquals(AttachmentSide.NORTH, s.coverSide());
            assertEquals(AttachmentSide.DOWN, s.hostSide());
        }
    }

    @Test
    void selectedControllerNoRecursion() {
        for (AttachmentSide controller : AttachmentSide.stableOrder()) {
            for (AttachmentSide target : AttachmentSide.stableOrder()) {
                if (target == controller) {
                    continue;
                }

                MassStorageCoverToolRouting.Selection magnifier =
                        MassStorageCoverToolRouting.controllerRoute(
                                controller, controller, target,
                                id("cover_controller"), "magnifyingglass");
                assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_MAGNIFIER, magnifier.route());
                assertEquals(1, magnifier.route().workCost());
                assertEquals(target, magnifier.coverSide());
                assertEquals(controller, magnifier.hostSide());

                MassStorageCoverToolRouting.Selection screwdriver =
                        MassStorageCoverToolRouting.controllerRoute(
                                controller, controller, target,
                                id("cover_controller"), "screwdriver");
                assertEquals(MassStorageCoverToolRouting.Route.CONTROLLER_SCREWDRIVER, screwdriver.route());
                assertEquals(1000, screwdriver.route().workCost());
                assertEquals(target, screwdriver.coverSide());
                assertEquals(controller, screwdriver.hostSide());

                MassStorageCoverToolRouting.Selection softHammer =
                        MassStorageCoverToolRouting.controllerRoute(
                                controller, controller, target,
                                id("cover_controller"), "softhammer");
                assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, softHammer.route());
                assertEquals(0, softHammer.route().workCost());
                assertEquals(target, softHammer.coverSide());
                assertEquals(controller, softHammer.hostSide());
            }
        }
    }

    @Test
    void selectedEmitterOwnActionsCostAndHostSide() {
        AttachmentId emitter = id("redstone_emitter_cover");
        MassStorageCoverToolRouting.Selection cutter =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.SOUTH, AttachmentSide.SOUTH, AttachmentSide.WEST,
                        emitter, "cutter");
        assertEquals(MassStorageCoverToolRouting.Route.EMITTER_CUTTER, cutter.route());
        assertEquals(1000, cutter.route().workCost());
        assertEquals(AttachmentSide.WEST, cutter.coverSide());
        assertEquals(AttachmentSide.SOUTH, cutter.hostSide());

        MassStorageCoverToolRouting.Selection mag =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.SOUTH, AttachmentSide.SOUTH, AttachmentSide.WEST,
                        emitter, "magnifyingglass");
        assertEquals(MassStorageCoverToolRouting.Route.EMITTER_MAGNIFIER, mag.route());
        assertEquals(1, mag.route().workCost());
        assertEquals(AttachmentSide.WEST, mag.coverSide());
        assertEquals(AttachmentSide.SOUTH, mag.hostSide());
    }

    @Test
    void selectedProgressOwnActionsCostAndHostSide() {
        AttachmentId progress = id("cover_scale_progress");
        MassStorageCoverToolRouting.Selection cutter =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.DOWN,
                        progress, "cutter");
        assertEquals(MassStorageCoverToolRouting.Route.PROGRESS_CUTTER, cutter.route());
        assertEquals(1000, cutter.route().workCost());
        assertEquals(AttachmentSide.DOWN, cutter.coverSide());
        assertEquals(AttachmentSide.UP, cutter.hostSide());

        MassStorageCoverToolRouting.Selection screw =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.DOWN,
                        progress, "screwdriver");
        assertEquals(MassStorageCoverToolRouting.Route.PROGRESS_SCREWDRIVER, screw.route());
        assertEquals(1000, screw.route().workCost());

        MassStorageCoverToolRouting.Selection mag =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.UP, AttachmentSide.UP, AttachmentSide.DOWN,
                        progress, "magnifyingglass");
        assertEquals(MassStorageCoverToolRouting.Route.PROGRESS_MAGNIFIER, mag.route());
        assertEquals(1, mag.route().workCost());
        assertEquals(AttachmentSide.UP, mag.hostSide());
    }

    @Test
    void selectedConductorHostIsSelectedSide() {
        for (AttachmentId conductor : new AttachmentId[]{
                id("cover_redstone_conductor_in"), id("cover_redstone_conductor_out")}) {
            MassStorageCoverToolRouting.Selection s =
                    MassStorageCoverToolRouting.controllerRoute(
                            AttachmentSide.NORTH, AttachmentSide.NORTH, AttachmentSide.EAST,
                            conductor, "wrench");
            assertEquals(MassStorageCoverToolRouting.Route.HOST, s.route());
            assertEquals(AttachmentSide.EAST, s.coverSide());
            assertEquals(AttachmentSide.EAST, s.hostSide());
        }
    }

    @Test
    void selectedUnknownTargetsStayBlocked() {
        for (AttachmentId cover : new AttachmentId[]{
                id("cover_unknown"), id("fluid_filter_cover"), id("cover_selector_manual")}) {
            for (String tool : new String[]{"wrench", "cutter", "magnifyingglass", "ducttape", "pincers", "screwdriver", "softhammer"}) {
                MassStorageCoverToolRouting.Selection s =
                        MassStorageCoverToolRouting.controllerRoute(
                                AttachmentSide.DOWN, AttachmentSide.DOWN, AttachmentSide.WEST,
                                cover, tool);
                assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, s.route());
                assertEquals(AttachmentSide.WEST, s.coverSide());
                assertEquals(AttachmentSide.DOWN, s.hostSide());
            }
        }
    }

    @Test
    void delegatedHostToolFallsBackWithOriginalClickedSide() {
        AttachmentId emitter = id("redstone_emitter_cover");
        MassStorageCoverToolRouting.Selection s =
                MassStorageCoverToolRouting.controllerRoute(
                        AttachmentSide.DOWN, AttachmentSide.DOWN, AttachmentSide.EAST,
                        emitter, "wrench");
        assertEquals(MassStorageCoverToolRouting.Route.HOST, s.route());
        assertEquals(AttachmentSide.EAST, s.coverSide());
        assertEquals(AttachmentSide.DOWN, s.hostSide());
    }

    @Test
    void originalClickedSideMismatchWithNonControllerSelectedPinsOwnNotDelegated() {
        var s = MassStorageCoverToolRouting.controllerRoute(AttachmentSide.DOWN, AttachmentSide.UP, AttachmentSide.EAST, id("redstone_emitter_cover"), "cutter");
        assertEquals(MassStorageCoverToolRouting.Route.BLOCKED, s.route());
        assertEquals(AttachmentSide.DOWN, s.coverSide());
        assertEquals(AttachmentSide.UP, s.hostSide());
    }
}
