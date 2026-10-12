// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;

/** Fluid-compatible API over the shared two-medium long-distance topology. */
public final class LongDistanceFluidPipelineNetwork {
    private final LongDistancePipelineNetwork network = new LongDistancePipelineNetwork();

    public void putSegment(Position position, Segment segment) {
        Objects.requireNonNull(segment, "segment");
        network.putSegment(position(position), new LongDistancePipelineNetwork.Segment(
            LongDistancePipelineNetwork.Medium.FLUID, segment.materialKey(), segment.maximumTemperatureK()));
    }

    public void putEndpoint(Position position, Direction facing, boolean stopped) {
        network.putEndpoint(position(position), LongDistancePipelineNetwork.Medium.FLUID,
            LongDistancePipelineNetwork.Direction.valueOf(facing.name()), stopped);
    }

    public void remove(Position position) { network.remove(position(position)); }

    public Optional<Route> route(Position source) {
        return network.route(position(source)).map(route -> new Route(position(route.target()),
            position(route.outputPosition()), Direction.valueOf(route.outputSide().name()),
            route.maximumTemperatureK()));
    }

    /** Inclusive thermal gate; inventory/tank information queries still claim receivers. */
    public Optional<Route> resolve(Position source, long fluidTemperatureK) {
        return route(source).filter(route -> fluidTemperatureK <= route.maximumTemperatureK());
    }

    public void rescan(Position source) { network.rescan(position(source)); }
    public Optional<Position> sender(Position receiver) {
        return network.sender(position(receiver)).map(LongDistanceFluidPipelineNetwork::position);
    }
    public Optional<Position> targetHint(Position source) {
        return network.targetHint(position(source)).map(LongDistanceFluidPipelineNetwork::position);
    }

    private static LongDistancePipelineNetwork.Position position(Position position) {
        Objects.requireNonNull(position, "position");
        return new LongDistancePipelineNetwork.Position(position.x(), position.y(), position.z());
    }

    private static Position position(LongDistancePipelineNetwork.Position position) {
        return new Position(position.x(), position.y(), position.z());
    }

    public record Position(int x, int y, int z) {
        public Position offset(Direction direction) {
            return new Position(x + direction.dx, y + direction.dy, z + direction.dz);
        }
    }

    /** materialKey identifies the exact registered pipe variant, not merely its temperature. */
    public record Segment(String materialKey, long maximumTemperatureK) {
        public Segment { Objects.requireNonNull(materialKey, "materialKey"); }
    }
    public record Route(Position target, Position outputPosition, Direction outputSide,
                        long maximumTemperatureK) {}

    public enum Direction {
        DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1),
        WEST(-1, 0, 0), EAST(1, 0, 0);

        private final int dx;
        private final int dy;
        private final int dz;

        Direction(int dx, int dy, int dz) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
        }

        public Direction opposite() {
            return switch (this) {
                case DOWN -> UP;
                case UP -> DOWN;
                case NORTH -> SOUTH;
                case SOUTH -> NORTH;
                case WEST -> EAST;
                case EAST -> WEST;
            };
        }
    }
}
