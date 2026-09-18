// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Complete original translations for the fixed canned-name literals in
 * gregtech/loaders/c/Loader_Recipes_Food.java and Loader_Recipes_Crops.java,
 * pinned at 3703e40308c8c030763fd6297dea8b210d2a77b1.
 * English spelling is preserved verbatim; these are presentation keys only.
 */
public final class FoodCannedNameTranslations {
    private static final List<Name> NAMES = List.of(
        new Name("Canned Acorns", "罐装橡子"),
        new Name("Canned Acresias", "罐装阿克雷西亚果"),
        new Name("Canned Allspice", "罐装多香果"),
        new Name("Canned Almonds", "罐装杏仁"),
        new Name("Canned Ananas", "罐装菠萝"),
        new Name("Canned Apples", "罐装苹果"),
        new Name("Canned Apricots", "罐装杏"),
        new Name("Canned Avocados", "罐装牛油果"),
        new Name("Canned Bacon", "罐装培根"),
        new Name("Canned Bananas", "罐装香蕉"),
        new Name("Canned Beechnuts", "罐装山毛榉坚果"),
        new Name("Canned Beef", "罐装牛肉"),
        new Name("Canned Beets", "罐装甜菜"),
        new Name("Canned Berries", "罐装浆果"),
        new Name("Canned Black Cherries", "罐装黑樱桃"),
        new Name("Canned Black Currants", "罐装黑醋栗"),
        new Name("Canned Blackberries", "罐装黑莓"),
        new Name("Canned Blackthorn", "罐装黑刺李"),
        new Name("Canned Blueberries", "罐装蓝莓"),
        new Name("Canned Brazilnuts", "罐装巴西坚果"),
        new Name("Canned Buddha Hands", "罐装佛手柑"),
        new Name("Canned Butternuts", "罐装灰胡桃"),
        new Name("Canned Cactusfruits", "罐装仙人掌果"),
        new Name("Canned Candleberries", "罐装蜡杨梅"),
        new Name("Canned Candlenuts", "罐装石栗"),
        new Name("Canned Carrots", "罐装胡萝卜"),
        new Name("Canned Cashews", "罐装腰果"),
        new Name("Canned Cherries", "罐装樱桃"),
        new Name("Canned Cherry Plums", "罐装樱桃李"),
        new Name("Canned Chestnuts", "罐装栗子"),
        new Name("Canned Chicken", "罐装鸡肉"),
        new Name("Canned Chilipeppers", "罐装辣椒"),
        new Name("Canned Citrons", "罐装香橼"),
        new Name("Canned Cloves", "罐装丁香"),
        new Name("Canned Coconuts", "罐装椰子"),
        new Name("Canned Corn", "罐装玉米"),
        new Name("Canned Crab", "罐装蟹肉"),
        new Name("Canned Crabapples", "罐装海棠果"),
        new Name("Canned Cranberries", "罐装蔓越莓"),
        new Name("Canned Cucumbers", "罐装黄瓜"),
        new Name("Canned Currants", "罐装醋栗"),
        new Name("Canned Dark Fruits", "罐装暗黑果"),
        new Name("Canned Dark Red Apples", "罐装深红苹果"),
        new Name("Canned Dates", "罐装椰枣"),
        new Name("Canned Devilish Maize", "罐装恶魔玉米"),
        new Name("Canned Dog", "罐装狗肉"),
        new Name("Canned Dragonfruits", "罐装火龙果"),
        new Name("Canned Elderberries", "罐装接骨木莓"),
        new Name("Canned Emerald Green", "罐装翡翠绿"),
        new Name("Canned Figs", "罐装无花果"),
        new Name("Canned Finger Limes", "罐装指橙"),
        new Name("Canned Fish", "罐装鱼肉"),
        new Name("Canned Gingkonuts", "罐装白果"),
        new Name("Canned Gooseberries", "罐装鹅莓"),
        new Name("Canned Grapefruits", "罐装葡萄柚"),
        new Name("Canned Grapes", "罐装葡萄"),
        new Name("Canned Green Apples", "罐装青苹果"),
        new Name("Canned Ham", "罐装火腿"),
        new Name("Canned Hazelnuts", "罐装榛子"),
        new Name("Canned Heartberries", "罐装心莓"),
        new Name("Canned Hellderberries", "罐装地狱接骨木莓"),
        new Name("Canned Horse", "罐装马肉"),
        new Name("Canned Hydra", "罐装九头蛇肉"),
        new Name("Canned Junipers", "罐装杜松子"),
        new Name("Canned Key Limes", "罐装墨西哥青柠"),
        new Name("Canned Kiwis", "罐装猕猴桃"),
        new Name("Canned Kumquats", "罐装金橘"),
        new Name("Canned Lemons", "罐装柠檬"),
        new Name("Canned Limes", "罐装青柠"),
        new Name("Canned Manderines", "罐装柑橘"),
        new Name("Canned Mangos", "罐装芒果"),
        new Name("Canned Meat", "罐装肉"),
        new Name("Canned Melons", "罐装甜瓜"),
        new Name("Canned Mutton", "罐装羊肉"),
        new Name("Canned Nectarines", "罐装油桃"),
        new Name("Canned Nutmegs", "罐装肉豆蔻"),
        new Name("Canned Olives", "罐装橄榄"),
        new Name("Canned Onions", "罐装洋葱"),
        new Name("Canned Oranges", "罐装橙子"),
        new Name("Canned Osange Oranges", "罐装桑橙"),
        new Name("Canned Ostrich", "罐装鸵鸟肉"),
        new Name("Canned Papayas", "罐装木瓜"),
        new Name("Canned Peaches", "罐装桃"),
        new Name("Canned Peanuts", "罐装花生"),
        new Name("Canned Pears", "罐装梨"),
        new Name("Canned Pecannuts", "罐装碧根果"),
        new Name("Canned Persimmons", "罐装柿子"),
        new Name("Canned Pickles", "罐装酸黄瓜"),
        new Name("Canned Pistachios", "罐装开心果"),
        new Name("Canned Plantains", "罐装大蕉"),
        new Name("Canned Plums", "罐装李子"),
        new Name("Canned Pomegranates", "罐装石榴"),
        new Name("Canned Pomelos", "罐装柚子"),
        new Name("Canned Pork", "罐装猪肉"),
        new Name("Canned Potatoes", "罐装土豆"),
        new Name("Canned Prickly Pairs", "罐装刺梨仙人掌果"),
        new Name("Canned Pumpkin", "罐装南瓜"),
        new Name("Canned Rabbit", "罐装兔肉"),
        new Name("Canned Raspberries", "罐装树莓"),
        new Name("Canned Rat", "罐装鼠肉"),
        new Name("Canned Red Apples", "罐装红苹果"),
        new Name("Canned Red Currants", "罐装红醋栗"),
        new Name("Canned Ribs", "罐装排骨"),
        new Name("Canned Rowan Berries", "罐装花楸果"),
        new Name("Canned Sand Pears", "罐装沙梨"),
        new Name("Canned Satsumas", "罐装温州蜜柑"),
        new Name("Canned Sour Cherries", "罐装酸樱桃"),
        new Name("Canned Soybeans", "罐装大豆"),
        new Name("Canned Starfruits", "罐装杨桃"),
        new Name("Canned Strawberries", "罐装草莓"),
        new Name("Canned Swampberries", "罐装沼泽莓"),
        new Name("Canned Tangerines", "罐装蜜橘"),
        new Name("Canned Titan Meat", "罐装泰坦肉"),
        new Name("Canned Tofu", "罐装豆腐"),
        new Name("Canned Tomatoes", "罐装番茄"),
        new Name("Canned Truffles", "罐装松露"),
        new Name("Canned Turkey", "罐装火鸡肉"),
        new Name("Canned Turtle", "罐装龟肉"),
        new Name("Canned Venison", "罐装鹿肉"),
        new Name("Canned Walnuts", "罐装核桃"),
        new Name("Canned White Apples", "罐装白苹果"),
        new Name("Canned White Currants", "罐装白醋栗"),
        new Name("Canned Wild Cherries", "罐装野樱桃"),
        new Name("Canned Wyndberries", "罐装温德莓"),
        new Name("Canned Yellow Apples", "罐装黄苹果"),
        new Name("SPAM", "罐装午餐肉")
    );

    private FoodCannedNameTranslations() {
    }

    public static String key(String sourceName) {
        String food = sourceName.startsWith("Canned ") ? sourceName.substring(7) : sourceName;
        return "item.gt6modern.canned_food."
            + food.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public static void addTo(Map<String, String> translations, String locale) {
        boolean chinese = "zh_cn".equals(locale);
        for (Name name : NAMES) {
            translations.put(key(name.english()), chinese ? name.chinese() : name.english());
        }
    }

    private record Name(String english, String chinese) {
    }
}
