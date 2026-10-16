package org.gt6modern.neoforge.client;

public final class MassStorageDisplayFormat {
    public record Display(String cells, int rgb, int columns, float xStart, float xEnd, float yStart, float yEnd) {}

    /** Actual render consumers retain the catalog identity through classification. */
    public static Display format(org.gt6modern.core.machine.MachineCatalogEntry entry, int whole, int capacity) {
        if (entry == null) throw new IllegalArgumentException("Missing MassStorage identity");
        boolean standard = org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry)
            .filter(org.gt6modern.core.machine.MaterialDrawerMassVariant::standardMassStorage).isPresent();
        int tail = Integer.parseInt(entry.id().path().substring(entry.id().path().lastIndexOf('/') + 1));
        if (!standard && (tail == 6000186 || tail >= 6001 && tail <= 6059)) {
            throw new IllegalArgumentException("Noncanonical Standard MassStorage identity");
        }
        return format(tail, whole, capacity, standard);
    }

    /** Compatibility entry point for the existing display tests and old families. */
    public static Display format(int legacyId, int whole, int capacity) {
        var entry = org.gt6modern.core.machine.MachineCatalog.loadDefault().get(
            org.gt6modern.core.registry.NamespacedId.parse("gt6modern:machine/storage_item/" + legacyId)).orElse(null);
        boolean standard = org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry)
            .filter(org.gt6modern.core.machine.MaterialDrawerMassVariant::standardMassStorage).isPresent();
        return format(legacyId, whole, capacity, standard);
    }

    private static Display format(int legacyId, int whole, int capacity, boolean standard) {
        boolean box = legacyId >= 6993 && legacyId <= 6996;
        boolean barrel = (legacyId >= 6983 && legacyId <= 6992) || (legacyId >= 6997 && legacyId <= 6999);
        boolean logistics = legacyId == 6200187;
        if (!(box || barrel || standard || logistics) || whole < 0 || capacity <= 0) throw new IllegalArgumentException("Invalid MassStorage display input");

        String n = Integer.toString(whole);
        boolean d = whole >= capacity;
        String all;

        if (box) {
            int columns = 4;
            String num = numeric(n, columns);
            all = num;
            return new Display(num, d ? 0xFF0000 : 0xFFFFFF, columns, .25f, .75f, .75f, .875f);
        } else if (barrel) {
            int columns = 4;
            if (d) {
                all = "100%";
                return new Display(all, 0xFF0000, columns, .25f, .75f, .75f, .875f);
            }
            all = numeric(n, columns);
            return new Display(all, 0x202020, columns, .25f, .75f, .75f, .875f);
        } else {
            int columns = 6;
            if (d) {
                all = " 100% ";
                int rgb = standard ? 0xFF0000 : 0xFF0000;
                return new Display(all, rgb, columns, .125f, .875f, .75f, .875f);
            }
            all = numeric(n, columns);
            int rgb = standard ? 0xFFFFFF : 0x00FFFF;
            return new Display(all, rgb, columns, .125f, .875f, .75f, .875f);
        }
    }

    private static String numeric(String n, int columns) {
        if (n.length() > columns) return n.substring(n.length() - columns);
        StringBuilder b = new StringBuilder();
        for (int i = n.length(); i < columns; i++) b.append(' ');
        return b.append(n).toString();
    }
    /**
     * Returns the render-plane depth for the storage front face.
     * {@code true} when a non-opaque front cover is present (icon must clear the cover),
     * {@code false} otherwise (existing opaque base / no cover).
     */
    public static float frontDepth(boolean hasNonOpaqueFrontCover) {
        return hasNonOpaqueFrontCover ? 0.508F : 0.502F;
    }
}
