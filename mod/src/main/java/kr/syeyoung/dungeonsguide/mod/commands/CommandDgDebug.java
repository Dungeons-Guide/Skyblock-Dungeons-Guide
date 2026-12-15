/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2021  cyoung06
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.mod.commands;

import net.minecraft.core.Direction;
import com.google.gson.JsonElement;
import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
import java.util.concurrent.TimeUnit;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.PlayerProfile;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.PlayerSkyblockData;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.ApiFetcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import kr.syeyoung.dungeonsguide.mod.config.onboarding.OnboardingCard;
import kr.syeyoung.dungeonsguide.mod.config.onboarding.OnboardingWelcomePage;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.*;
import com.google.gson.*;
import com.google.gson.stream.JsonWriter;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicData;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicState;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.SkyblockStatus;
import kr.syeyoung.dungeonsguide.mod.chat.ChatRoutine;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.config.guiconfig.configv3.MainConfigWidget;
import kr.syeyoung.dungeonsguide.mod.discord.DiscordIntegrationManager;
import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.events.DungeonEventHolder;
import kr.syeyoung.dungeonsguide.mod.features.impl.secret.routedisplay.RoomRouteHandler;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoomInfoRegistry;
import kr.syeyoung.dungeonsguide.mod.events.impl.DungeonLeftEvent;
import kr.syeyoung.dungeonsguide.mod.features.AbstractFeature;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.richtext.TextHUDFeature;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Scaler;
import kr.syeyoung.dungeonsguide.mod.gui.view.TestView;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.scoreboard.Score;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.scoreboard.ScoreboardManager;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.scoreboard.Objective;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.teams.Team;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.teams.TeamManager;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.numbers.NumberFormatTypes;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab.TabList;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab.TabListEntry;
import kr.syeyoung.dungeonsguide.mod.party.PartyContext;
import kr.syeyoung.dungeonsguide.mod.party.PartyManager;
import kr.syeyoung.dungeonsguide.mod.render.shader.ShaderManager;
import kr.syeyoung.dungeonsguide.mod.utils.MapUtils;
import kr.syeyoung.dungeonsguide.mod.online.staticresource.StaticResourceCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import java.awt.*;
import java.io.*;
import java.nio.file.Files;
import java.security.*;
import java.security.cert.CertificateException;
import java.util.List;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.RoomDataConverter;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DungeonRoomInfo;
import net.minecraft.world.level.block.state.BlockState;
import java.io.File;

public class CommandDgDebug {
    @DGCommand("dgdebug")
    @DGCommand("dgdebug help")
    public void showHelp() {
        ChatTransmitter.addToQueue(Component.literal("ain't gonna find much anything here"));
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §e/dg loadrooms §7-§f Reloads dungeon roomdata."));
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §e/dg brand §7-§f View server brand."));
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §e/dg info §7-§f View Current DG User info."));
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §e/dg saverun §7-§f Save run to be sent to developer."));
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §e/dg saverooms §7-§f Saves usergenerated dungeon roomdata."));
    }

    @DGCommand("dgdebug freeze")
    public void freeze() {
        while(true);
    }

    @DGCommand("dgdebug pfresdebug {action}")
    public void pfresDebug(String action) {
        FeatureRegistry.DEBUG_PFRES.onCommand(new String[] {"pfresdebug", action});
    }

    @DGCommand("dgdebug pfresdebug {action} {arg}")
    public void pfresDebug(String action, String arg) {
        FeatureRegistry.DEBUG_PFRES.onCommand(new String[] {"pfresdebug", action, arg});
    }

    @DGCommand("dgdebug re")
    public void openRoomedit() {
        MainConfigWidget mainConfigWidget = new MainConfigWidget();
        GuiScreenAdapter adapter = new GuiScreenAdapter(new GlobalHUDScale(
                FeatureRegistry.ADVANCED_ROOMEDIT.getConfigureWidget()
        ));

        DungeonsGuide.getDungeonsGuide().getCommandDungeonsGuide().setTarget(adapter);
    }

    @DGCommand("dgdebug reloadshader")
    public void reloadShader() {
        ShaderManager.onResourceReload();
    }

