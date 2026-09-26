// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The 80-species bumblebee catalog: 20 product families x 4 progressive tiers.
 *
 * <p>Behavioral port of {@code gregtech.items.MultiItemBumbles.addItems} (pinned legacy
 * {@code 3703e403}). Note the catalog is 80 species (the gap-plan draft's "89" was a
 * miscount); every species ships in 8 legacy meta variants
 * ({@code speciesId * 10 + {0,1,2,4,5,6,7,9}}).</p>
 */
public final class BumbleSpeciesCatalog {
    private static final List<BumbleSpecies> ALL = List.of(
        // Family 0: Normal (flowers)
        new BumbleSpecies(0, "Wild Bumblebee", ""),
        new BumbleSpecies(10, "Captive Bumblebee", "Is used to enprisonment"),
        new BumbleSpecies(20, "Common Bumblebee", "Works hard for its Family"),
        new BumbleSpecies(30, "Cultivated Bumblebee", "Drinks Wine while watching Oprah"),
        // Family 1: Water
        new BumbleSpecies(100, "Surfing Bumblebee", "Too chill to work regularily"),
        new BumbleSpecies(110, "Swimming Bumblebee", ""),
        new BumbleSpecies(120, "Diving Bumblebee", "Not gonna jump into Green Water"),
        new BumbleSpecies(130, "Subnautic Bumblebee", "Its Wings became Air Tanks"),
        // Family 2: Magic
        new BumbleSpecies(200, "Apprentice Bumblebee", ""),
        new BumbleSpecies(210, "Magician Bumblebee", ""),
        new BumbleSpecies(220, "Wizard Bumblebee", ""),
        new BumbleSpecies(230, "Dumblebee", ""),
        // Family 3: Nether
        new BumbleSpecies(300, "Nether Bumblebee", ""),
        new BumbleSpecies(310, "Hellish Bumblebee", ""),
        new BumbleSpecies(320, "Impish Bumblebee", ""),
        new BumbleSpecies(330, "Demonic Bumblebee", ""),
        // Family 4: End
        new BumbleSpecies(400, "End Bumblebee", "The End is nigh!"),
        new BumbleSpecies(410, "Void Bumblebee", "Voids parts of its work for no reason"),
        new BumbleSpecies(420, "Alienated Bumblebee", "Doesn't feel comfortable with Society"),
        new BumbleSpecies(430, "Nihilistic Bumblebee", "Who cares? Nothing matters."),
        // Family 5: Rock
        new BumbleSpecies(500, "Stoned Bumblebee", "Duuuude"),
        new BumbleSpecies(510, "Rocking Bumblebee", ""),
        new BumbleSpecies(520, "Hard Rock Bumblebee", ""),
        new BumbleSpecies(530, "Bumbelvis", "Has left the Building"),
        // Family 6: Jungle
        new BumbleSpecies(600, "Jungle Bumblebee", ""),
        new BumbleSpecies(610, "Jungle Bumblebee (T2)", ""),
        new BumbleSpecies(620, "Jungle Bumblebee (T3)", ""),
        new BumbleSpecies(630, "Bumblezan", "BuzzIAH!-IAH!"),
        // Family 7: Frozen
        new BumbleSpecies(700, "Frosty Bumblebee", ""),
        new BumbleSpecies(710, "North Pole Bumblebee", ""),
        new BumbleSpecies(720, "Bumble Elf", ""),
        new BumbleSpecies(730, "Bumble Claus", "Ho Ho Ho!"),
        // Family 8: Shroom
        new BumbleSpecies(800, "Bumbleshroom", ""),
        new BumbleSpecies(810, "Bumble Toad", ""),
        new BumbleSpecies(820, "Bumble Bro", "It's a me! Bumblio!"),
        new BumbleSpecies(830, "Bumble Peach", "Is in another Castle!"),
        // Family 9: Sandy
        new BumbleSpecies(900, "Sandy Bumblebee", ""),
        new BumbleSpecies(910, "Sandy Bumblebee (T2)", ""),
        new BumbleSpecies(920, "Sandy Bumblebee (T3)", ""),
        new BumbleSpecies(930, "Bumbobee", "Shop at Sahara!"),
        // Normal + Rocky = Clay
        new BumbleSpecies(10000, "Creative Bumblebee", "Interested in Pottery"),
        new BumbleSpecies(10010, "Builder Bumblebee", "Also known as Bumblebob the Builder"),
        new BumbleSpecies(10020, "Masonic Bumblebee", "Is free to build Brick Walls"),
        new BumbleSpecies(10030, "Illuminumblebee", "Nothing suspicious around here"),
        // Normal + Water = Sticky
        new BumbleSpecies(10100, "Industrial Bumblebee", "Revolutionises Comb Production"),
        new BumbleSpecies(10110, "Overseer Bumblebee", "Effectively orders around the Workforce"),
        new BumbleSpecies(10120, "Bumble Tycoon", "Taking over the Bumblebeesiness"),
        new BumbleSpecies(10130, "Monopolistic Bumblebee", "Owns everything and everyone"),
        // Normal + Sandy = Royal
        new BumbleSpecies(10200, "Bumbleknight", "For the King of Bumble Castle!"),
        new BumbleSpecies(10210, "Colonial Bumblebee", "For the Queen of Bumbleland!"),
        new BumbleSpecies(10220, "Royal Bumblebee", "Member of the Royal Family"),
        new BumbleSpecies(10230, "Bumblemonarch", "Ruling over the Bumblecountry"),
        // Nether + End = Satanic
        new BumbleSpecies(10300, "Bumblegoth", "Hangs around in dark places"),
        new BumbleSpecies(10310, "Occult Bumblebee", "Practices occult Rituals"),
        new BumbleSpecies(10320, "Antichristumblebee", "Screw Bumblebeesus!"),
        new BumbleSpecies(10330, "Satanic Bumblebee", "Heil Bumblesatan!"),
        // Rock + Water = Amnesic / Lubricant
        new BumbleSpecies(10400, "Forgetful Bumblebee", "What was I supposed to do again? It slipped my mind."),
        new BumbleSpecies(10410, "Amnesic Bumblebee", "Who are you? And who am I even?"),
        new BumbleSpecies(10420, "Bumbleheimers", "Could you get me some Honey? Thanks. Could you get me some Honey?"),
        new BumbleSpecies(10430, "Bumble in Black", "You did not see anything unusual. I did not wiggle my Butt."),
        // Jungle + Sandy = Soldier
        new BumbleSpecies(10500, "Private Bumble", "Reporting for Duty!"),
        new BumbleSpecies(10510, "Lt. Bumbleson", "Yes Sir!"),
        new BumbleSpecies(10520, "Colonel Bumble O'Beeill", "Leading the Team"),
        new BumbleSpecies(10530, "General Bumblemond", "In charge of the Bumblyene Mountain Base"),
        // Nether + Military = Pyro
        new BumbleSpecies(20000, "Blazing Bumblebee", ""),
        new BumbleSpecies(20010, "Flaming Bumblebee", ""),
        new BumbleSpecies(20020, "Bumbletrantor", "The Last Stormbumble"),
        new BumbleSpecies(20030, "Pyro Bumble", "Likes Unicorns, Rainbows and Candy"),
        // Frosty + Military = Cryo
        new BumbleSpecies(20100, "Blizzful Bumblebee", ""),
        new BumbleSpecies(20110, "Freezing Bumblebee", ""),
        new BumbleSpecies(20120, "Mr. Bumblefreeze", "Ice to meet you!"),
        new BumbleSpecies(20130, "Cryo Bumble", "Delivered Pizza to I.C.Wiener"),
        // End + Military = Aero
        new BumbleSpecies(20200, "Blitzing Bumblebee", ""),
        new BumbleSpecies(20210, "Storming Bumblebee", ""),
        new BumbleSpecies(20220, "Bumbleaang", "The Last Bumblebender"),
        new BumbleSpecies(20230, "Aero Bumble", "According to the Laws of Fluid Dynamics, this Bumblebee CAN Fly!"),
        // Rocky + Military = Tera
        new BumbleSpecies(20300, "Basalzed Bumblebee", ""),
        new BumbleSpecies(20310, "Quakeing Bumblebee", "With a mighty White Beard!"),
        new BumbleSpecies(20320, "Earth Bound Bumblebee", "PK Bumble!"),
        new BumbleSpecies(20330, "Tera Bumble", "By your Powers combined, I am Captain Bumblebee!"));

    private static final Map<Integer, BumbleSpecies> BY_ID = ALL.stream()
        .collect(Collectors.toUnmodifiableMap(BumbleSpecies::id, Function.identity()));

    private BumbleSpeciesCatalog() {
    }

    /** All 80 species ordered by legacy species id. */
    public static List<BumbleSpecies> all() {
        return ALL;
    }

    public static Optional<BumbleSpecies> byId(int id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static boolean exists(int id) {
        return BY_ID.containsKey(id);
    }

    /** Number of catalog species (80). */
    public static int size() {
        return ALL.size();
    }
}
