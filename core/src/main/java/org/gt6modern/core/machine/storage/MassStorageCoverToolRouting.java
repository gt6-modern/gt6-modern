// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;

/**
 * Pure classification of cover tool-routing behavior. No side effects, no registry access.
 */
public final class MassStorageCoverToolRouting {

    private MassStorageCoverToolRouting() {
    }

    public enum Route {
        HOST(0),
        CONTROLLER_SCREWDRIVER(1000),
        CONTROLLER_MAGNIFIER(1),
        BLOCKED(0),
        EMITTER_CUTTER(1000),
        EMITTER_MAGNIFIER(1),
        ITEM_FILTER_SCREWDRIVER(1000),
        ITEM_FILTER_SOFTHAMMER(10000),
        ITEM_FILTER_MAGNIFIER(1),
        SHUTTER_SCREWDRIVER(1000),
        SHUTTER_MAGNIFIER(1),
        PROGRESS_CUTTER(1000),
        PROGRESS_SCREWDRIVER(1000),
        PROGRESS_MAGNIFIER(1);

        private final int workCost;

        Route(int workCost) {
            this.workCost = workCost;
        }

        /** Pure per-use work cost encoded for this route; 0 when the tool is not consumed. */
        public int workCost() {
            return workCost;
        }
    }

    private static final AttachmentId CONDUCTOR_IN =
            AttachmentId.gt6Modern("cover_redstone_conductor_in");
    private static final AttachmentId CONDUCTOR_OUT =
            AttachmentId.gt6Modern("cover_redstone_conductor_out");
    private static final AttachmentId REDSTONE_EMITTER =
            AttachmentId.gt6Modern("redstone_emitter_cover");
    private static final AttachmentId PROGRESS_SCALE =
            AttachmentId.gt6Modern("cover_scale_progress");
    private static final AttachmentId ITEM_FILTER =
            AttachmentId.gt6Modern("item_filter_cover");
    private static final AttachmentId SHUTTER =
            AttachmentId.gt6Modern("shutter_cover");

    public static Route route(AttachmentId coverId, String tool) {
        if (coverId == null) {
            return Route.HOST;
        }
        if (CONDUCTOR_IN.equals(coverId) || CONDUCTOR_OUT.equals(coverId)) {
            return Route.HOST;
        }
        if (REDSTONE_EMITTER.equals(coverId)) {
            if ("cutter".equals(tool)) {
                return Route.EMITTER_CUTTER;
            }
            if ("magnifyingglass".equals(tool)) {
                return Route.EMITTER_MAGNIFIER;
            }
            return Route.HOST;
        }
        if (PROGRESS_SCALE.equals(coverId)) {
            if ("cutter".equals(tool)) {
                return Route.PROGRESS_CUTTER;
            }
            if ("screwdriver".equals(tool)) {
                return Route.PROGRESS_SCREWDRIVER;
            }
            if ("magnifyingglass".equals(tool)) {
                return Route.PROGRESS_MAGNIFIER;
            }
            return Route.HOST;
        }
        return Route.BLOCKED;
    }
    /** Resolved route plus the sides the adapter should target. */
    public record Selection(Route route, AttachmentSide coverSide, AttachmentSide hostSide) {
    }

    public static Selection controllerRoute(AttachmentSide controllerSide,
                                            AttachmentSide originalClickedSide,
                                            AttachmentSide selectedSide,
                                            AttachmentId selectedCoverId,
                                            String tool) {
        boolean pinnedToOwn = originalClickedSide != controllerSide || selectedSide == controllerSide;
        if (pinnedToOwn) {
            return ownRoute(controllerSide, originalClickedSide, tool);
        }
        if (selectedCoverId == null) {
            return new Selection(Route.BLOCKED, selectedSide, originalClickedSide);
        }
        if (CONTROLLER.equals(selectedCoverId)) {
            return ownRoute(selectedSide, originalClickedSide, tool);
        }
        if (ITEM_FILTER.equals(selectedCoverId)) {
            if ("screwdriver".equals(tool)) {
                return new Selection(Route.ITEM_FILTER_SCREWDRIVER, selectedSide, originalClickedSide);
            }
            if ("softhammer".equals(tool)) {
                return new Selection(Route.ITEM_FILTER_SOFTHAMMER, selectedSide, originalClickedSide);
            }
            if ("magnifyingglass".equals(tool)) {
                return new Selection(Route.ITEM_FILTER_MAGNIFIER, selectedSide, originalClickedSide);
            }
            return new Selection(Route.BLOCKED, selectedSide, originalClickedSide);
        }
        if (SHUTTER.equals(selectedCoverId)) {
            if ("screwdriver".equals(tool)) {
                return new Selection(Route.SHUTTER_SCREWDRIVER, selectedSide, originalClickedSide);
            }
            if ("magnifyingglass".equals(tool)) {
                return new Selection(Route.SHUTTER_MAGNIFIER, selectedSide, originalClickedSide);
            }
            return new Selection(Route.BLOCKED, selectedSide, originalClickedSide);
        }
        Route delegated = route(selectedCoverId, tool);
        if (delegated == Route.BLOCKED) {
            return new Selection(Route.BLOCKED, selectedSide, originalClickedSide);
        }
        if (delegated == Route.HOST) {
            AttachmentSide hostSide = CONDUCTOR_IN.equals(selectedCoverId)
                    || CONDUCTOR_OUT.equals(selectedCoverId)
                    ? selectedSide
                    : originalClickedSide;
            return new Selection(Route.HOST, selectedSide, hostSide);
        }
        return new Selection(delegated, selectedSide, originalClickedSide);
    }

    private static Selection ownRoute(AttachmentSide coverSide,
                                      AttachmentSide originalClickedSide,
                                      String tool) {
        if ("screwdriver".equals(tool)) {
            return new Selection(Route.CONTROLLER_SCREWDRIVER, coverSide, originalClickedSide);
        }
        if ("magnifyingglass".equals(tool)) {
            return new Selection(Route.CONTROLLER_MAGNIFIER, coverSide, originalClickedSide);
        }
        return new Selection(Route.BLOCKED, coverSide, originalClickedSide);
    }

    private static final AttachmentId CONTROLLER =
            AttachmentId.gt6Modern("cover_controller");
}
