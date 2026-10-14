// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import java.util.HexFormat;
import java.util.List;
import java.security.MessageDigest;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class BookshelfAssetsTest {
    private static final String ROOT = "/assets/gt6modern/textures/block/legacy/books/";
    private static final List<String> ASSETS = List.of(
        "book_colored_back.png:b3acc7f088c015bd02c743d6f73f9656fa49ccf92bfd460746e4ed5db2f696cf:16:16",
        "book_colored_side.png:539ed37448ebad135bf9828b9fa728f3fc94c538a3390403e11b0fc374dfebea:16:16",
        "book_dusty_back.png:b086215bd4e830b13f2d2380042454f0b4d27da298e6a9b43c3ec13a0b2ecc13:16:16",
        "book_dusty_side.png:efe7123ccf11b8e8879d68c8e062821d73219d4cd9c6fbc61fcd6f1a04b518f9:16:16",
        "book_enchanted_back.png:51a9dad8a498ae3079d06dc092d0ad285446ed8c41180bf85f68159d3432bd95:16:16",
        "book_enchanted_side.png:6bd03cb28664dcde273f718562bd77dd7ba449acd09df777121f3d72fa7aa55b:16:16",
        "book_matdict_back.png:23e8624e9471041effacf18b5f5a01ef509d5e3b06f46e39313c452a81e025c9:16:16",
        "book_matdict_side.png:cd4b67a4139595e4f2545f7e67c0e400f1eff4add4346acf12238054bd8b0f50:16:16",
        "book_thaumonomicon_back.png:4eeafe2e2bc56e16c5f9098fd4927c2c31b5f60c27e71acc6b951b14d45e244d:64:64",
        "book_thaumonomicon_side.png:16b1e571dfd64293cdf1ff99baa24fa34493c66b137150a667ecb7a30f01d157:64:64",
        "book_vanilla_back.png:7a689c6da06230625b764edd0ea1c232f799496aa1a10a88602b65726e7f1267:16:16",
        "book_vanilla_side.png:719f76bc82b62259d1efdc0b343ac8fc80a88b0e3e3223a03985a3d564429428:16:16",
        "extruder_shape_back.png:d419bbdac792c25c7bb4169f2628039849ed5fd3dde949ae9af2f3582ce9fd6a:16:16",
        "extruder_shape_side.png:ed0dc3370225bb65e1e8ac9fdf020ab12c00ee33222eace5ed9564671452f3ae:16:16",
        "extruder_simple_shape_back.png:9f532236fbc56841aac85d1f5aba86de0841adf6402237c96fee18493110872d:16:16",
        "extruder_simple_shape_side.png:af95f2b32776da9c8e89ded131078ccc33194ea74c3750a8f6160114ea558384:16:16",
        "folder_back.png:fb7f8c2a1a4c4b073b84bb790ea697ee98230441fc63aad889bb9c14b7300c99:48:48",
        "folder_blue_back.png:db85c858296845b9dedcae357ce5116d85c90679596f54e4ceddf575ad3dbba2:48:48",
        "folder_blue_side.png:ab26fcb7b684281563c501e717b85c645b2cbeba4ff8f0ad33b8d84ddeb908f1:16:16",
        "folder_green_back.png:f7db54896f016fb33e8fdc3203957fff7cfd3506d9d77d083051ee5bdc192faf:48:48",
        "folder_green_side.png:651bc02d0ec747e9d5e4621f4279acf1e4c220645174f0975f61f2b7887a4c1b:16:16",
        "folder_red_back.png:62d72abcf54d159eda58db69634cbecf876678bab51ac1ef979041013aaf3da5:48:48",
        "folder_red_side.png:9f3a3185fda7c008900f66f39c5755488202ee37971b38fa391aaf557478dc27:16:16",
        "folder_side.png:25851373a1d76c2ccdcd694bfa50cf0d3584685e1175d65248a88fa9b991a096:16:16",
        "frame_back.png:0c5547e32f230c28480da88edf3d1d155bf3bfd79d74ac548f6a0a84d6c71767:16:16",
        "frame_side.png:ecd1151dc65f433c9798817edb750f3cf7eacc252dc18a724d498abbc9a78056:16:16",
        "hard_drive_back.png:f0c53b1e4faea41fa69748df2e252483fc4acd01f1006e03c6361198e179ca8a:32:32",
        "hard_drive_side.png:b3b336b2b8d8c4205f590ae24f6bac3be8d1bf6e7164221096adf61b9404d389:32:32",
        "record_back.png:df2f8ed00ef134db992ffb9539335ea0f320f42e1a794d266ce55f10106df232:16:16",
        "record_side.png:0ea0525c5346e6308de7aa40537e33145f3b52ed2bd7de018a40478cb54f0585:16:16",
        "scroll_back.png:9d40b5bcef9238a1f3c2beb6307945f79154b79751cdedfc54445f1618d62954:48:48",
        "scroll_side.png:e67f4da99eb08c83868dfa65919e2769898e5058c9f8a02e952eb0977e1caf42:48:48",
        "tablet_computer_metallic_back.png:6b92386824ec403c5025bd1ab6ddc4f3fd2b59c0ad052fcd8dab6b01c16a805d:32:32",
        "tablet_computer_metallic_side.png:a28a40ad6ad14c94829cb86e64e38aff4b0a8ad3f5c0e8383a07eba610379e66:32:32",
        "tape_black_back.png:2d886b8f2858cfe447ca34b438ea90342e5289765273b89781b0cad488d8e72a:16:16",
        "tape_black_side.png:f763e6737e43a4fc6b111e0e6c6622a338f877b806810f5a5810bc33dac4d957:16:16",
        "tape_gray_back.png:cf6291b418a0fde59f667e74c47b3a4038461fe90efc24cac3594082b7045fbd:16:16",
        "tape_gray_side.png:bfd49fe2a992954eb15e04b8a07a6aaf114632cbc4780b6aa624812758485762:16:16",
        "tape_white_back.png:3fe66ef4261333f76f30d136af6ecea4caef51f2d696cdda1c82d1de1d522a14:16:16",
        "tape_white_side.png:cdfc7dac8433d43693958371d6ce24700c558f4f6b7ca6e3828e67277dc3803f:16:16");

    @Test
    void fortyPackagedTexturesAreByteExactPinnedCc0AndLogoCandidatesAreAbsent() throws Exception {
        assertEquals(40,ASSETS.size());
        for (String row : ASSETS) {
            var parts = row.split(":");
            try (var stream = getClass().getResourceAsStream(ROOT + parts[0])) {
                assertNotNull(stream,parts[0]);
                var bytes = stream.readAllBytes();
                assertEquals(parts[1],HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)),parts[0]);
                var image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                assertNotNull(image); assertEquals(Integer.parseInt(parts[2]),image.getWidth()); assertEquals(Integer.parseInt(parts[3]),image.getHeight());
            }
        }
        assertNull(getClass().getResourceAsStream(ROOT+"book_gt_back.png"));
        assertNull(getClass().getResourceAsStream(ROOT+"book_gt_side.png"));
    }

    @Test
    void sixBakedModelsHaveSourceWoodFrameAndFourHorizontalStates() {
        for (String wood : List.of("oak","spruce","birch","jungle","acacia","dark_oak")) {
            JsonObject model = MachineBlockAssetsProvider.bookshelfModelJson(wood);
            assertEquals("minecraft:block/"+wood+"_planks",model.getAsJsonObject("textures").get("wood").getAsString());
            assertEquals(6,model.getAsJsonArray("elements").size());
            assertEquals("[1,1,7]",model.getAsJsonArray("elements").get(4).getAsJsonObject().get("from").toString());
            assertEquals("[15,15,9]",model.getAsJsonArray("elements").get(4).getAsJsonObject().get("to").toString());
            assertEquals("[1,7,1]",model.getAsJsonArray("elements").get(5).getAsJsonObject().get("from").toString());
            assertEquals("[15,9,15]",model.getAsJsonArray("elements").get(5).getAsJsonObject().get("to").toString());
        }
        var states = MachineBlockAssetsProvider.bookshelfBlockstateJson(ResourceLocation.parse("gt6modern:machine/storage_item/7000226"))
            .getAsJsonObject("variants");
        assertEquals(java.util.Set.of("facing=north","facing=east","facing=south","facing=west"),states.keySet());
        assertEquals(90,states.getAsJsonObject("facing=east").get("y").getAsInt());
        assertEquals(180,states.getAsJsonObject("facing=south").get("y").getAsInt());
        assertEquals(270,states.getAsJsonObject("facing=west").get("y").getAsInt());
    }
}