    @DGCommand("dgdebug randomroutine")
    public void randomRoutine() {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult)) {
            ChatTransmitter.addToQueue("highlight probe: look at a block");
            return;
        }
        BlockPos pos = ((net.minecraft.world.phys.BlockHitResult) mc.hitResult).getBlockPos();
        net.minecraft.world.level.block.state.BlockState state = mc.level.getBlockState(pos);
        StringBuilder out = new StringBuilder("highlight probe " + pos + " " + state + "\n");
        net.minecraft.client.renderer.block.model.BlockModel blockModel = mc.getModelManager().getBlockModelSet().get(state);
        out.append("blockModel ").append(blockModel.getClass().getName()).append('\n');
        net.minecraft.client.renderer.block.BlockModelRenderState rs = new net.minecraft.client.renderer.block.BlockModelRenderState();
        rs.clear();
        blockModel.update(rs, state, net.minecraft.client.renderer.entity.DisplayRenderer.BLOCK_DISPLAY_CONTEXT, 42L);
        out.append("renderState empty ").append(rs.isEmpty()).append('\n');
        List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts = new ArrayList<>();
        mc.getModelManager().getBlockStateModelSet().get(state).collectParts(net.minecraft.util.RandomSource.create(42L), parts);
        out.append("parts ").append(parts.size()).append('\n');
        for (net.minecraft.client.renderer.block.dispatch.BlockStateModelPart part : parts) {
            for (Direction direction : Direction.values()) {
                List<net.minecraft.client.resources.model.geometry.BakedQuad> quads = part.getQuads(direction);
                out.append("  ").append(direction).append(' ').append(quads.size());
                if (!quads.isEmpty()) out.append(" first ").append(quads.get(0).position(0)).append(' ').append(quads.get(0).position(2))
                        .append(" uv ").append(net.minecraft.client.model.geom.builders.UVPair.unpackU(quads.get(0).packedUV(0))).append(',').append(net.minecraft.client.model.geom.builders.UVPair.unpackV(quads.get(0).packedUV(0)));
                out.append('\n');
            }
            out.append("  null ").append(part.getQuads(null).size()).append('\n');
        }
        try (com.mojang.blaze3d.vertex.ByteBufferBuilder bytes = new com.mojang.blaze3d.vertex.ByteBufferBuilder(65536)) {
            com.mojang.blaze3d.vertex.BufferBuilder builder = new com.mojang.blaze3d.vertex.BufferBuilder(bytes, com.mojang.blaze3d.PrimitiveTopology.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR);
            rs.submit(new com.mojang.blaze3d.vertex.PoseStack(), new kr.syeyoung.dungeonsguide.mod.render.world.CapturingSubmitNodeCollector(builder, null, 0x32FF0000),
                    net.minecraft.util.LightCoordsUtil.FULL_BRIGHT, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0);
            com.mojang.blaze3d.vertex.MeshData mesh = builder.build();
            out.append("captured vertices ").append(mesh == null ? 0 : mesh.drawState().vertexCount()).append('\n');
            if (mesh != null) mesh.close();
        }
        System.out.println(out);
        ChatTransmitter.addToQueue(out.toString());
    }

    @DGCommand("dgdebug mockdungeonstart")
    public void mockDungeonStart() {
        mockDungeonStartCommand(0);
    }

    @DGCommand("dgdebug fullbright")
    @DGCommand("dgdebug gimmebright")
    public void fullBright() {
        fullBrightCommand(1000);
    }


    @DGCommand("dgdebug calculatestonks")
    public void calculateStonks() {
        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
            for (Map.Entry<String, DungeonMechanicData> stringDungeonMechanicEntry : dungeonRoomInfo.getMechanics().entrySet()) {
                DungeonMechanicData mechanic = stringDungeonMechanicEntry.getValue();
                if (mechanic instanceof DungeonFakeChestTrapState.DungeonFakeChestTrapData) {
                    DungeonFakeChestTrapState.DungeonFakeChestTrapData mechanic1 = (DungeonFakeChestTrapState.DungeonFakeChestTrapData) mechanic;
                    mechanic1.setChestCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getChest()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getChestCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getChestCache().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonLeverState.DungeonLeverData) {
                    DungeonLeverState.DungeonLeverData mechanic1 = (DungeonLeverState.DungeonLeverData) mechanic;
                    mechanic1.setLeverCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getLeverPoint()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getLeverCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getLeverCache().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonOnewayLeverState.DungeonOnewayLeverData) {
                    DungeonOnewayLeverState.DungeonOnewayLeverData mechanic1 = (DungeonOnewayLeverState.DungeonOnewayLeverData) mechanic;
                    mechanic1.setLeverCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getLeverPoint()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getLeverCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getLeverCache().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonSecretChestState.DungeonSecretChestData) {
                    DungeonSecretChestState.DungeonSecretChestData mechanic1 = (DungeonSecretChestState.DungeonSecretChestData) mechanic;
                    mechanic1.setSecretCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getSecretPoint()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getSecretCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getSecretCache().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonSecretEssenceState.DungeonSecretEssenceData) {
                    DungeonSecretEssenceState.DungeonSecretEssenceData mechanic1 = (DungeonSecretEssenceState.DungeonSecretEssenceData) mechanic;
                    mechanic1.setSecretCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getSecretPoint()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getSecretCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getSecretCache().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonWizardCrystalState.DungeonWizardCrystalData) {
                    DungeonWizardCrystalState.DungeonWizardCrystalData mechanic1 = (DungeonWizardCrystalState.DungeonWizardCrystalData) mechanic;
                    mechanic1.setSecretCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getSecretPoint()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getSecretCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getSecretCache().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonRedstoneKeyState.DungeonRedstoneKeyData) {
                    DungeonRedstoneKeyState.DungeonRedstoneKeyData mechanic1 = (DungeonRedstoneKeyState.DungeonRedstoneKeyData) mechanic;
                    mechanic1.setSecretCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getSecretPoint()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getSecretCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getSecretCache().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) {
                    DungeonSecretDoubleChestState.DungeonSecretDoubleChestData mechanic1 = (DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) mechanic;
                    mechanic1.setSecretCache(PrecalculatedStonk.createOne(
                            dungeonRoomInfo, mechanic1.getSecretPoint(), mechanic1.getSecretPoint2()
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getSecretCache().getDependentRouteBlocker());
                    System.out.println(mechanic1.getSecretCache().getPrecalculatedStonk(Collections.emptyList()).size());
                }

            }
        }

    }

    @DGCommand("dgdebug calculatenearests")
    public void calculateNearests() {
        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
            for (Map.Entry<String, DungeonMechanicData> stringDungeonMechanicEntry : dungeonRoomInfo.getMechanics().entrySet()) {
                DungeonMechanicData mechanic = stringDungeonMechanicEntry.getValue();
                if (mechanic instanceof DungeonSecretBatState.DungeonSecretBatData) {
                    DungeonSecretBatState.DungeonSecretBatData mechanic1 = (DungeonSecretBatState.DungeonSecretBatData) mechanic;
                    mechanic1.setMoveNearest(PrecalculatedMoveNearest.createOneBat(
                            mechanic1.getSecretPoint(),
                            dungeonRoomInfo
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getMoveNearest().getDependentRouteBlocker());
                    System.out.println(mechanic1.getMoveNearest().getPrecalculatedStonk(Collections.emptyList()).size());
                } else if (mechanic instanceof DungeonSecretItemDropState.DungeonSecretItemDropData) {
                    DungeonSecretItemDropState.DungeonSecretItemDropData mechanic1 = (DungeonSecretItemDropState.DungeonSecretItemDropData) mechanic;
                    mechanic1.setMoveNearest(PrecalculatedMoveNearest.createOneItem(
                            mechanic1.getSecretPoint(),
                            dungeonRoomInfo
                    ));
                    System.out.println(dungeonRoomInfo.getName()+"/"+stringDungeonMechanicEntry.getKey()+"/"+ mechanic1.getMoveNearest().getDependentRouteBlocker());
                    System.out.println(mechanic1.getMoveNearest().getPrecalculatedStonk(Collections.emptyList()).size());
                }
            }
        }
    }

    //BEGIN COMMANDS FROM ARGS[0]

    @DGCommand("dgdebug scoreboard")
    public void scoreboardCommand() {
        for (Score score : ScoreboardManager.INSTANCE.getSidebarObjective().getScores()) {
            ChatTransmitter.addToQueue(Component.literal("LINE: ").append(score.getLine().copy()).append(": " + score.getScore()));
        }
        captureSidebar();
    }

    @DGCommand("dgdebug scoreboardclean")
    public void scoreboardCleanCommand() {
        for (Score score : ScoreboardManager.INSTANCE.getSidebarObjective().getScores()) {
            ChatTransmitter.addToQueue("LINE: " + TextUtils.getVisibleText(score.getLine()) + ": " + score.getScore());
        }
        captureSidebar();
    }

    @DGCommand("dgdebug tablist")
    public void tabListCommand() {
        for (TabListEntry entry : TabList.INSTANCE.getTabListEntries()) {
            ChatTransmitter.addToQueue(Component.literal("").append(entry.getEffectiveName().copy()).append("(" + entry.getPing() + ")" + entry.getGameMode()));
        }
        ChatTransmitter.addToQueue("VS");
        captureTabList();
    }

    @DGCommand("dgdebug mockdungeonstart {time}")
    public void mockDungeonStartCommand(int time) {
        if (Minecraft.getInstance().getSingleplayerServer() == null || Minecraft.getInstance().getSingleplayerServer().isPublished()) {
            ChatTransmitter.addToQueue("This only works in singlepauer", false);
            return;
        }

        if (time != 0) {
            ChatTransmitter.addToQueue("§r§aDungeon starts in " + time + " seconds.§r", false);
            return;
        }


        Thread thread = new Thread(DungeonsGuide.THREAD_GROUP, () -> {
            try {
                ChatTransmitter.addToQueue("§r§aDungeon starts in 15 seconds.§r", false);
                Thread.sleep(6000);
                ChatTransmitter.addToQueue("§r§aDungeon starts in 10 seconds.§r", false);
                Thread.sleep(700);
                ChatTransmitter.addToQueue("§r§aDungeon starts in 5 seconds.§r", false);
                Thread.sleep(1000);
                ChatTransmitter.addToQueue("§r§aDungeon starts in 4 seconds.§r", false);
                Thread.sleep(1000);
                ChatTransmitter.addToQueue("§r§aDungeon starts in 3 seconds.§r", false);
                Thread.sleep(1000);
                ChatTransmitter.addToQueue("§r§aDungeon starts in 2 seconds.§r", false);
                Thread.sleep(1000);
                ChatTransmitter.addToQueue("§r§aDungeon starts in 1 seconds.§r", false);
            } catch (InterruptedException ignored) {
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    @DGCommand("dgdebug saverooms")
    public void saveRoomsCommand() {
        DungeonRoomInfoRegistry.saveAll(new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "roomdatas"));
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fSuccessfully saved user generated roomdata"));
    }

    @DGCommand("dgdebug process2")
    public void process2() throws IOException {

        OnboardingWelcomePage onboarding = new OnboardingWelcomePage();
        Scaler scaler = new Scaler();
        scaler.child.setValue(onboarding);
        scaler.scale.exportTo(onboarding.scale);
        GuiScreenAdapter adapter = new GuiScreenAdapter(scaler, null, false);
        Thread thread = new Thread(DungeonsGuide.THREAD_GROUP, () -> {
            Minecraft.getInstance().execute(() -> {
                Minecraft.getInstance().gui.setScreen(adapter);
            });
        });
        thread.setDaemon(true);
        thread.start();
        String features = "advanced.coords,dungeon.map2,secret.actionview,bossfight.health,bossfight.spiritbear,bossfight.spiritbowdisplay,bossfight.terracota,bossfight.phasedisplay,party.list,party.readylist,secret.fairysoulwarn,dungen.watcherwarn,dungeon.lowhealthwarn,dungeon.stats.score,dungeon.stats.tombs,dungeon.stats.totaltombs,dungeon.stats.secretsroom,dungeon.stats.secrets,dungeon.stats.igtime,dungeon.stats.realtime,dungeon.stats.milestone,dungeon.stats.deaths,dungeon.roomname,etc.abilitycd2,qol.cooldown";
        StringBuilder sb = new StringBuilder();
        Gson gson = new Gson();
        for (String s : features.split(",")) {
            sb.append("<feature id=\"").append(s).append("\">\n\t<_>");

            JsonObject jsonObject = FeatureRegistry.getFeatureByKey(s).saveConfig();
            jsonObject.remove("newstyle");
            sb.append(jsonObject.toString());
            sb.append("</_>\n</feature>\n");
        }

        System.out.println(sb.toString());

//        int cnt = 0;
//        CBORMapper objectMapper = new CBORMapper();
//        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
//            System.out.println(dungeonRoomInfo.getName());
//            byte[] str = objectMapper.writeValueAsBytes(dungeonRoomInfo);
//            DungeonRoomInfo info2 = objectMapper.readValue(str, DungeonRoomInfo.class);
//
//            System.out.println(dungeonRoomInfo.equals(info2) +" :: "+dungeonRoomInfo.getName());
//            cnt++;
//        }
//        System.out.println(cnt);


//        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
//            for (Map.Entry<String, DungeonMechanicData> stringDungeonMechanicDataEntry : dungeonRoomInfo.getMechanics().entrySet()) {
//                if (stringDungeonMechanicDataEntry.getValue() instanceof DungeonCrusherTrapState.DungeonCrusherTrapData) {
//                    OffsetPointSet crusherBlocks = ((DungeonCrusherTrapState.DungeonCrusherTrapData) stringDungeonMechanicDataEntry.getValue()).getStarting();
//                    IBlockState blockState = dungeonRoomInfo.getBlock(crusherBlocks.getOffsetPointList().get(0), 0);
//
//
//
//                    OffsetPointSet ops = ((DungeonCrusherTrapState.DungeonCrusherTrapData) stringDungeonMechanicDataEntry.getValue()).getDangerRegion();
//                    for (OffsetPoint offsetPoint : ops.getOffsetPointList()) {
//                        if (dungeonRoomInfo.getBlock(offsetPoint, 0) == blockState) {
//                            System.out.println("how: "+dungeonRoomInfo.getName());
//                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.air.getDefaultState());
//                        }
//                    }
//                }
//            }
//        }

//        for (AbstractFeature abstractFeature : FeatureRegistry.getFeatureList()) {
//            System.out.println(abstractFeature.getCategory() +" - " +abstractFeature.getName()+"/ "+abstractFeature.getKey());
//        }
    }

    @DGCommand("dgdebug loadrooms")
    public void loadRoomsCommand() {
        try {
            DungeonRoomInfoRegistry.loadAll(new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "roomdatas"));
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fSuccessfully loaded roomdatas"));
            return;
        } catch (BadPaddingException | InvalidKeyException | InvalidAlgorithmParameterException |
                 NoSuchAlgorithmException | IOException | IllegalBlockSizeException |
                 NoSuchPaddingException e) {
            e.printStackTrace();
        }
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §cAn error has occurred while loading roomdata"));
    }

    @DGCommand("dgdebug brand")
    public void brandCommand() {
        String serverBrand = Minecraft.getInstance().getConnection().serverBrand();
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §e" + serverBrand));
    }

    public static class MechanicNameSuggestor implements SuggestionProvider<FabricClientCommandSource> {
        public CompletableFuture<Suggestions> getSuggestions(CommandContext<FabricClientCommandSource> commandContext, SuggestionsBuilder suggestionsBuilder) {
            DungeonContext context = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
            LocalPlayer thePlayer = Minecraft.getInstance().player;
            if (thePlayer == null) {
                return suggestionsBuilder.buildFuture();
            }
            Point roomPt = context.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(thePlayer.position());

            DungeonRoom dungeonRoom = context.getScaffoldParser().getRoomMap().get(roomPt);
            for (String s : dungeonRoom.getMechanics().keySet()) {
                suggestionsBuilder.suggest(s);
            }
            return suggestionsBuilder.buildFuture();
        }
    }

    public static class StateSuggestor implements SuggestionProvider<FabricClientCommandSource> {
        public CompletableFuture<Suggestions> getSuggestions(CommandContext<FabricClientCommandSource> commandContext, SuggestionsBuilder suggestionsBuilder) {
            DungeonContext context = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
            LocalPlayer thePlayer = Minecraft.getInstance().player;
            if (thePlayer == null) {
                return suggestionsBuilder.buildFuture();
            }
            Point roomPt = context.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(thePlayer.position());

            DungeonRoom dungeonRoom = context.getScaffoldParser().getRoomMap().get(roomPt);

            String mechanic = commandContext.getArgument("mechanic", String.class);
            DungeonMechanicState state = dungeonRoom.getMechanics().get(mechanic);
            if (state == null) return suggestionsBuilder.buildFuture();

            for (String availableAction : state.getAvailableActions()) {
                suggestionsBuilder.suggest(availableAction);
            }
            return suggestionsBuilder.buildFuture();
        }
    }

    @DGCommand("dgdebug pathfind {mechanic} {state}")
    public void pathfindCommand(@CommandParam(value = "mechanic", suggestionProvider = MechanicNameSuggestor.class) String mechanic,
                                @CommandParam(value = "state", suggestionProvider = StateSuggestor.class) String state) {
        try {
            DungeonContext context = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
            LocalPlayer thePlayer = Minecraft.getInstance().player;
            if (thePlayer == null) {
                return;
            }
            if (context.getBossfightProcessor() != null) {
                context.getBossfightProcessor().tick();
            }
            Point roomPt = context.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(thePlayer.position());

            DungeonRoom dungeonRoom = context.getScaffoldParser().getRoomMap().get(roomPt);
            RoomRouteHandler roomRouteHandler = FeatureRegistry.SECRET_ROUTE_REGISTRY.getRoomHandler(dungeonRoom);
            if (roomRouteHandler == null) return;

            roomRouteHandler.pathfind("COMMAND", mechanic, state, FeatureRegistry.SECRET_LINE_PROPERTIES_AUTOPATHFIND::createPathDisplayEngine);
        } catch (Exception t) {
            t.printStackTrace();
        }
    }

    @DGCommand("dgdebug reloaddungeon")
    public void reloadDungeonCommand() {
        try {
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new DungeonLeftEvent());

            DungeonsGuide.getDungeonsGuide().getDungeonFacade().setContext(null);
            MapUtils.clearMap();
        } catch (Exception t) {
            t.printStackTrace();
        }
    }

    @DGCommand("dgdebug partyid")
    public void partyIdCommand() {
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fInternal Party id: " + Optional.ofNullable(PartyManager.INSTANCE.getPartyContext()).map(PartyContext::getPartyID).orElse(null)));
    }

    @DGCommand("dgdebug loc")
    public void locCommand() {
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fYou're in " + SkyblockStatus.getLocationName()));
    }

    @DGCommand("dgdebug saverun")
    public void saveRunCommand() {
        try {
            File f = DungeonsGuide.getDungeonsGuide().getConfigDir();
            File runDir = new File(f, "dungeonruns");
            runDir.mkdirs();

            File runFile = new File(runDir, UUID.randomUUID() + ".dgrun");

            DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
            if (dungeonContext == null) {
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §cCouldn't find dungeon to save!"));
                return;
            }
            DungeonEventHolder dungeonEventHolder = new DungeonEventHolder();
            dungeonEventHolder.setDate(dungeonContext.getInit());
            dungeonEventHolder.setPlayers(dungeonContext.getPlayers());
            dungeonEventHolder.setEventDataList(dungeonContext.getRecorder().getEvents());


            ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(runFile.toPath()));
            oos.writeObject(dungeonEventHolder);
            oos.flush();
            oos.close();
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fSuccessfully saved dungeon run to " + runFile.getAbsolutePath()));
        } catch (Exception e) {
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §cAn error occured while writing rundata " + e.getMessage()));
            e.printStackTrace();
        }
    }

    @DGCommand("dgdebug requeststaticresource {file}")
    public void requestStaticResource(String file) {
        StaticResourceCache.INSTANCE.getResource(file).thenAccept(a -> {
            ChatTransmitter.addToQueue(Component.literal(a.getResourceID() + ": " + a.getValue() + ": " + a.isExists()));
        });
    }

    @DGCommand("dgdebug closecontext")
    public void closeContextCommand() {
        DungeonsGuide.getDungeonsGuide().getSkyblockStatus().setForceIsOnDungeon(false);

        DungeonsGuide.getDungeonsGuide().getDungeonFacade().setContext(null);
    }

    @DGCommand("dgdebug dumpsettings")
    public void dumpSettingsCommand() {
        for (AbstractFeature abstractFeature : FeatureRegistry.getFeatureList()) {
            System.out.println(abstractFeature.getCategory()+"\t"+abstractFeature.getName());
        }

//        NestedCategory nestedCategory = new NestedCategory("ROOT");
//        for (AbstractFeature abstractFeature : FeatureRegistry.getFeatureList()) {
//            String category = abstractFeature.getCategory();
//            NestedCategory currentRoot = nestedCategory;
//            for (String s : category.split("\\.")) {
//                NestedCategory finalCurrentRoot = currentRoot;
//                if (currentRoot.children().containsKey(s)) {
//                    currentRoot = currentRoot.children().get(s);
//                } else {
//                    currentRoot.child(currentRoot = new NestedCategory(finalCurrentRoot.categoryFull() + "." + s));
//                }
//            }
//        }
//
//        StringBuilder stringBuilder = new StringBuilder();
//        StringBuilder stringBuilder2 = new StringBuilder();
//
//        Stack<Tuple<NestedCategory, Integer>> stak = new Stack<>();
//        stak.push(new Tuple<>(nestedCategory, 0));
//        Set<NestedCategory> discovered = new HashSet<>();
//        while (!stak.isEmpty()) {
//            Tuple<NestedCategory, Integer> n = stak.pop();
//            if (discovered.contains(n.getFirst())) {
//                continue;
//            }
//            discovered.add(n.getFirst());
//            for (Map.Entry<String, NestedCategory> stringNestedCategoryEntry : n.getFirst().children().entrySet()) {
//                stak.push(new Tuple<>(stringNestedCategoryEntry.getValue(), n.getSecond() + 1));
//            }
//
//            if (n.getFirst().categoryFull().equals("ROOT")) {
//                continue;
//            }
//
//            String prefix = "";
//            for (int i = 0; i < n.getSecond() - 1; i++) {
//                prefix += "    ";
//            }
//
//            List<AbstractFeature> abstractFeatureList = FeatureRegistry.getFeaturesByCategory().getOrDefault(n.getFirst().categoryFull().substring(5), Collections.emptyList());
//            stringBuilder.append(prefix).append("- C ").append(n.getFirst().categoryFull()).append("\n");
//            stringBuilder2.append(n.getFirst().categoryFull()).append("\n");
//            for (AbstractFeature abstractFeature : abstractFeatureList) {
//                stringBuilder.append(prefix).append("    - F ").append(abstractFeature.getName()).append(" / ").append(abstractFeature.getDescription().replace("\n", "$NEW_LINE$")).append("\n");
//            }
//        }
//        System.out.println(stringBuilder.toString());
//        System.out.println(stringBuilder2.toString());
    }

    @DGCommand("dgdebug readmap {fromX} {fromY}")
    public void readMapCommand(int fromX, int fromY) {
        try {
            ChatTransmitter.addToQueue(Component.literal(MapUtils.readDigit(MapUtils.getColors(), fromX, fromY) + "-"));
/*                int cntY = Integer.parseInt(args[3]);
                int target = Integer.parseInt(args[4]);
                StringBuilder sb = new StringBuilder("{");
                for (int y = fromY; y < fromY + cntY; y++) {
                    int curr = 0;
                    for (int x = fromX; x < fromX+8; x++) {
                        byte clr = MapUtils.getMapColorAt(MapUtils.getColors(), x,y);
                        if (clr == target) curr = (curr << 1) | 1;
                        else curr <<= 1;
                    }
                    sb.append("0x").append(Integer.toHexString(curr).toUpperCase());
                    if (y != fromY + cntY - 1) sb.append(", ");
                }
                sb.append("}");
                System.out.println("\n"+sb.toString());*/
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @DGCommand("dgdebug testgui")
    public void testGuiCommand() {
        GuiScreenAdapter adapter = new GuiScreenAdapter(new TestView());
        Thread thread = new Thread(DungeonsGuide.THREAD_GROUP, () -> {
            Minecraft.getInstance().execute(() -> {
                Minecraft.getInstance().gui.setScreen(adapter);
            });
        });
        thread.setDaemon(true);
        thread.start();
    }

    @DGCommand("dgdebug processroomcollection")
    public void processRoomCollectionCommand() {
        File[] dirs = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "roomcollection").listFiles(File::isDirectory);
        if (dirs == null) {
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §cNo roomcollection folder"));
            return;
        }
        File out = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "processedroomdata");
        File legacy = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "roomdata-legacy");
        int done = 0;
        List<String> skipped = new ArrayList<>();
        for (File dir : dirs) {
            if (dir.getName().equals("unmatched")) continue;
            DungeonRoomInfo dungeonRoomInfo = DungeonRoomInfoRegistry.getByUUID(UUID.fromString(dir.getName()));
            if (dungeonRoomInfo == null) {
                skipped.add(dir.getName() + ": not registered");
                continue;
            }
            try {
                String reason = RoomDataConverter.processCollected(dungeonRoomInfo, dir, out, legacy);
                if (reason == null) done++;
                else skipped.add(dungeonRoomInfo.getName() + ": " + reason);
            } catch (Exception e) {
                e.printStackTrace();
                skipped.add(dungeonRoomInfo.getName() + ": " + e);
            }
        }
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fProcessed " + done + " rooms to " + out.getAbsolutePath() + ", skipped " + skipped.size()));
        for (String line : skipped) {
            System.out.println("processroomcollection skipped " + line);
            ChatTransmitter.addToQueue(Component.literal("§7  " + line));
        }
    }

    @DGCommand("dgdebug persistroomupgrade")
    public void persistRoomUpgradeCommand() {
        try {
            File out = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "upgradedroomdata");
            for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
                if (dungeonRoomInfo.hasSchematic()) dungeonRoomInfo.setSchematicEdited(true);
            }
            DungeonRoomInfoRegistry.saveAll(new File(out, "roomdata"));
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fWrote upgraded room data to " + out.getAbsolutePath()));
        } catch (Exception e) {
            e.printStackTrace();
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §cPersisting room upgrade failed: " + e));
        }
    }

    @DGCommand("dgdebug itemcapture")
    public void itemCaptureCommand() {
        try {
            Minecraft mc = Minecraft.getInstance();
            DynamicOps<JsonElement> ops = mc.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);

            JsonObject capture = new JsonObject();
            capture.addProperty("time", System.currentTimeMillis());
            ItemStack held = mc.player.getMainHandItem();
            capture.add("held", held.isEmpty() ? null : ItemStack.CODEC.encodeStart(ops, held).getOrThrow());

            AbstractContainerMenu menu = mc.player.containerMenu;
            if (mc.gui.screen() != null) capture.addProperty("screen", mc.gui.screen().getTitle().getString());
            JsonArray slots = new JsonArray();
            for (Slot slot : menu.slots) {
                if (!slot.hasItem()) continue;
                JsonObject entry = new JsonObject();
                entry.addProperty("slot", slot.index);
                ItemStack stack = slot.getItem();
                entry.add("item", stack.isEmpty() ? null : ItemStack.CODEC.encodeStart(ops, stack).getOrThrow());
                slots.add(entry);
            }
            capture.add("slots", slots);

            File dir = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "itemcapture");
            dir.mkdirs();
            File file = new File(dir, System.currentTimeMillis() + ".json");
            try (Writer writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write(new Gson().toJson(capture));
            }
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fItems captured to " + file.getAbsolutePath()));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void captureSidebar() {
        try {
            Minecraft mc = Minecraft.getInstance();
            DynamicOps<JsonElement> ops = mc.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            Objective objective = ScoreboardManager.INSTANCE.getSidebarObjective();

            JsonObject capture = new JsonObject();
            capture.addProperty("time", System.currentTimeMillis());
            if (objective != null) {
                capture.addProperty("objective", objective.getObjectiveName());
                capture.add("title", ComponentSerialization.CODEC.encodeStart(ops, objective.getDisplayName()).getOrThrow());
                if (objective.getNumberFormat() != null)
                    capture.add("numberFormat", NumberFormatTypes.CODEC.encodeStart(ops, objective.getNumberFormat()).getOrThrow());
                JsonArray lines = new JsonArray();
                for (Score score : objective.getScores()) {
                    JsonObject line = new JsonObject();
                    line.addProperty("holder", score.getPlayerName());
                    line.addProperty("score", score.getScore());
                    if (score.getDisplay() != null)
                        line.add("display", ComponentSerialization.CODEC.encodeStart(ops, score.getDisplay()).getOrThrow());
                    if (score.getNumberFormat() != null)
                        line.add("numberFormat", NumberFormatTypes.CODEC.encodeStart(ops, score.getNumberFormat()).getOrThrow());
                    Team team = TeamManager.INSTANCE.getPlayerTeam(score.getPlayerName());
                    if (team != null) {
                        line.addProperty("team", team.getTeamName());
                        line.add("prefix", ComponentSerialization.CODEC.encodeStart(ops, team.getPrefix()).getOrThrow());
                        line.add("suffix", ComponentSerialization.CODEC.encodeStart(ops, team.getSuffix()).getOrThrow());
                    }
                    lines.add(line);
                }
                capture.add("lines", lines);
            }

            File dir = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "sidebarcapture");
            dir.mkdirs();
            File file = new File(dir, System.currentTimeMillis() + ".json");
            try (Writer writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write(new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(capture));
            }
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fSidebar captured to " + file.getAbsolutePath()));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void captureTabList() {
        try {
            Minecraft mc = Minecraft.getInstance();
            DynamicOps<JsonElement> ops = mc.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);

            JsonObject capture = new JsonObject();
            capture.addProperty("time", System.currentTimeMillis());
            JsonArray entries = new JsonArray();
            for (TabListEntry entry : TabList.INSTANCE.getTabListEntries()) {
                JsonObject json = new JsonObject();
                json.addProperty("name", entry.getGameProfile().name());
                json.addProperty("id", entry.getGameProfile().id().toString());
                json.addProperty("gameMode", String.valueOf(entry.getGameMode()));
                json.addProperty("ping", entry.getPing());
                if (entry.getDisplayName() != null)
                    json.add("displayName", ComponentSerialization.CODEC.encodeStart(ops, entry.getDisplayName()).getOrThrow());
                Team team = TeamManager.INSTANCE.getPlayerTeam(entry.getGameProfile().name());
                if (team != null) {
                    json.addProperty("team", team.getTeamName());
                    json.add("prefix", ComponentSerialization.CODEC.encodeStart(ops, team.getPrefix()).getOrThrow());
                    json.add("suffix", ComponentSerialization.CODEC.encodeStart(ops, team.getSuffix()).getOrThrow());
                }
                entries.add(json);
            }
            capture.add("entries", entries);

            File dir = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "tablistcapture");
            dir.mkdirs();
            File file = new File(dir, System.currentTimeMillis() + ".json");
            try (Writer writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write(new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(capture));
            }
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fTab list captured to " + file.getAbsolutePath()));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @DGCommand("dgdebug chatcapture")
    public void chatCaptureCommand() {
        try {
            if (FeatureRegistry.DEBUG_CHAT_CAPTURE.isCapturing()) {
                FeatureRegistry.DEBUG_CHAT_CAPTURE.stop();
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fChat capture stopped: " + FeatureRegistry.DEBUG_CHAT_CAPTURE.getFile().getAbsolutePath()));
            } else {
                FeatureRegistry.DEBUG_CHAT_CAPTURE.start();
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fCapturing chat to " + FeatureRegistry.DEBUG_CHAT_CAPTURE.getFile().getAbsolutePath()));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @DGCommand("dgdebug fullbright {gamma}")
    @DGCommand("dgdebug gimmebright {gamma}")
    public void fullBrightCommand(int gamma) {
        Minecraft.getInstance().options.gamma().value = (double) gamma;
    }

    @DGCommand("dgdebug pfall")
    public void pFallCommand() {
        try {
            DungeonContext context = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
            LocalPlayer thePlayer = Minecraft.getInstance().player;
            if (thePlayer == null) {
                return;
            }
            if (context.getBossfightProcessor() != null) {
                context.getBossfightProcessor().tick();
            }
            Point roomPt = context.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(thePlayer.position());

            DungeonRoom dungeonRoom = context.getScaffoldParser().getRoomMap().get(roomPt);

            RoomRouteHandler roomRouteHandler = FeatureRegistry.SECRET_ROUTE_REGISTRY.getRoomHandler(dungeonRoom);
            if (roomRouteHandler == null) return;
            // performance testing (lol)
            for (String s : dungeonRoom.getMechanics().keySet()) {
                roomRouteHandler.pathfind("COMMAND-" + s, s, "navigate", FeatureRegistry.SECRET_LINE_PROPERTIES_AUTOPATHFIND::createPathDisplayEngine);
            }
        } catch (Exception t) {
            t.printStackTrace();
        }
    }

    private static final ComponentMatcher GREEN = ComponentMatcher.compile("^§a");
    private static final ComponentMatcher GOLD = ComponentMatcher.compile("^§6");
    private static final ComponentMatcher SEPARATOR_THEN_BLUE = ComponentMatcher.compile("^§[9m]-----------------------------------------------------§9\n");

    @DGCommand("dgdebug partycollection {otherPlayerName} {fragbot} {offline}")
    public void partyCollectionCommand(String otherPlayerName, String fragbot, String offline) {

        String sourcePlayer = Minecraft.getInstance().player.getGameProfile().name();
        String targetPlayer = otherPlayerName;
        String thirdPlayer = fragbot;
        String offlinePlayer = offline;
            StringBuilder sb = new StringBuilder();
            DynamicOps<JsonElement> ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            Consumer writer = (obj) -> {
                sb.append("\n***************************\n");
                if (obj instanceof List) {
                    for (Object obj2: (List) obj) {
                        sb.append("\n> ");
                        sb.append(obj2 instanceof Component component ? ComponentSerialization.CODEC.encodeStart(ops, component).getOrThrow() : obj2);
                    }
                } else {
                    sb.append("\n> ");
                    sb.append(obj instanceof Component component ? ComponentSerialization.CODEC.encodeStart(ops, component).getOrThrow() : obj);
                }
                sb.append("\n");
            };

            new ChatRoutine() {
                @Override
                public void run() {
                    String langs = "ENGLISH, GERMAN, FRENCH, DUTCH, SPANISH, ITALIAN, CHINESE_SIMPLIFIED, CHINESE_TRADITIONAL, PORTUGUESE_BR, RUSSIAN, KOREAN, POLISH, JAPANESE, PIRATE, NORWEGIAN, PORTUGUESE_PT, SWEDISH, TURKISH, DANISH, CZECH, FINNISH, GREEK, UKRAINIAN, ROMANIAN, HUNGARIAN";
                    for (String s : langs.split(",")) {
                        say("/lang "+s.trim());
                        waitForSingleMessageMatching(GREEN::matches, (a) -> {});
                        justWait(2000);
                        justRun(() -> writer.accept("\n\n$$LANGUAGE$$: "+s+"\n\n"));
                        rejoinHypickle();

                        say("/p leave");
                        say("/chat a");

                        otherSay("/p "+sourcePlayer);
                        waitForSingleMessageMatching(SEPARATOR_THEN_BLUE::matches, (a) -> {});
                        say("/p accept "+targetPlayer);
                        waitForPartyMessage((a) -> {});

                        otherSay("/p promote "+sourcePlayer);
                        waitForPartyMessage((a) -> {});
                        otherSay("/p "+thirdPlayer);
                        waitForPartyMessage((a) -> {});
                        waitForPartyMessage((a) -> {});

                        otherSay("/p leave");
                        waitForPartyMessage(writer);

                        say("/p disband");
                        //~ §ehas disbanded the party!§r
                        waitForPartyMessage(writer);


                        say("/p settings allinvite");
                        // §cYou are not currently in a party.§r
                        waitForPartyMessage(writer);
                        say("/p mute");
                        // §cYou are not in a party!§r
                        waitForPartyMessage(writer);
                        say("/p disband");
                        // §cYou are not in a party right now.§r
                        waitForPartyMessage(writer);
                        say("/chat p");
                        // §cYou must be in a party to join the party channel!§r
                        waitForPartyMessage(writer);



                        say("/p "+targetPlayer);
                        // §b[MVP§r§a+§r§b] syeyoung §r§einvited §r§b[MVP§r§0+§r§b] Azael_Nya §r§eto the party! They have §r§c60 §r§eseconds to accept.§r
                        waitForPartyMessage(writer);
                        justWait(500);

                        otherSay("/p accept syeyoung");
                        // §b[MVP§r§0+§r§b] Azael_Nya §r§ejoined the party.§r
                        waitForPartyMessage(writer);

                        say("/chat p");
                        // §aYou are now in the §r§6PARTY§r§a channel§r
                        waitForSingleMessageMatching((a) -> GREEN.matches(a) || GOLD.matches(a), writer);


                        say("/p settings allinvite");
                        // §b[MVP§r§a+§r§b] syeyoung §r§aenabled All Invite§r
                        waitForPartyMessage(writer);
                        say("/p settings allinvite");
                        // §b[MVP§r§a+§r§b] syeyoung §r§cdisabled All Invite§r
                        waitForPartyMessage(writer);

                        say("/p 99999999999999999");
                        // §cCouldn't find a player with that name!§r
                        waitForPartyMessage(writer);
                        say("/p "+offlinePlayer);
                        // §cYou cannot invite that player since they're not online.
                        waitForPartyMessage(writer);


                        say("/p promote "+targetPlayer);
                        // §b[MVP§r§f+§r§b] apotato321§r§e has promoted §r§a[VIP§r§6+§r§a] syeyoung §r§eto Party Moderator§r
                        waitForPartyMessage(writer);
                        say("/p promote "+targetPlayer);
                        // §a[VIP§r§6+§r§a] syeyoung§r§e has promoted §r§b[MVP§r§f+§r§b] apotato321 §r§eto Party Leader§r
                        waitForPartyMessage(writer);
                        otherSay("/p demote "+sourcePlayer);
                        // §b[MVP§r§a+§r§b] syeyoung§r§e has demoted §r§b[MVP§r§0+§r§b] Azael_Nya §r§eto Party Member§r
                        waitForPartyMessage(writer);
                        otherSay("/p transfer "+sourcePlayer);
                        // §eThe party was transferred to §r§b[MVP§r§f+§r§b] apotato321 §r§eby §r§a[VIP§r§6+§r§a] syeyoung§r
                        waitForPartyMessage(writer);

                        // leaves
                        otherSay("/p leave");
                        // §b[MVP§r§0+§r§b] Azael_Nya §r§ehas left the party.§r
                        waitForPartyMessage(writer);

                        otherSay("/p "+thirdPlayer);
                        // §cThe party was disbanded because all invites expired and the party was empty.§r
                        waitForPartyMessage(writer);

                        say("smth");
                        // §cYou are not in a party and were moved to the ALL channel.§r
                        waitForPartyMessage(writer);

                        otherSay("/p "+sourcePlayer);
                        // §r§b[MVP§r§0+§r§b] Azael_Nya §r§ehas invited you to join their party!
                        // §r§eYou have §r§c60 §r§eseconds to accept. §r§6Click here to join!§r§9
                        waitForSingleMessageMatching(SEPARATOR_THEN_BLUE::matches, writer);

                        justWait(1000);

                        say("/p "+targetPlayer);
                        // §eYou have joined §r§b[MVP§r§0+§r§b] Azael_Nya's §r§eparty!§r
                        waitForPartyMessage(writer);

                        say("/p "+offlinePlayer);
                        // §cYou are not allowed to invite players.§r
                        waitForPartyMessage(writer);

                        otherSay("/p kick "+thirdPlayer);
                        // §ehas been removed from the party.§r
                        waitForPartyMessage(writer);
                        otherSay("/p kick "+sourcePlayer);
                        // §eYou have been kicked from the party by
                        waitForPartyMessage(writer);

                        // invite
                        say("/p "+targetPlayer);
                        waitForPartyMessage((a) -> {});
                        justWait(500);
                        otherSay("/p accept "+sourcePlayer);
                        waitForPartyMessage((a) -> {});

                        say("/pl");
                        // §6Party Members
                        waitForPartyMessage(writer);
                        say("/p leave");
                        // §eYou left the party.§r
                        waitForPartyMessage(writer);
                        // --disbanded--
                        waitForPartyMessage((a) -> {});

                        justRun(() -> {

                            try {
                                String total = sb.toString();
                                FileOutputStream fos = new FileOutputStream("partymessages.txt");
                                fos.write(total.getBytes());
                                fos.flush();
                                fos.close();
                            } catch (Exception e) {
                                e.printStackTrace();
                            }

                        });

                    }

                    say("/lang ENGLISH");

                }
            }.execute();



    }
}
