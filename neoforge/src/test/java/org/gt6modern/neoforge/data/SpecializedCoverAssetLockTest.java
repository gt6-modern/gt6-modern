// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Locks the 129 exact CC0 PNG copies used by specialized, selector and Conveyor covers. */
class SpecializedCoverAssetLockTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        Assumptions.assumeTrue(Files.isDirectory(repositoryRoot().resolve("legacy-reference/src")),
            "legacy-reference sources not present; skipping legacy re-derivation test");
    }
    private static final List<Asset> ASSETS = List.of(
        asset("textures/block/legacy/cover/base.png", "textures/blocks/machines/covers/base.png", "1e69e5b9205f64da1f3f24b6f717ce5e95d9b11394769cbccc820852789f8bdc"),
        asset("textures/block/legacy/cover/buttonselector/0.png", "textures/blocks/machines/covers/buttonselector/0.png", "45fc112e8e63e5dfea646d6843549d10e8c18e66e2094e98bb452f9d2bf072ec"),
        asset("textures/block/legacy/cover/buttonselector/1.png", "textures/blocks/machines/covers/buttonselector/1.png", "1fa45120dc635c0952979bbc434319e35cce3a4f29e1576fbfeea1e66e0929a3"),
        asset("textures/block/legacy/cover/buttonselector/10.png", "textures/blocks/machines/covers/buttonselector/10.png", "c4e0473bfa3a02786a8fdbafb90b6fc71ed5f07671da4f392d4b4e676829df4f"),
        asset("textures/block/legacy/cover/buttonselector/11.png", "textures/blocks/machines/covers/buttonselector/11.png", "a629eef363b652fd8793ea78d12091b44252bb62d7e44f0336c4e105442fff44"),
        asset("textures/block/legacy/cover/buttonselector/12.png", "textures/blocks/machines/covers/buttonselector/12.png", "096e96e55750cab5fce822e043cd7b96d4c9a96b96f88fb59f06fe9fe65fe30a"),
        asset("textures/block/legacy/cover/buttonselector/13.png", "textures/blocks/machines/covers/buttonselector/13.png", "fe62adf55f85255d997b7dc93ff03e43c9362f346cef1a3f89ab06bc71d90977"),
        asset("textures/block/legacy/cover/buttonselector/14.png", "textures/blocks/machines/covers/buttonselector/14.png", "927731d7f5d1e624d856361a94841e297095f9560a8b8a7e737d2058fcd2c18d"),
        asset("textures/block/legacy/cover/buttonselector/15.png", "textures/blocks/machines/covers/buttonselector/15.png", "4131da2901474cef6a7a4fbe08b41806d0d38c9a3878bf9a79a57e0c666dedfd"),
        asset("textures/block/legacy/cover/buttonselector/2.png", "textures/blocks/machines/covers/buttonselector/2.png", "5f5df1b58d34a1227f2f8c1a96289a5894e9e77dcd2a5a2e552cb80e8f43652b"),
        asset("textures/block/legacy/cover/buttonselector/3.png", "textures/blocks/machines/covers/buttonselector/3.png", "8238a18803db15436225b0ce131277753d60908ba125732e0fb1d61230efb2db"),
        asset("textures/block/legacy/cover/buttonselector/4.png", "textures/blocks/machines/covers/buttonselector/4.png", "defa2c86e38e6426db886cdf6f3753e6d93ffde5fd6e191a7d466b1eac3e0190"),
        asset("textures/block/legacy/cover/buttonselector/5.png", "textures/blocks/machines/covers/buttonselector/5.png", "17ebd298ab3ec6aba3821388f3732f06a15129ca639accf035ebb315c3ceb839"),
        asset("textures/block/legacy/cover/buttonselector/6.png", "textures/blocks/machines/covers/buttonselector/6.png", "578cbb7bd185dd50485a1c53348e3e55af8e29ef40997381c38125a5e43b8aec"),
        asset("textures/block/legacy/cover/buttonselector/7.png", "textures/blocks/machines/covers/buttonselector/7.png", "3146f17acf643275526d3b3610471681cf9d7dd270b358ac3dd8aaaa8923adbe"),
        asset("textures/block/legacy/cover/buttonselector/8.png", "textures/blocks/machines/covers/buttonselector/8.png", "55f355e956cfecf36abb4580ce228d09cc22b92151e1a85f2979bb85be977e15"),
        asset("textures/block/legacy/cover/buttonselector/9.png", "textures/blocks/machines/covers/buttonselector/9.png", "e245177c85ad9e0c00544399b86977c916f78287ee8a0645ffa0fe4f39712016"),
        asset("textures/block/legacy/cover/buttonselector/underlay.png", "textures/blocks/machines/covers/buttonselector/underlay.png", "c7065bb521544526dfecf53d5719699542f35ff18a8d09bae39e71ff5c3df706"),
        asset("textures/block/legacy/cover/buttonselector/underlay_0_to_15.png", "textures/blocks/machines/covers/buttonselector/underlay_0_to_15.png", "bae5295374371d972480c47a0023e222e6e1d9b51a93e009c7ce4f306926098f"),
        asset("textures/block/legacy/cover/buttonselector/underlay_0_to_f.png", "textures/blocks/machines/covers/buttonselector/underlay_0_to_F.png", "44690216eff7b18848ce55cce6b8723656acb80c18e67589e67df8ac095dc5e4"),
        asset("textures/block/legacy/cover/buttonselector/underlay_16_1_to_15.png", "textures/blocks/machines/covers/buttonselector/underlay_16_1_to_15.png", "9b5ad66560ecc326dfd70e2991a90008a24d6e45d467fa557897ffbee626f848"),
        asset("textures/block/legacy/cover/buttonselector/underlay_1_to_16.png", "textures/blocks/machines/covers/buttonselector/underlay_1_to_16.png", "9f404703b5cf57167d2c66c24e8020626baa4dad8cb01a6d2398909b0e988041"),
        asset("textures/block/legacy/cover/buttonselector/underlay_bits.png", "textures/blocks/machines/covers/buttonselector/underlay_bits.png", "18a8a7838589a7b8acc59198dfe2177912d9992a62d7aac2cd4946d85be17302"),
        asset("textures/block/legacy/cover/buttonselector/underlay_keypad_1_to_9.png", "textures/blocks/machines/covers/buttonselector/underlay_keypad_1_to_9.png", "4ab57491deca29becde0691ccf77dddee8db992daabb057d4dfcb239d4b17959"),
        asset("textures/block/legacy/cover/buttonselector/underlay_keypad_9_to_1.png", "textures/blocks/machines/covers/buttonselector/underlay_keypad_9_to_1.png", "df06a3032ab2465534baaa75c758bec7d2da0241299c4b180ec75c92dd39e77f"),
        asset("textures/block/legacy/cover/conveyor/in.png", "textures/blocks/machines/covers/conveyor/in.png", "1a98c8952bc685f3a7c4b93bb3b26ad8440b340063d77cd658c072dfe3dfdc8a"),
        asset("textures/block/legacy/cover/conveyor/out.png", "textures/blocks/machines/covers/conveyor/out.png", "c7da006b0724127581662e5a853654ef69f92bd909582e74d94d4cb6a0fc11d7"),
        asset("textures/block/legacy/cover/coverswitch/base.png", "textures/blocks/machines/covers/coverswitch/base.png", "29775ad9a45b231e3725fe4336a2f00b35b6ecf1568cf9f66b15b6d646a58db7"),
        asset("textures/block/legacy/cover/coverswitch/circuit.png", "textures/blocks/machines/covers/coverswitch/circuit.png", "c7a5e3ba9a69ee6c43146d098dec8d582be88aff2bc9d6222775bfc050e46bf6"),
        asset("textures/block/legacy/cover/crafting/0.png", "textures/blocks/machines/covers/crafting/0.png", "d403c86476790756560098c83ab374be268510434f88669f66b31e7cde22a59a"),
        asset("textures/block/legacy/cover/crafting/1.png", "textures/blocks/machines/covers/crafting/1.png", "de6041061387bca2ce6ed8311b9d85991eb2ac26fa15680741c630896cb93f0e"),
        asset("textures/block/legacy/cover/crafting/2.png", "textures/blocks/machines/covers/crafting/2.png", "68afeb0d8480a3ddb6d87c736aa3b318467ee0d948b05d1c90cb4018cd75ae71"),
        asset("textures/block/legacy/cover/crafting/3.png", "textures/blocks/machines/covers/crafting/3.png", "2d922a270ed96eb7abc49eab430d97f17d6759dc70d9feddb80a8a59682b7930"),
        asset("textures/block/legacy/cover/crafting/4.png", "textures/blocks/machines/covers/crafting/4.png", "60830229d1ef87c741441208aee6ed170c6f83a7b1157ebf0eca02000dc02610"),
        asset("textures/block/legacy/cover/crafting/5.png", "textures/blocks/machines/covers/crafting/5.png", "aefb4d2a826f3014ed730b29c52c8232e9f275edb2d69aa43234cc14f16ef5dd"),
        asset("textures/block/legacy/cover/drain/back.png", "textures/blocks/machines/covers/drain/back.png", "3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9"),
        asset("textures/block/legacy/cover/drain/front.png", "textures/blocks/machines/covers/drain/front.png", "ea558072582225073d8199f12fa0e4a0b62c9da87f50108207431689b3667393"),
        asset("textures/block/legacy/cover/drain/sides.png", "textures/blocks/machines/covers/drain/sides.png", "0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689"),
        asset("textures/block/legacy/cover/filterfluid/inverted.png", "textures/blocks/machines/covers/filterfluid/inverted.png", "46232aae011f38ef95c897f32ee5f4e2d58577ad773022174d15acb014606600"),
        asset("textures/block/legacy/cover/filterfluid/normal.png", "textures/blocks/machines/covers/filterfluid/normal.png", "7b702c34170fe65b3f1998916fb054af02578835813ecd0f40d44999b07d04f8"),
        asset("textures/block/legacy/cover/filteritem/inverted.png", "textures/blocks/machines/covers/filteritem/inverted.png", "a61b9b8e49fbd86c10abe840264398de8c71f0f02f1a8ecb092d9231fe00bd39"),
        asset("textures/block/legacy/cover/filteritem/normal.png", "textures/blocks/machines/covers/filteritem/normal.png", "142c9ef5b8327f195273557ede3bb2e77b83a1a8881e1b81bd76e27f9c0c7d4c"),
        asset("textures/block/legacy/cover/manualselector/0.png", "textures/blocks/machines/covers/manualselector/0.png", "da225602274cd7769c7ce7c74e23d29f84cd6e08d77f3a6cedf5cc8f7efa1cc7"),
        asset("textures/block/legacy/cover/manualselector/1.png", "textures/blocks/machines/covers/manualselector/1.png", "3a0fec6b9929c8a8dc18795c3ee12e1b95746f77f2e6c9be6adf1bb59eab12df"),
        asset("textures/block/legacy/cover/manualselector/10.png", "textures/blocks/machines/covers/manualselector/10.png", "c2caebd3275b3ba435298f2e2b2deb3b4ff9306187325991436abc4ea756b857"),
        asset("textures/block/legacy/cover/manualselector/11.png", "textures/blocks/machines/covers/manualselector/11.png", "747c77a72f08a9f19824d41ea9aac2a23bcf35090710204e23b7f3112a288919"),
        asset("textures/block/legacy/cover/manualselector/12.png", "textures/blocks/machines/covers/manualselector/12.png", "7c9c0bb78708dca9fc86d31559a66e44befc3ae11e658e2050e3e53161d5ee6a"),
        asset("textures/block/legacy/cover/manualselector/13.png", "textures/blocks/machines/covers/manualselector/13.png", "446f3206b06add8a2de1a5cc9f704ba9726557ade3dcb3a71b51633797c31208"),
        asset("textures/block/legacy/cover/manualselector/14.png", "textures/blocks/machines/covers/manualselector/14.png", "a6250ad322ac6b2853a4bcb67af74e04259f530ceb399049f14c3215de3771c6"),
        asset("textures/block/legacy/cover/manualselector/15.png", "textures/blocks/machines/covers/manualselector/15.png", "fb8874a2fd1794ba8035c95432201d596d8ea70f98d93bd701855fb2a4219c83"),
        asset("textures/block/legacy/cover/manualselector/2.png", "textures/blocks/machines/covers/manualselector/2.png", "73f19acf232ed9e852324de57aa1c5d711a21e22beec49c9c470d3cccf82d2e6"),
        asset("textures/block/legacy/cover/manualselector/3.png", "textures/blocks/machines/covers/manualselector/3.png", "ad97ac8422d1ea0ec53a4d0b5ae0b8fbc4f02fd645e6fefef0897f68f0267d5e"),
        asset("textures/block/legacy/cover/manualselector/4.png", "textures/blocks/machines/covers/manualselector/4.png", "4725d64f0b7d1f1d0e061669b216963ede297989d97f455b2e7f1dc3cf8d63a8"),
        asset("textures/block/legacy/cover/manualselector/5.png", "textures/blocks/machines/covers/manualselector/5.png", "038d09b680bc8f0909763241b5484c2c6f06cc9a16c7f5a7ab06588ff5681317"),
        asset("textures/block/legacy/cover/manualselector/6.png", "textures/blocks/machines/covers/manualselector/6.png", "100c89ed38a9636378aa72e7eca3b035d78ec1e2ca91b6e4d067376e3ff770fc"),
        asset("textures/block/legacy/cover/manualselector/7.png", "textures/blocks/machines/covers/manualselector/7.png", "d08cbfb8c9c096f3ac44fe94f587648e72011800cc613f694250fae9d83a1d39"),
        asset("textures/block/legacy/cover/manualselector/8.png", "textures/blocks/machines/covers/manualselector/8.png", "6094214baa407f1f5292236e6197778941d29c19109450073fbcb8349078708b"),
        asset("textures/block/legacy/cover/manualselector/9.png", "textures/blocks/machines/covers/manualselector/9.png", "bdab33459a5969ede296ab69df6b769cd565823de1e246552998595ce02d0296"),
        asset("textures/block/legacy/cover/manualselector/underlay.png", "textures/blocks/machines/covers/manualselector/underlay.png", "7b1a296d75df5038f74bf46bb19c100de4feaf12c9ac129d15812b4e1b9e248b"),
        asset("textures/block/legacy/cover/pressurevalve/front.png", "textures/blocks/machines/covers/pressurevalve/front.png", "c387e4fdee1e12821557f20e469168b38b0d173416bf94054bea6867c61f5f5e"),
        asset("textures/block/legacy/cover/pressurevalve/side.png", "textures/blocks/machines/covers/pressurevalve/side.png", "edb1753aff88e8694a099f7803a285cf43aaf8bb75c2959f3e6f87c62ec51255"),
        asset("textures/block/legacy/cover/progressredstone/circuit.png", "textures/blocks/machines/covers/progressredstone/circuit.png", "c920850ee52e694dbe82cdfc64e6404af00f15f1e82b9dd66d51fcd3eb460259"),
        asset("textures/block/legacy/cover/pump/in.png", "textures/blocks/machines/covers/pump/in.png", "747247fb9612206a896dad20182634c686f0d6ac71020419cb22911fea174e3f"),
        asset("textures/block/legacy/cover/pump/out.png", "textures/blocks/machines/covers/pump/out.png", "b5761893e65dbca350f3f768af52af59624448abbe2ed449da26974a92a82066"),
        asset("textures/block/legacy/cover/redstoneemitter/0.png", "textures/blocks/machines/covers/redstoneemitter/0.png", "da225602274cd7769c7ce7c74e23d29f84cd6e08d77f3a6cedf5cc8f7efa1cc7"),
        asset("textures/block/legacy/cover/redstoneemitter/1.png", "textures/blocks/machines/covers/redstoneemitter/1.png", "a407c167ef8365400016a797e34577a8d9c9b6da6e7049d0b7a280307b7c0731"),
        asset("textures/block/legacy/cover/redstoneemitter/10.png", "textures/blocks/machines/covers/redstoneemitter/10.png", "b4025444ec680bc3cbc8f22bd66fb8c4c64294fbbea8ed932c83cbc917bbf23a"),
        asset("textures/block/legacy/cover/redstoneemitter/11.png", "textures/blocks/machines/covers/redstoneemitter/11.png", "cab01fef8674e5611ec99e5a87b0595ec1e4df8379a10b6c9f4806c30550a592"),
        asset("textures/block/legacy/cover/redstoneemitter/12.png", "textures/blocks/machines/covers/redstoneemitter/12.png", "1eba237ba18bd29f2800e326118adba65a39dbf0dca9fb037d3fd6bbc96aea85"),
        asset("textures/block/legacy/cover/redstoneemitter/13.png", "textures/blocks/machines/covers/redstoneemitter/13.png", "4d02bba819e7368ae9b8ef5441fca9d586ddc37f4a9b3b553af2802fa2e923c3"),
        asset("textures/block/legacy/cover/redstoneemitter/14.png", "textures/blocks/machines/covers/redstoneemitter/14.png", "3ac3ffc4f17a13b6ffdb9ed2c18f845100315854467acdec0c45b7ca772969d0"),
        asset("textures/block/legacy/cover/redstoneemitter/15.png", "textures/blocks/machines/covers/redstoneemitter/15.png", "797d94f589520541dfb74922a86e1f40b48454a3083880e23a78e620504caa48"),
        asset("textures/block/legacy/cover/redstoneemitter/2.png", "textures/blocks/machines/covers/redstoneemitter/2.png", "622d6f2a90b342366a98180f0a4b8a257b4c718908abd2b96deae4f6a9f1a0f1"),
        asset("textures/block/legacy/cover/redstoneemitter/3.png", "textures/blocks/machines/covers/redstoneemitter/3.png", "d0d30c15da3f7bcddadbd347a99756e3c59c17870ba00238dc9e771290ee2b3f"),
        asset("textures/block/legacy/cover/redstoneemitter/4.png", "textures/blocks/machines/covers/redstoneemitter/4.png", "ffb243256575a2e80a6a18cf1aa057241959b745ee02ce50b420a03933d94a6a"),
        asset("textures/block/legacy/cover/redstoneemitter/5.png", "textures/blocks/machines/covers/redstoneemitter/5.png", "751b8ced7db40f0a5b284d1763f4b1d03fb4a559f73277da8c389ca7502bb8bf"),
        asset("textures/block/legacy/cover/redstoneemitter/6.png", "textures/blocks/machines/covers/redstoneemitter/6.png", "bd47d5cd7bb3ed1fc17d30c4c405716c46246f359a276c56be8d5f0282ff33f5"),
        asset("textures/block/legacy/cover/redstoneemitter/7.png", "textures/blocks/machines/covers/redstoneemitter/7.png", "945780fdf0e036b853ac844fdd9e2fc17bb5740098a6b48786c6f1389391b9a2"),
        asset("textures/block/legacy/cover/redstoneemitter/8.png", "textures/blocks/machines/covers/redstoneemitter/8.png", "50577244ea9ba4406d6541eda6e042ec2f284bb1fce673293ae726faf0ab45cc"),
        asset("textures/block/legacy/cover/redstoneemitter/9.png", "textures/blocks/machines/covers/redstoneemitter/9.png", "e09830ea78842c0b11d1e9f0e9be0fb697859177be7e6ab684363c0fc7ab2b20"),
        asset("textures/block/legacy/cover/redstoneemitter/underlay.png", "textures/blocks/machines/covers/redstoneemitter/underlay.png", "5951db3704bfc3346837196c66207e99e58a26e9079abfaa2376fb3e87962c37"),
        asset("textures/block/legacy/cover/redstoneselector/0.png", "textures/blocks/machines/covers/redstoneselector/0.png", "da225602274cd7769c7ce7c74e23d29f84cd6e08d77f3a6cedf5cc8f7efa1cc7"),
        asset("textures/block/legacy/cover/redstoneselector/1.png", "textures/blocks/machines/covers/redstoneselector/1.png", "a407c167ef8365400016a797e34577a8d9c9b6da6e7049d0b7a280307b7c0731"),
        asset("textures/block/legacy/cover/redstoneselector/10.png", "textures/blocks/machines/covers/redstoneselector/10.png", "b4025444ec680bc3cbc8f22bd66fb8c4c64294fbbea8ed932c83cbc917bbf23a"),
        asset("textures/block/legacy/cover/redstoneselector/11.png", "textures/blocks/machines/covers/redstoneselector/11.png", "cab01fef8674e5611ec99e5a87b0595ec1e4df8379a10b6c9f4806c30550a592"),
        asset("textures/block/legacy/cover/redstoneselector/12.png", "textures/blocks/machines/covers/redstoneselector/12.png", "1eba237ba18bd29f2800e326118adba65a39dbf0dca9fb037d3fd6bbc96aea85"),
        asset("textures/block/legacy/cover/redstoneselector/13.png", "textures/blocks/machines/covers/redstoneselector/13.png", "4d02bba819e7368ae9b8ef5441fca9d586ddc37f4a9b3b553af2802fa2e923c3"),
        asset("textures/block/legacy/cover/redstoneselector/14.png", "textures/blocks/machines/covers/redstoneselector/14.png", "3ac3ffc4f17a13b6ffdb9ed2c18f845100315854467acdec0c45b7ca772969d0"),
        asset("textures/block/legacy/cover/redstoneselector/15.png", "textures/blocks/machines/covers/redstoneselector/15.png", "797d94f589520541dfb74922a86e1f40b48454a3083880e23a78e620504caa48"),
        asset("textures/block/legacy/cover/redstoneselector/2.png", "textures/blocks/machines/covers/redstoneselector/2.png", "622d6f2a90b342366a98180f0a4b8a257b4c718908abd2b96deae4f6a9f1a0f1"),
        asset("textures/block/legacy/cover/redstoneselector/3.png", "textures/blocks/machines/covers/redstoneselector/3.png", "d0d30c15da3f7bcddadbd347a99756e3c59c17870ba00238dc9e771290ee2b3f"),
        asset("textures/block/legacy/cover/redstoneselector/4.png", "textures/blocks/machines/covers/redstoneselector/4.png", "ffb243256575a2e80a6a18cf1aa057241959b745ee02ce50b420a03933d94a6a"),
        asset("textures/block/legacy/cover/redstoneselector/5.png", "textures/blocks/machines/covers/redstoneselector/5.png", "751b8ced7db40f0a5b284d1763f4b1d03fb4a559f73277da8c389ca7502bb8bf"),
        asset("textures/block/legacy/cover/redstoneselector/6.png", "textures/blocks/machines/covers/redstoneselector/6.png", "bd47d5cd7bb3ed1fc17d30c4c405716c46246f359a276c56be8d5f0282ff33f5"),
        asset("textures/block/legacy/cover/redstoneselector/7.png", "textures/blocks/machines/covers/redstoneselector/7.png", "945780fdf0e036b853ac844fdd9e2fc17bb5740098a6b48786c6f1389391b9a2"),
        asset("textures/block/legacy/cover/redstoneselector/8.png", "textures/blocks/machines/covers/redstoneselector/8.png", "50577244ea9ba4406d6541eda6e042ec2f284bb1fce673293ae726faf0ab45cc"),
        asset("textures/block/legacy/cover/redstoneselector/9.png", "textures/blocks/machines/covers/redstoneselector/9.png", "e09830ea78842c0b11d1e9f0e9be0fb697859177be7e6ab684363c0fc7ab2b20"),
        asset("textures/block/legacy/cover/redstoneselector/underlay.png", "textures/blocks/machines/covers/redstoneselector/underlay.png", "9cb2c7ab73f20dc64c4994c927007d7f874301962826034aae5476fa1e4f0b73"),
        asset("textures/block/legacy/cover/retrieveritem/inverted.png", "textures/blocks/machines/covers/retrieveritem/inverted.png", "6b6b96a216f6b914c0d21758314902fd5e6a24191f0d5398c694a8404722e1aa"),
        asset("textures/block/legacy/cover/retrieveritem/normal.png", "textures/blocks/machines/covers/retrieveritem/normal.png", "c4b860dcc9d973fe0d457204d5e0e106e86e09e4c96d7758004d64a09ceff3bd"),
        asset("textures/block/legacy/cover/robotarm/in.png", "textures/blocks/machines/covers/robotarm/in.png", "9e41ccc13c149f3f82ca52d3b41bcfcfcb831fdbb5665601ccab837e4b61566e"),
        asset("textures/block/legacy/cover/robotarm/out.png", "textures/blocks/machines/covers/robotarm/out.png", "b4f0125e39d28a71e5f9d2b16c2abf9fe257c9a4cbf91b5737c0a91ddf91a648"),
        asset("textures/block/legacy/cover/selectortag/0.png", "textures/blocks/machines/covers/selectortag/0.png", "b4ddc56cde206afce2f2d94b92774aba521810569b1f81177a644c912a2cc36a"),
        asset("textures/block/legacy/cover/selectortag/1.png", "textures/blocks/machines/covers/selectortag/1.png", "ef31830a88eb7882b8dc884d9ac6d9d5daa9209f58e8438a1a6f5fa0f17e37e4"),
        asset("textures/block/legacy/cover/selectortag/10.png", "textures/blocks/machines/covers/selectortag/10.png", "9d980d6148882144b110aac060e7774c59cab56570ae0cae1fa03eef344c5b48"),
        asset("textures/block/legacy/cover/selectortag/11.png", "textures/blocks/machines/covers/selectortag/11.png", "7012bdeb36e26cd8df0c1e1669ca9d894f908a5fd72004a443dd8d388d844995"),
        asset("textures/block/legacy/cover/selectortag/12.png", "textures/blocks/machines/covers/selectortag/12.png", "72cc0b3596d0ba97ec5ad262a5bfafec67197f878fe5de12801cc49ae61ae9f1"),
        asset("textures/block/legacy/cover/selectortag/13.png", "textures/blocks/machines/covers/selectortag/13.png", "912350c55e783bb44f6ec315d95582bbc6410a5f93678a8271f968209b7c3430"),
        asset("textures/block/legacy/cover/selectortag/14.png", "textures/blocks/machines/covers/selectortag/14.png", "6c1349160bf65b8222a2a81375ea5dd73870d5fc8a8f97ed31bd8e997f908520"),
        asset("textures/block/legacy/cover/selectortag/15.png", "textures/blocks/machines/covers/selectortag/15.png", "498e528d38a446034926f7fd5950f4d56bb1712eb633ea60d938960dad2a952d"),
        asset("textures/block/legacy/cover/selectortag/2.png", "textures/blocks/machines/covers/selectortag/2.png", "8fbad7e0b8cf94a4821c202130f19a2c2d9d5d159ce66929f91fe6ee553875ef"),
        asset("textures/block/legacy/cover/selectortag/3.png", "textures/blocks/machines/covers/selectortag/3.png", "93954113ca8effe0802c3096718b160e08b1d31d4a5ea22dc519db4bf05c87a8"),
        asset("textures/block/legacy/cover/selectortag/4.png", "textures/blocks/machines/covers/selectortag/4.png", "6cb0b7d33e41624f469939a1499d09368c8853722fe46fa537532dade8ad5d57"),
        asset("textures/block/legacy/cover/selectortag/5.png", "textures/blocks/machines/covers/selectortag/5.png", "9647263db797d0630a8c62d8910e6daeed983a19339af94468f67d9d69af08e5"),
        asset("textures/block/legacy/cover/selectortag/6.png", "textures/blocks/machines/covers/selectortag/6.png", "5fa834ae8223773fcace46f15de30bf8321f9d3c780300ea0721f96f5d8e3893"),
        asset("textures/block/legacy/cover/selectortag/7.png", "textures/blocks/machines/covers/selectortag/7.png", "a5fa06797ad174b2cf760f1efa0480b95968fd16ebfa1aedae37caae6c7e0f30"),
        asset("textures/block/legacy/cover/selectortag/8.png", "textures/blocks/machines/covers/selectortag/8.png", "e6ab8f52d759c9481fb159a733969f97287da60f2304a880ddc3ab0c7cedc43a"),
        asset("textures/block/legacy/cover/selectortag/9.png", "textures/blocks/machines/covers/selectortag/9.png", "e449c25595d763bd31315a2da143d8f6de7cf2347e6c194001c8517ab3d0820a"),
        asset("textures/block/legacy/cover/selectortag/underlay.png", "textures/blocks/machines/covers/selectortag/underlay.png", "f9399f4bb5709d01d55cb9a004468c84d74706286dad880781769d4d4472fadf"),
        asset("textures/block/legacy/cover/shutter/inverted.png", "textures/blocks/machines/covers/shutter/inverted.png", "f028857975fd9b231b9d4a79b5c2c18d6d95d41be6bbbecec85fa35ccb9a5db6"),
        asset("textures/block/legacy/cover/shutter/normal.png", "textures/blocks/machines/covers/shutter/normal.png", "ba4629fca0823fc13e82ae33ecf3fded2fa23ec27f6b9ff8b47fecd8df9caadd"),
        asset("textures/block/legacy/cover/vent/back.png", "textures/blocks/machines/covers/vent/back.png", "3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9"),
        asset("textures/block/legacy/cover/vent/front.png", "textures/blocks/machines/covers/vent/front.png", "1a900f4d7210e53c4dd9cfd396937112d2030b3e597bca909dda8260cb9eb921"),
        asset("textures/block/legacy/cover/vent/sides.png", "textures/blocks/machines/covers/vent/sides.png", "0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689"),
        asset("textures/item/legacy/cover/cover_controller.png", "textures/items/gt.multiitem.technological/1025.png", "df3a646b093a73d21b71f6286b6255f4a01258a1534b6d2589a4c5e6ea1e9ba1"),
        asset("textures/item/legacy/cover/fluid_filter.png", "textures/items/gt.multiitem.technological/1024.png", "46eaf8bbd7af97f44fec13c490425cf2b741dac7d11630d32ce7137147afdcde"),
        asset("textures/item/legacy/cover/item_filter.png", "textures/items/gt.multiitem.technological/1023.png", "9cdba56ac64441e1da9bad03b98b1e12977ccf5952a1fca5648b718fc274dcb3"),
        asset("textures/item/legacy/cover/redstone_emitter.png", "textures/items/gt.multiitem.technological/1021.png", "f29f37723c614aa3d5aa9a8e0820314ee82ca782684e1511d5d671ac4798f066"),
        asset("textures/item/legacy/cover/shutter.png", "textures/items/gt.multiitem.technological/1026.png", "365daaef78dea93560bf8eec0b2d71fa05515c51a2b160509aee3b140a4c859b")
    );

    @Test
    void everySpecializedCoverPngIsAnExactDecodedPinnedLegacyCopy() throws Exception {
        Path root = repositoryRoot();
        assertEquals(129, ASSETS.size());
        assertEquals(ASSETS.stream().map(Asset::modern).sorted().toList(), ASSETS.stream().map(Asset::modern).toList());
        for (Asset asset : ASSETS) {
            Path modern = root.resolve("neoforge/src/main/resources/assets/gt6modern").resolve(asset.modern());
            Path legacy = root.resolve("legacy-reference/src/main/resources/assets/gregtech").resolve(asset.legacy());
            assertTrue(Files.isRegularFile(modern), "Missing modern asset: " + asset.modern());
            assertTrue(Files.isRegularFile(legacy), "Missing pinned legacy asset: " + asset.legacy());
            byte[] modernBytes = Files.readAllBytes(modern);
            byte[] legacyBytes = Files.readAllBytes(legacy);
            assertArrayEquals(legacyBytes, modernBytes, "Not an exact copy: " + asset.modern());
            assertEquals(asset.sha256(), sha256(modernBytes), "Modern digest drift: " + asset.modern());
            assertEquals(asset.sha256(), sha256(legacyBytes), "Legacy digest drift: " + asset.legacy());
            assertDecodedCompatibility(modern, legacy);
        }
    }

    @Test
    void specializedCoverPngInventoryHasExactlyTheDeclaredOneHundredTwentyNineFiles() throws IOException {
        Path root = repositoryRoot();
        Path textures = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures");
        Set<String> actual;
        try (var paths = Files.walk(textures.resolve("item/legacy/cover"))) {
            actual = paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".png"))
                .map(path -> textures.relativize(path).toString().replace('\\', '/')).collect(Collectors.toSet());
        }
        try (var paths = Files.walk(textures.resolve("block/legacy/cover"))) {
            actual.addAll(paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".png"))
                .map(path -> textures.relativize(path).toString().replace('\\', '/')).collect(Collectors.toSet()));
        }
        Set<String> expected = ASSETS.stream()
            .map(Asset::modern)
            .map(path -> path.substring("textures/".length()))
            .collect(Collectors.toSet());
        assertEquals(expected, actual, "Specialized-cover PNG inventory changed");
        assertEquals(129, actual.size());
    }

    @Test
    void specializedCoverModelsAndRendererSelectOnlyLockedModernPaths() throws IOException {
        Path root = repositoryRoot();
        assertModelTexture(root, "redstone_emitter_cover", "item/legacy/cover/redstone_emitter");
        assertModelTexture(root, "item_filter_cover", "item/legacy/cover/item_filter");
        assertModelTexture(root, "fluid_filter_cover", "item/legacy/cover/fluid_filter");
        assertModelTexture(root, "cover_controller", "item/legacy/cover/cover_controller");
        assertModelTexture(root, "shutter_cover", "item/legacy/cover/shutter");
        assertModelTexture(root, "standalone_multi_item_technological_1001", "item/legacy/standalone/gt.multiitem.technological/1001");
        assertModelTexture(root, "standalone_multi_item_technological_1020", "item/legacy/standalone/gt.multiitem.technological/1020");

        String renderer = Files.readString(root.resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"
        ));
        // This source oracle is deliberately exact: adding a texture call, swapping the two
        // filter branches, or widening a state helper's output domain fails this test.
        assertEquals(List.of(
            "\"base\"",
            "crafting",
            "conveyor.front()",
            "conveyor.back()",
            "retriever.front()", "retriever.back()", "robotArm.front()",
            "robotArm.back()",
            "vent.front()", "vent.back()", "vent.sides()",
            "drain.front()", "drain.back()", "drain.sides()",
            "pump.front()",
            "pump.back()",
            "valve.front()", "valve.side()",
            "\"filteritem/\"+filterMode(visual)",
            "\"filterfluid/\"+filterMode(visual)",
            "\"coverswitch/base\"",
            "\"coverswitch/circuit\"",
            "\"shutter/\"+mode",
            "\"redstoneemitter/underlay\"",
            "\"redstoneemitter/\"+redstoneSignal(visual)",
            "\"progressredstone/circuit\"",
            "layer.path()"
        ), textureCalls(renderer));
        assertEquals(List.of("\"filteritem/\"+filterMode(visual)"), textureCalls(
            methodBody(renderer, "if (ItemFilterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"filterfluid/\"+filterMode(visual)"), textureCalls(
            methodBody(renderer, "if (FluidFilterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"coverswitch/base\"", "\"coverswitch/circuit\""), textureCalls(
            methodBody(renderer, "if (CoverControllerBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"shutter/\"+mode"), textureCalls(
            methodBody(renderer, "if (ShutterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"redstoneemitter/underlay\"", "\"redstoneemitter/\"+redstoneSignal(visual)"), textureCalls(
            methodBody(renderer, "if (RedstoneEmitterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"progressredstone/circuit\""), textureCalls(methodBody(renderer, "if (org.gt6modern.core.attachment.AttachmentId.gt6Modern(\"cover_scale_progress\").equals(visual.id()))")));
        assertEquals(
            "returnvisual.fields().value(ResourceFilterCoverBehavior.MODE_FIELD).map(ResourceFilterMode.BLACKLIST.serializedName()::equals).orElse(false)?\"inverted\":\"normal\";",
            withoutWhitespace(methodBody(renderer, "private static String filterMode("))
        );
        assertEquals(
            "Stringmode=visual.fields().value(ShutterCoverBehavior.MODE_FIELD).map(ShutterMode.INVERTED.serializedName()::equals).orElse(false)?\"inverted\":\"normal\";renderLayer(poseStack,buffers,texture(\"shutter/\"+mode),1,packedLight,packedOverlay);return;",
            withoutWhitespace(methodBody(
                renderer, "if (ShutterCoverBehavior.ID.equals(visual.id()))"
            ))
        );
        assertEquals(
            "returnvisual.fields().value(\"signal\").map(value->{try{returnMath.max(0,Math.min(15,Integer.parseInt(value)));}catch(NumberFormatExceptionexception){return0;}}).orElse(0);",
            withoutWhitespace(methodBody(renderer, "private static int redstoneSignal("))
        );
        assertEquals(
            "returnResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID,\"block/legacy/cover/\"+path);",
            withoutWhitespace(methodBody(renderer, "private static ResourceLocation texture("))
        );
    }

    @Test
    void conveyorAnimationMetadataAndSurfaceConsumerArePinned() throws Exception {
        Path root = repositoryRoot();
        for (String name : List.of("in", "out")) {
            Path modern = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/" + name + ".png.mcmeta");
            Path legacy = root.resolve("legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/covers/conveyor/" + name + ".png.mcmeta");
            // Compare content, not checkout line endings. The pinned legacy tree stores these
            // .mcmeta files with CRLF while this repository normalises resource files to LF
            // (.gitattributes: *.json text eol=lf applies to .png.mcmeta by the * text=auto rule),
            // so a raw byte comparison can never hold; the following assertion pins the modern LF
            // bytes by hash, which already fixes the exact content.
        assertEquals(
            new String(Files.readAllBytes(legacy), StandardCharsets.UTF_8).replace("\r\n", "\n"),
            new String(Files.readAllBytes(modern), StandardCharsets.UTF_8).replace("\r\n", "\n"),
            "animation metadata of " + modern.getFileName());
            assertEquals("920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891", sha256(Files.readAllBytes(modern)));
            assertEquals(2, JsonParser.parseString(Files.readString(modern)).getAsJsonObject()
                .getAsJsonObject("animation").get("frametime").getAsInt());
        }
        String renderer = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertEquals(List.of("conveyor.front()", "conveyor.back()"),
            textureCalls(methodBody(renderer, "if (conveyor != null)")));
    }

    @Test
    void robotArmAnimationMetadataAndSurfaceConsumerArePinned() throws Exception {
        Path root = repositoryRoot();
        for (String name : List.of("in", "out")) {
            Path modern = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/" + name + ".png.mcmeta");
            Path legacy = root.resolve("legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/covers/robotarm/" + name + ".png.mcmeta");
            // Compare content, not checkout line endings. The pinned legacy tree stores these
            // .mcmeta files with CRLF while this repository normalises resource files to LF
            // (.gitattributes: *.json text eol=lf applies to .png.mcmeta by the * text=auto rule),
            // so a raw byte comparison can never hold; the following assertion pins the modern LF
            // bytes by hash, which already fixes the exact content.
        assertEquals(
            new String(Files.readAllBytes(legacy), StandardCharsets.UTF_8).replace("\r\n", "\n"),
            new String(Files.readAllBytes(modern), StandardCharsets.UTF_8).replace("\r\n", "\n"),
            "animation metadata of " + modern.getFileName());
            assertEquals("920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891", sha256(Files.readAllBytes(modern)));
            assertEquals(2, JsonParser.parseString(Files.readString(modern)).getAsJsonObject()
                .getAsJsonObject("animation").get("frametime").getAsInt());
        }
        String renderer = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertEquals(List.of("robotArm.front()", "robotArm.back()"),
            textureCalls(methodBody(renderer, "if (RobotArmCoverTexture.plan(visual) != null)")));
    }

    @Test
    void retrieverStaticSurfacesHaveExactAxialConsumerAndNoInventedAnimation() throws Exception {
        Path root = repositoryRoot();
        for (String name : List.of("normal", "inverted")) {
            Path png = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/retrieveritem/" + name + ".png");
            BufferedImage image = ImageIO.read(png.toFile());
            assertEquals(16, image.getWidth()); assertEquals(16, image.getHeight());
            assertTrue(!Files.exists(Path.of(png.toString() + ".mcmeta")));
        }
        String renderer = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertEquals(List.of("retriever.front()", "retriever.back()"),
            textureCalls(methodBody(renderer, "if (RetrieverCoverTexture.plan(visual) != null)")));
    }

    @Test
    void pumpAnimationMetadataAndSurfaceConsumerArePinned() throws Exception {
        Path root = repositoryRoot();
        for (String name : List.of("in", "out")) {
            Path modern = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pump/" + name + ".png.mcmeta");
            Path legacy = root.resolve("legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/covers/pump/" + name + ".png.mcmeta");
            // Compare content, not checkout line endings. The pinned legacy tree stores these
            // .mcmeta files with CRLF while this repository normalises resource files to LF
            // (.gitattributes: *.json text eol=lf applies to .png.mcmeta by the * text=auto rule),
            // so a raw byte comparison can never hold; the following assertion pins the modern LF
            // bytes by hash, which already fixes the exact content.
        assertEquals(
            new String(Files.readAllBytes(legacy), StandardCharsets.UTF_8).replace("\r\n", "\n"),
            new String(Files.readAllBytes(modern), StandardCharsets.UTF_8).replace("\r\n", "\n"),
            "animation metadata of " + modern.getFileName());
            assertEquals("920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891", sha256(Files.readAllBytes(modern)));
            assertEquals(2, JsonParser.parseString(Files.readString(modern)).getAsJsonObject()
                .getAsJsonObject("animation").get("frametime").getAsInt());
        }
        String renderer = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertEquals(List.of("pump.front()", "pump.back()"),
            textureCalls(methodBody(renderer, "if (PumpCoverTexture.plan(visual) != null)")));
    }

    @Test
    void selectorCoverRendererDelegatesToPinnedPlanLayers() throws IOException {
        Path root = repositoryRoot();
        String renderer = Files.readString(root.resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"
        ));
        String normalized = withoutWhitespace(methodBody(renderer, "private static void renderSurface("));
        String marker = "SelectorCoverTexture.Planplan=SelectorCoverTexture.plan(visual);";
        int first = normalized.indexOf(marker);
        assertTrue(first >= 0, "selector-start marker not found");
        assertEquals(-1, normalized.indexOf(marker, first + 1), "selector-start marker appears more than once");
        String expectedSuffix = marker
                + "if(plan==null){return;}"
                + "for(SelectorCoverTexture.Layerlayer:plan.layers()){"
                + "renderLayer(poseStack,buffers,texture(layer.path()),layer.index(),packedLight,packedOverlay);"
                + "}";
        assertEquals(expectedSuffix, normalized.substring(first));
    }

    private static Asset asset(String modern, String legacy, String sha256) {
        return new Asset(modern, legacy, sha256);
    }

    private static void assertDecodedCompatibility(Path modernPath, Path legacyPath) throws IOException {
        BufferedImage modern = ImageIO.read(modernPath.toFile());
        BufferedImage legacy = ImageIO.read(legacyPath.toFile());
        assertNotNull(modern, "Could not decode modern PNG: " + modernPath);
        assertNotNull(legacy, "Could not decode legacy PNG: " + legacyPath);
        assertEquals(legacy.getWidth(), modern.getWidth());
        assertEquals(legacy.getHeight(), modern.getHeight());
        ColorModel modernColor = modern.getColorModel();
        ColorModel legacyColor = legacy.getColorModel();
        assertEquals(legacyColor.getNumColorComponents(), modernColor.getNumColorComponents());
        assertEquals(legacyColor.hasAlpha(), modernColor.hasAlpha());
        assertEquals(legacyColor.getPixelSize(), modernColor.getPixelSize());
    }

    private static void assertModelTexture(Path root, String modelName, String expectedTexture) throws IOException {
        String json = Files.readString(root.resolve(
            "neoforge/src/generated/resources/assets/gt6modern/models/item/"
        ).resolve(modelName + ".json"));
        JsonObject model = JsonParser.parseReader(new StringReader(json)).getAsJsonObject();
        assertEquals(Set.of("parent", "textures"), model.keySet(), "Unexpected model keys: " + modelName);
        assertEquals("minecraft:item/generated", model.get("parent").getAsString());
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals(Set.of("layer0"), textures.keySet(), "Unexpected texture keys: " + modelName);
        assertEquals("gt6modern:" + expectedTexture, textures.get("layer0").getAsString());
    }

    private static List<String> textureCalls(String source) {
        var calls = new java.util.ArrayList<String>();
        int start = 0;
        while ((start = source.indexOf("texture(", start)) >= 0) {
            int opening = start + "texture".length();
            int closing = matchingDelimiter(source, opening, '(', ')');
            String call = withoutWhitespace(source.substring(opening + 1, closing));
            if (!call.equals("Stringpath")) {
                calls.add(call);
            }
            start = closing + 1;
        }
        return calls;
    }

    private static String methodBody(String source, String signature) {
        int signatureStart = source.indexOf(signature);
        assertTrue(signatureStart >= 0, "Missing source structure: " + signature);
        int opening = source.indexOf('{', signatureStart);
        assertTrue(opening >= 0, "Missing opening brace: " + signature);
        return source.substring(opening + 1, matchingDelimiter(source, opening, '{', '}'));
    }

    private static int matchingDelimiter(String source, int opening, char open, char close) {
        int depth = 0;
        for (int index = opening; index < source.length(); index++) {
            char current = source.charAt(index);
            if (current == open) {
                depth++;
            } else if (current == close && --depth == 0) {
                return index;
            }
        }
        throw new AssertionError("Unclosed source structure at index " + opening);
    }

    private static String withoutWhitespace(String source) {
        return source.replaceAll("\\s+", "");
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate repository root from the test working directory");
    }

    private static String sha256(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by the JRE", exception);
        }
    }

    private record Asset(String modern, String legacy, String sha256) {
    }
}
