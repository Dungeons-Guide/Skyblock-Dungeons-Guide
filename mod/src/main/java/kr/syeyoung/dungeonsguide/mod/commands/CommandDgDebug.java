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
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.AbstractSkullBlock;
import com.google.gson.JsonElement;
import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
import java.util.concurrent.TimeUnit;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.PlayerProfile;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.PlayerSkyblockData;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.ApiFetcher;
import com.fasterxml.jackson.dataformat.cbor.databind.CBORMapper;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import kr.syeyoung.dungeonsguide.mod.config.onboarding.OnboardingCard;
import kr.syeyoung.dungeonsguide.mod.config.onboarding.OnboardingPage;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.*;
import com.google.gson.*;
import com.google.gson.stream.JsonWriter;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicData;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicState;
import kr.syeyoung.dungeonsguide.launcher.Main;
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
import kr.syeyoung.dungeonsguide.mod.shader.ShaderManager;
import kr.syeyoung.dungeonsguide.mod.utils.MapUtils;
import kr.syeyoung.dungeonsguide.mod.wsresource.StaticResourceCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.Blocks;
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

    // TODO: room editor is not in the first 26.1 build
//    @DGCommand("dgdebug re")
//    public void openRoomedit() {
//        MainConfigWidget mainConfigWidget = new MainConfigWidget();
//        GuiScreenAdapter adapter = new GuiScreenAdapter(new GlobalHUDScale(
//                FeatureRegistry.ADVANCED_ROOMEDIT.getConfigureWidget()
//        ));

//        DungeonsGuide.getDungeonsGuide().getCommandDungeonsGuide().setTarget(adapter);
//    }

    @DGCommand("dgdebug reloadshader")
    public void reloadShader() {
        ShaderManager.onResourceReload();
    }

    @DGCommand("dgdebug randomroutine")
    public void randomRoutine() {
        ChatTransmitter.addToQueue("API item NBT capture: fetching your profiles");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String dashed = Minecraft.getInstance().getUser().getProfileId().toString();
                    String uid = dashed.replace("-", "");
                    com.google.gson.JsonObject json = ApiFetcher.getJsonWithAuth(Main.DOMAIN + "/skyblock/player/v2/" + dashed,
                            kr.syeyoung.dungeonsguide.launcher.auth.AuthManager.getInstance().getWorkingTokenOrThrow());
                    StringBuilder out = new StringBuilder();
                    for (com.google.gson.JsonElement element : json.getAsJsonArray("profiles")) {
                        com.google.gson.JsonObject member = element.getAsJsonObject().getAsJsonObject("members").getAsJsonObject(uid);
                        if (member == null || !member.has("inventory")) continue;
                        com.google.gson.JsonObject inventory = member.getAsJsonObject("inventory");
                        for (String key : new String[] {"inv_armor", "inv_contents", "bag_contents.talisman_bag"}) {
                            com.google.gson.JsonObject holder = inventory;
                            for (String part : key.split("\\.")) holder = holder != null && holder.has(part) ? holder.getAsJsonObject(part) : null;
                            if (holder == null) continue;
                            net.minecraft.nbt.CompoundTag tag = kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.PlayerProfileParser
                                    .parseBase64NBT(holder.get("data").getAsString());
                            net.minecraft.nbt.ListTag list = tag.getListOrEmpty("i");
                            out.append("== ").append(element.getAsJsonObject().get("cute_name")).append(' ').append(key).append(" (").append(list.size()).append(" entries)\n");
                            for (int i = 0; i < list.size(); i++) {
                                net.minecraft.nbt.CompoundTag item = list.getCompoundOrEmpty(i);
                                if (item.isEmpty()) continue;
                                out.append(i).append(": ").append(item).append('\n');
                            }
                        }
                    }
                    File dir = new File(Main.getConfigDir(), "nbtcapture");
                    dir.mkdirs();
                    File file = new File(dir, System.currentTimeMillis() + ".snbt");
                    Files.writeString(file.toPath(), out.toString());
                    ChatTransmitter.addToQueue("API item NBT capture -> " + file.getAbsolutePath());
                } catch (Throwable t) {
                    t.printStackTrace();
                    ChatTransmitter.addToQueue("API item NBT capture failed: " + t);
                }
            }
        }, "DG-NbtCapture").start();
    }

    @DGCommand("dgdebug mockdungeonstart")
    public void mockDungeonStart() {
        mockDungeonStartCommand(0);
    }

    // TODO: room editor is not in the first 26.1 build
//    @DGCommand("dgdebug transferschematic")
//    public void transferSchematic() {
//        transferSchematic(true);
//    }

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
        if (!Minecraft.getInstance().isSingleplayer()) {
            ChatTransmitter.addToQueue("This only works in singlepauer", false);
            return;
        }

        if (time != 0) {
            ChatTransmitter.addToQueue("§r§aDungeon starts in " + time + " seconds.§r", false);
            return;
        }


        (new Thread(DungeonsGuide.THREAD_GROUP, () -> {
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
        })).start();
    }

    @DGCommand("dgdebug saverooms")
    public void saveRoomsCommand() {
        DungeonRoomInfoRegistry.saveAll(new File(Main.getConfigDir(), "roomdatas"));
        ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fSuccessfully saved user generated roomdata"));
    }

    @DGCommand("dgdebug process2")
    public void process2() throws IOException {

        GuiScreenAdapter adapter = new GuiScreenAdapter(new GlobalHUDScale(new OnboardingPage("pages/front.gui")), null, false);
        new Thread(DungeonsGuide.THREAD_GROUP, () -> {
            Minecraft.getInstance().execute(() -> {
                Minecraft.getInstance().setScreen(adapter);
            });
        }).start();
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
            DungeonRoomInfoRegistry.loadAll(new File(Main.getConfigDir(), "roomdatas"));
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

    @DGCommand("dgdebug removedoors")
    public void removedoors() throws Exception {
        // TODO: processes the room collector's .dgrun files (1.8.9 schematics), commented out with the collector (D130)
//        File fileRoot = Main.getConfigDir();
//        File dir = new File(fileRoot, "grouped2");
//        File outdir = new File(fileRoot, "grouped3");


//        Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);

//        while (fileIter.hasNext()) {

//            try {
//                File f = fileIter.next();
//                Gson gson = new Gson();
//                JsonObject jsonObject = gson.fromJson(IOUtils.toString(f.toURI()), JsonObject.class);


//                CompoundTag compound = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(
//                        jsonObject.get("schematic").getAsString()
//                )));
//                byte[] blocks = compound.getByteArray("Blocks").orElse(new byte[0]);
//                byte[] meta = compound.getByteArray("Data").orElse(new byte[0]);
//                int shape = jsonObject.get("shape").getAsShort();
//                int len = compound.getShortOr("Length", (short) 0);
//                int wid = compound.getShortOr("Width", (short) 0);
//                // formula y *len*width + z * width + x

//                for (int x = 0; x <= 11; x ++) {
//                    for (int z = 0; z <= 11; z++) {
//                        if ((x % 2 == 1) == (z % 2 == 1)) continue;

//                        int rx = x * 16;
//                        int rz = z * 16;

//                        if (rx >= wid+6) continue;
//                        if (rz >= len+6) continue;

//                        if (x % 2 == 1) {
//                            if (z == 0) {
//                            } else if ((shape >>(((z/2)-1) *4 +(x/2)) & 0x1) > 0 &&
//                                    (shape >>(((z/2)) *4 +(x/2)) & 0x1) > 0) {
//                                continue;
//                            }
//                        } else {
//                            if (x == 0) {
//                            } else if ((shape >>((z/2) *4 +(x/2) - 1) & 0x1) > 0 &&
//                                    (shape >>((z/2) *4 +(x/2)) & 0x1) > 0) {
//                                continue;
//                            }
//                        }

//                        int f1 = 13;
//                        // paste the one with TERRACOTA or COAL or MORE AIR INSIDE
//                        for (int rrx = rx-1; rrx <= rx + 1; rrx ++) {
//                            for (int rrz = rz - 1; rrz <= rz +1; rrz ++) {
//                                for (int y = 69; y <= 72; y++) {
//                                    int i = rrx + rrz * wid + y * wid * len;
//                                    if (rrx >= wid) continue;
//                                    if (rrz >= len) continue;
//                                    if (rrx < 0) continue;
//                                    if (rrz < 0) continue;

//                                    if (blocks[i] == 0 || blocks[i] == (byte)173 || (blocks[i] == (byte)159 && meta[i] == 14)) {
//                                    } else {
//                                        f1 = 0;
//                                    }
//                                }
//                            }
//                        }

//                        if (f1 < 12) continue;

//                        if (x % 2 == 1) {
//                            // going in Z dir
//                            for (int rrx = rx-2; rrx <= rx + 2; rrx ++) {
//                                for (int rrz = rz - 3; rrz <= rz +3; rrz ++) {
//                                    for (int y = 66; y <= 73; y++) {
//                                        int i = rrx + rrz * wid + y * wid * len;
//                                        if (rrx >= wid) continue;
//                                        if (rrz >= len) continue;
//                                        if (rrx < 0) continue;
//                                        if (rrz < 0) continue;

//                                        if (Math.abs(rrx - rx) == 2 || y >= 72 || y < 69) {
//                                            blocks[i] = (byte) 153;
//                                            meta[i] = 14;
//                                        }

//                                        if (Math.abs(rrz - rz) <= 1 && Math.abs(rrx - rx) <= 1 && (y >= 69 && y <= 72)) {
//                                            blocks[i] = (byte) 19;
//                                            meta[i] = 14;
//                                        }
//                                    }
//                                }
//                            }
//                        } else {
//                            // going in X dir
//                            for (int rrx = rx-3; rrx <= rx + 3; rrx ++) {
//                                for (int rrz = rz - 2; rrz <= rz +2; rrz ++) {
//                                    for (int y = 66; y <= 73; y++) {
//                                        int i = rrx + rrz * wid + y * wid * len;
//                                        if (rrx >= wid) continue;
//                                        if (rrz >= len) continue;
//                                        if (rrx < 0) continue;
//                                        if (rrz < 0) continue;

//                                        if (Math.abs(rrz - rz) == 2 || y >= 72 || y < 69) {
//                                            blocks[i] = (byte) 153;
//                                            meta[i] = 15;
//                                        }

//                                        if (Math.abs(rrz - rz) <= 1 && Math.abs(rrx - rx) <= 1 && (y >= 69 && y <= 72)) {
//                                            blocks[i] = (byte) 19;
//                                            meta[i] = 15;
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                    }
//                }
//                compound.putByteArray("Blocks", blocks);
//                compound.putByteArray("Data", meta);

//                String schm = FeatureCollectDungeonRooms.nbttostring("Schematic", compound);
//                jsonObject.remove("schematic");
//                jsonObject.addProperty("schematic", schm);

//                JsonWriter writer = new JsonWriter(new OutputStreamWriter(Files.newOutputStream(new File(outdir, f.getName()).toPath())));
//                gson.toJson(jsonObject, writer);
//                writer.flush();
//                writer.close();

//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//        }
    }


    @DGCommand("dgdebug removedoorschematic {file}")
    public void removedoorsSchematic(@CommandParam(value = "file", stringType = CommandParam.EnumStringType.GREEDY) String file) throws Exception {
        // TODO: processes the room collector's .dgrun files (1.8.9 schematics), commented out with the collector (D130)
//        File fileRoot = Main.getConfigDir();
//        File dir = new File(fileRoot, "schematics");

//        File outdir = new File(fileRoot, "schematics");


////        Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);

//        File f = new File(dir, file);
//            try (FileInputStream fis = new FileInputStream(f)){
//                CompoundTag compound = NbtIo.readCompressed(fis);
//                byte[] blocks = compound.getByteArray("Blocks").orElse(new byte[0]);
//                byte[] meta = compound.getByteArray("Data").orElse(new byte[0]);
//                int shape = 1;
//                int len = compound.getShortOr("Length", (short) 0);
//                int wid = compound.getShortOr("Width", (short) 0);
//                // formula y *len*width + z * width + x

//                for (int x = 0; x <= 11; x ++) {
//                    for (int z = 0; z <= 11; z++) {
//                        if ((x % 2 == 1) == (z % 2 == 1)) continue;

//                        int rx = x * 16;
//                        int rz = z * 16;

//                        if (rx >= wid+6) continue;
//                        if (rz >= len+6) continue;

//                        if (x % 2 == 1) {
//                            if (z == 0) {
//                            } else if ((shape >>(((z/2)-1) *4 +(x/2)) & 0x1) > 0 &&
//                                    (shape >>(((z/2)) *4 +(x/2)) & 0x1) > 0) {
//                                continue;
//                            }
//                        } else {
//                            if (x == 0) {
//                            } else if ((shape >>((z/2) *4 +(x/2) - 1) & 0x1) > 0 &&
//                                    (shape >>((z/2) *4 +(x/2)) & 0x1) > 0) {
//                                continue;
//                            }
//                        }

//                        int f1 = 13;
//                        // paste the one with TERRACOTA or COAL or MORE AIR INSIDE
//                        for (int rrx = rx-1; rrx <= rx + 1; rrx ++) {
//                            for (int rrz = rz - 1; rrz <= rz +1; rrz ++) {
//                                for (int y = 69; y <= 72; y++) {
//                                    int i = rrx + rrz * wid + y * wid * len;
//                                    if (rrx >= wid) continue;
//                                    if (rrz >= len) continue;
//                                    if (rrx < 0) continue;
//                                    if (rrz < 0) continue;

//                                    if (blocks[i] == 0 || blocks[i] == (byte)173 || (blocks[i] == (byte)159 && meta[i] == 14)) {
//                                    } else {
//                                        f1 = 0;
//                                    }
//                                }
//                            }
//                        }

//                        if (f1 < 12) continue;

//                        if (x % 2 == 1) {
//                            // going in Z dir
//                            for (int rrx = rx-2; rrx <= rx + 2; rrx ++) {
//                                for (int rrz = rz - 3; rrz <= rz +3; rrz ++) {
//                                    for (int y = 66; y <= 73; y++) {
//                                        int i = rrx + rrz * wid + y * wid * len;
//                                        if (rrx >= wid) continue;
//                                        if (rrz >= len) continue;
//                                        if (rrx < 0) continue;
//                                        if (rrz < 0) continue;

//                                        if (Math.abs(rrx - rx) == 2 || y >= 72 || y < 69) {
//                                            blocks[i] = (byte) 153;
//                                            meta[i] = 14;
//                                        }

//                                        if (Math.abs(rrz - rz) <= 1 && Math.abs(rrx - rx) <= 1 && (y >= 69 && y <= 72)) {
//                                            blocks[i] = (byte) 19;
//                                            meta[i] = 14;
//                                        }
//                                    }
//                                }
//                            }
//                        } else {
//                            // going in X dir
//                            for (int rrx = rx-3; rrx <= rx + 3; rrx ++) {
//                                for (int rrz = rz - 2; rrz <= rz +2; rrz ++) {
//                                    for (int y = 66; y <= 73; y++) {
//                                        int i = rrx + rrz * wid + y * wid * len;
//                                        if (rrx >= wid) continue;
//                                        if (rrz >= len) continue;
//                                        if (rrx < 0) continue;
//                                        if (rrz < 0) continue;

//                                        if (Math.abs(rrz - rz) == 2 || y >= 72 || y < 69) {
//                                            blocks[i] = (byte) 153;
//                                            meta[i] = 15;
//                                        }

//                                        if (Math.abs(rrz - rz) <= 1 && Math.abs(rrx - rx) <= 1 && (y >= 69 && y <= 72)) {
//                                            blocks[i] = (byte) 19;
//                                            meta[i] = 15;
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                    }
//                }
//                compound.putByteArray("Blocks", blocks);
//                compound.putByteArray("Data", meta);


//                OutputStream outputStream = Files.newOutputStream(new File(outdir, "fixed-"+f.getName()).toPath());

//                NbtIo.writeCompressed(compound, outputStream);

//                outputStream.flush();
//                outputStream.close();

//            } catch (Exception e) {
//                e.printStackTrace();
//            }

    }


    @DGCommand("dgdebug nodupeprocess")
    public void removedupe() throws Exception  {
        // TODO: processes the room collector's .dgrun files (1.8.9 schematics), commented out with the collector (D130)

//        File fileRoot = Main.getConfigDir();
//        File dir = new File(fileRoot, "grouped");
//        File outdir = new File(fileRoot, "grouped2");

//        Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);

//        while (fileIter.hasNext()) {
//            try {
//                File f = fileIter.next();
//                Gson gson = new Gson();
//                JsonObject jsonObject = gson.fromJson(IOUtils.toString(f.toURI()), JsonObject.class);


//                CompoundTag compound = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(
//                        jsonObject.get("schematic").getAsString()
//                )));
//                byte[] blocks = compound.getByteArray("Blocks").orElse(new byte[0]);
//                byte[] meta = compound.getByteArray("Data").orElse(new byte[0]);

//                JsonArray jsonElements = new JsonArray();
//                Set<String> updated = new HashSet<>();
//                for (JsonElement _blockupdates : jsonObject.getAsJsonArray("blockupdates")) {
//                    JsonObject blockupdates = _blockupdates.getAsJsonObject();
//                    JsonArray realUpdatedBlocks = new JsonArray();
//                    for (JsonElement updatedBlocks : blockupdates.getAsJsonArray("updatedBlocks")) {
//                        JsonArray blockData = updatedBlocks.getAsJsonArray();
//                        int x = blockData.get(0).getAsInt() - jsonObject.get("minX").getAsInt();
//                        int y = blockData.get(1).getAsInt();
//                        int z = blockData.get(2).getAsInt() - jsonObject.get("minZ").getAsInt();
//                        String block = blockData.get(3).getAsString().split(":")[0];

//                        if (updated.contains(x+":"+y+":"+z+":"+block)) continue;
//                        updated.add(x+":"+y+":"+z+":"+block);
//                        realUpdatedBlocks.add(blockData);
//                    }

//                    if (realUpdatedBlocks.size() > 0) {
//                        blockupdates.remove("updatedBlocks");
//                        blockupdates.add("updatedBlocks", realUpdatedBlocks);
//                        jsonElements.add(blockupdates);
//                    }
//                }

//                jsonObject.remove("blockupdates");
//                jsonObject.add("blockupdates", jsonElements);

//                JsonWriter writer = new JsonWriter(new OutputStreamWriter(Files.newOutputStream(new File(outdir, f.getName()).toPath())));
//                gson.toJson(jsonObject, writer);
//                writer.flush();
//                writer.close();
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//        }

    }

    @DGCommand("dgdebug groupunknowns")
    public void groupunknowns() throws Exception {
        // TODO: processes the room collector's .dgrun files (1.8.9 schematics), commented out with the collector (D130)

//        File fileRoot = Main.getConfigDir();
//        File dir = new File(fileRoot, "compressed");
//        File outdir = new File(fileRoot, "unk_grouped");
//        Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);

//        while (fileIter.hasNext()) {
//            try {
//                File f = fileIter.next();
//                if (!f.getParentFile().getName().startsWith("The")) continue;
//                Gson gson = new Gson();
//                JsonObject jsonObject = gson.fromJson(IOUtils.toString(f.toURI()), JsonObject.class);
//                if (jsonObject == null) continue;
//                if (!jsonObject.get("uuid").getAsString().equalsIgnoreCase(jsonObject.get("name").getAsString())) {
//                    continue;
//                }
//                System.out.println("Processing: " + f.getCanonicalPath());
//                int color = jsonObject.get("color").getAsInt();
//                int size = jsonObject.get("shape").getAsInt();
//                if (size != 1) continue;
//                if (color == 18) {
//                    // red
//                    File target = new File(outdir, "blood/"+jsonObject.get("dungeon").getAsString());
//                    target.mkdirs();
//                    Files.copy(f.toPath(), new File(target, f.getName()).toPath());
//                } else if (color == 30) {
//                    // ent
//                    File target = new File(outdir, "entrance/"+jsonObject.get("dungeon").getAsString());
//                    target.mkdirs();
//                    Files.copy(f.toPath(), new File(target, f.getName()).toPath());
//                } else if (color == 74) {
//                    // miniboss
//                    File target = new File(outdir, "miniboss/"+jsonObject.get("dungeon").getAsString());
//                    target.mkdirs();
//                    Files.copy(f.toPath(), new File(target, f.getName()).toPath());
//                } else if (color == 63) {
//                    // smth i haven't visited yeet
//                    // check

//                    CompoundTag compound = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(
//                            jsonObject.get("schematic").getAsString()
//                    )));
//                    byte[] blocks = compound.getByteArray("Blocks").orElse(new byte[0]);
//                    byte[] meta = compound.getByteArray("Data").orElse(new byte[0]);

//                    int len = compound.getShortOr("Length", (short) 0);
//                    int wid = compound.getShortOr("Width", (short) 0);

//                    int air = 0;
//                    for (int i = 1; i <= 31; i++) {
//                        if (blocks[1 + i * wid + 70 * wid * len] == 0)
//                            air++;
//                        if (blocks[1 + i * wid + 70 * wid * len] == (byte)173)
//                            air += 3;
//                        if (blocks[31 + i * wid + 70 * wid * len] == 0)
//                            air++;
//                        if (blocks[31 + i * wid + 70 * wid * len] == (byte)173)
//                            air += 3;
//                        if (blocks[i + 1 * wid + 70 * wid * len] == 0)
//                            air++;
//                        if (blocks[i + 1 * wid + 70 * wid * len] == (byte)173)
//                            air += 3;
//                        if (blocks[i + 31 * wid + 70 * wid * len] == 0)
//                            air++;
//                        if (blocks[i + 31 * wid + 70 * wid * len] == (byte)173)
//                            air += 3;
//                    }
//                    if (air == 3) {

//                        File target = new File(outdir, "rare/"+jsonObject.get("dungeon").getAsString());
//                        target.mkdirs();
//                        Files.copy(f.toPath(), new File(target, f.getName()).toPath());
//                    } else {

//                        File target = new File(outdir, "uhhwaht/"+jsonObject.get("dungeon").getAsString());
//                        target.mkdirs();
//                        Files.copy(f.toPath(), new File(target, f.getName()).toPath());
//                    }
//                } else {
//                    File target = new File(outdir, "uhhwaht/"+jsonObject.get("dungeon").getAsString());
//                    target.mkdirs();
//                    Files.copy(f.toPath(), new File(target, f.getName()).toPath());
//                }
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//        }
    }
    @DGCommand("dgdebug groupprocess")
    public void groupprocess() throws Exception {
        // TODO: processes the room collector's .dgrun files (1.8.9 schematics), commented out with the collector (D130)
//        // This take about 7m to complete.  :30:35 to 39:19 -> Around 9min.
//        File fileRoot = Main.getConfigDir();
//        File dir = new File(fileRoot, "compressed");
//        File outdir = new File(fileRoot, "grouped");
//        Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);

//        Map<String, JsonObject> roomMapping = new HashMap<>();

//        while (fileIter.hasNext()) {
//            try {
//                File f = fileIter.next();
//                Gson gson = new Gson();
//                JsonObject jsonObject = gson.fromJson(IOUtils.toString(f.toURI()), JsonObject.class);
//                if (jsonObject == null) continue;
//                System.out.println("Processing: " + f.getCanonicalPath());
//                if (jsonObject.get("uuid").getAsString().equalsIgnoreCase(jsonObject.get("name").getAsString())) {
//                    continue;
//                }


//                CompoundTag compound = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(
//                        jsonObject.get("schematic").getAsString()
//                )));
//                byte[] blocks = compound.getByteArray("Blocks").orElse(new byte[0]);
//                byte[] meta = compound.getByteArray("Data").orElse(new byte[0]);
//                // to get

//                JsonArray jsonElements = new JsonArray();
//                Set<String> updated = new HashSet<>();
//                boolean chestpopulated = false;
//                for (JsonElement _blockupdates : jsonObject.getAsJsonArray("blockupdates")) {
//                    JsonObject blockupdates = _blockupdates.getAsJsonObject();
//                    JsonArray realUpdatedBlocks = new JsonArray();
//                    for (JsonElement updatedBlocks : blockupdates.getAsJsonArray("updatedBlocks")) {
//                        JsonArray blockData = updatedBlocks.getAsJsonArray();
//                        int x = blockData.get(0).getAsInt() - jsonObject.get("minX").getAsInt();
//                        int y = blockData.get(1).getAsInt();
//                        int z = blockData.get(2).getAsInt() - jsonObject.get("minZ").getAsInt();
//                        String block = blockData.get(3).getAsString().split(":")[0];

//                        int index = x + (y * compound.getShortOr("Length", (short) 0) + z) * compound.getShortOr("Width", (short) 0);
//                        if (index >= blocks.length) continue;
//                        if (index < 0) continue;
//                        String worldBlock = (blocks[index] & 0xFF)+"";
//                        if (block.equals(worldBlock)) continue;
//                        if (updated.contains(x+":"+y+":"+z+":"+block)) continue;
//                        if (block.equals("0") && blockupdates.getAsJsonArray("updatedBlocks").size() < 3) continue;
//                        if (block.equals("0") && blockupdates.getAsJsonArray("updatedBlocks").size() > 800) continue;
//                        if (block.equals("148")) continue; // trap plate
//                        if (x == 0 || z == 0 && (y < 66 || y > 73)) continue;
//                        if (x >=  compound.getShortOr("Width", (short) 0) || z >=  compound.getShortOr("Length", (short) 0)) continue;
//                        if (block.equals("45")) continue; // bricks... mages do be like..
//                        if (block.equals("79")) continue; // ice... apparently some1 uses frostworker
//                        updated.add(x+":"+y+":"+z+":"+block);
//                        realUpdatedBlocks.add(blockData);
//                        // redstone bloc / chest  / lever / tripwire / tripwire hook / button / trapped chest
//                        if (block.equals("152") || block.equals("54") || block.equals("69") || block.equals("132") || block.equals("131") || block.equals("77") || block.equals("146")) {
//                            blocks[index] = (byte) Integer.parseInt(block);
//                            meta[index] = (byte) Integer.parseInt(blockData.get(3).getAsString().split(":")[1]);
//                            chestpopulated = true;
//                        }
//                    }
//                    if (realUpdatedBlocks.size() > 0) {
//                        blockupdates.remove("updatedBlocks");
//                        blockupdates.add("updatedBlocks", realUpdatedBlocks);
//                        jsonElements.add(blockupdates);
//                    }
//                }
//                jsonObject.remove("blockupdates");
//                jsonObject.add("blockupdates", jsonElements);


//                if (chestpopulated) {
//                    compound.putByteArray("Blocks", blocks);
//                    compound.putByteArray("Data", meta);

//                    String schm = FeatureCollectDungeonRooms.nbttostring("Schematic", compound);
//                    jsonObject.remove("schematic");
//                    jsonObject.addProperty("schematic", schm);
//                }

//                DungeonRoomInfo dungeonRoomInfo = DungeonRoomInfoRegistry.getByUUID(UUID.fromString(jsonObject.get("uuid").getAsString()));

//                if (!roomMapping.containsKey(jsonObject.get("uuid").getAsString())) {
//                    roomMapping.put(jsonObject.get("uuid").getAsString(), jsonObject);
//                } else {
//                    // MERGE BLOCK UPDATES!
//                    JsonObject originalRoomMapping = roomMapping.get(jsonObject.get("uuid").getAsString());
//                    int originalRot = originalRoomMapping.get("rot").getAsInt();
//                    JsonArray toMergeInto = originalRoomMapping.getAsJsonArray("blockupdates");
//                    int thisRot = jsonObject.get("rot").getAsInt();


//                    CompoundTag compound2 = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(
//                            originalRoomMapping.get("schematic").getAsString()
//                    )));
//                    byte[] blocks2 = compound2.getByteArray("Blocks").orElse(new byte[0]);
//                    byte[] meta2 = compound2.getByteArray("Data").orElse(new byte[0]);
//                    int len = compound.getShortOr("Length", (short) 0);
//                    int wid = compound.getShortOr("Width", (short) 0);

//                    boolean changed = false;

//                    for (JsonElement _blockUpdates : jsonElements) {
//                        JsonObject blockUpdate = _blockUpdates.getAsJsonObject();
//                        JsonArray transformedUpdatedBlocks = new JsonArray();
//                        for (JsonElement updatedBlocks : blockUpdate.getAsJsonArray("updatedBlocks")) {
//                            JsonArray blockData = updatedBlocks.getAsJsonArray();

//                            int x = blockData.get(0).getAsInt();
//                            int y = blockData.get(1).getAsInt();
//                            int z = blockData.get(2).getAsInt();
//                            String block = blockData.get(3).getAsString();

//                            x -= jsonObject.get("minX").getAsInt();
//                            z -= jsonObject.get("minZ").getAsInt();
//                            for (int i = 0; i < (thisRot - originalRot) + 4; i++) {
//                                int tempX = x;
//                                x = -z;
//                                z = tempX;
//                                if (i % 2 == 0) {
//                                    x += dungeonRoomInfo.getBlocks()[0].length - 1; // + Z
//                                } else {
//                                    x += dungeonRoomInfo.getBlocks().length - 1; // + X
//                                }
//                            }
//                            x += originalRoomMapping.get("minX").getAsInt();
//                            z += originalRoomMapping.get("minZ").getAsInt();
//                            JsonArray brueuru = new JsonArray();
//                            brueuru.add(new JsonPrimitive(x));
//                            brueuru.add(new JsonPrimitive(y));
//                            brueuru.add(new JsonPrimitive(z));
//                            brueuru.add(new JsonPrimitive(block));

//                            transformedUpdatedBlocks.add(brueuru);

//                            if (block.startsWith("152:") || block.startsWith("54:") || block.startsWith("69:") || block.startsWith("132:") || block.startsWith("131:") || block.startsWith("77:") || block.startsWith("146:")) {
//                                int i = x - originalRoomMapping.get("minX").getAsInt() + (z - originalRoomMapping.get("minZ").getAsInt()) * wid + y * wid * len;
//                                if (x - originalRoomMapping.get("minX").getAsInt() < 0 || z - originalRoomMapping.get("minZ").getAsInt() < 0 || y < 0 || x - originalRoomMapping.get("minX").getAsInt() >= wid || z - originalRoomMapping.get("minZ").getAsInt() >= len || y >= 256) continue;

//                                blocks2[i] = (byte) Integer.parseInt(block.split(":")[0]);
//                                meta2[i] = (byte) Integer.parseInt(block.split(":")[1]);
//                                changed = true;
//                            }
//                        }
//                        blockUpdate.remove("updatedBlocks");
//                        blockUpdate.add("updatedBlocks", transformedUpdatedBlocks);
//                        toMergeInto.add(blockUpdate);
//                    }

//                    // PREFER MOAR BLOCKS!!

//                    if (originalRot == thisRot) {

//                        // formula y *len*width + z * width + x

//                        for (int x = 0; x <= 11; x ++) {
//                            for (int z = 0; z <= 11; z++) {
//                                if ((x % 2 == 1) == (z % 2 == 1)) continue;

//                                int rx = x * 16;
//                                int rz = z * 16;

//                                if (rx >= wid+6) continue;
//                                if (rz >= len+6) continue;

//                                int f1 = 0, s1 = 0, mismatch = 0;
//                                // paste the one with TERRACOTA or COAL or MORE AIR INSIDE
//                                for (int rrx = rx-1; rrx <= rx + 1; rrx ++) {
//                                    for (int rrz = rz - 1; rrz <= rz +1; rrz ++) {
//                                        for (int y = 69; y <= 72; y++) {
//                                            int i = rrx + rrz * wid + y * wid * len;
//                                            if (rrx >= wid) continue;
//                                            if (rrz >= len) continue;
//                                            if (rrx < 0) continue;
//                                            if (rrz < 0) continue;

//                                            if (blocks[i] == 0 || blocks[i] == (byte)173 || (blocks[i] == (byte)159 && meta[i] == 14)) {
//                                                f1 ++;
//                                            }
//                                            if (blocks2[i] == 0 || blocks2[i] == (byte)173 || (blocks2[i] == (byte)159 && meta2[i] == 14)) {
//                                                s1 ++;
//                                            }
//                                            if (blocks[i] != blocks2[i]) mismatch++;
//                                        }
//                                    }
//                                }

//                                if (mismatch == 0) continue;

//                                if (f1 > s1) {
//                                    for (int rrx = rx-3; rrx <= rx + 3; rrx ++) {
//                                        for (int rrz = rz - 3; rrz <= rz +3; rrz ++) {
//                                            for (int y = 66; y <= 73; y++) {
//                                                if (rrx >= wid) continue;
//                                                if (rrz >= len) continue;
//                                                if (rrx < 0) continue;
//                                                if (rrz < 0) continue;

//                                                int i = rrx + rrz * wid + y * wid * len;
//                                                blocks2[i] = blocks[i];
//                                                meta2[i] = meta[i];
//                                            }
//                                        }
//                                    }
//                                    changed = true;
//                                }
//                            }
//                        }
//                    }
//                    if (changed) {
//                        compound2.putByteArray("Blocks", blocks2);
//                        compound2.putByteArray("Data", meta2);

//                        String schm = FeatureCollectDungeonRooms.nbttostring("Schematic", compound2);
//                        originalRoomMapping.remove("schematic");
//                        originalRoomMapping.addProperty("schematic", schm);
//                    }

//                }
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//        }


//        for (Map.Entry<String, JsonObject> stringJsonObjectEntry : roomMapping.entrySet()) {
//            Gson gson = new Gson();
//            JsonWriter writer = new JsonWriter(new OutputStreamWriter(Files.newOutputStream(new File(outdir, stringJsonObjectEntry.getKey()+":"+ stringJsonObjectEntry.getValue().get("name").getAsString() +".dgrun").toPath())));
//            gson.toJson(stringJsonObjectEntry.getValue(), writer);
//            writer.flush();
//            writer.close();
//        }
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

    @DGCommand("dgdebug process")
    public void processCommand1() {
        File fileRoot = Main.getConfigDir();
        File dir = new File(fileRoot, "processorinput");
        File outsecret = new File(fileRoot, "processoroutsecret");
        CBORMapper cborMapper = new CBORMapper();
        for (File f : dir.listFiles()) {
            if (!f.getName().endsWith(".roomdata.cbor")) {
                continue;
            }

            try {
                DungeonRoomInfo dri = cborMapper.readValue(f, DungeonRoomInfo.class);
                dri.setUserMade(false);
                cborMapper.writeValue(new File(outsecret, dri.getUuid().toString() + ".roomdata.cbor"), dri);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @DGCommand("dgdebug check2")
    public void check2command() {
        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
            if (!dungeonRoomInfo.hasSchematic()) {
                System.out.println("world null for " + dungeonRoomInfo.getName());
                continue;
            }
            for (DungeonMechanicData value : dungeonRoomInfo.getMechanics().values()) {
                if (value instanceof DungeonSecretEssenceState.DungeonSecretEssenceData) {
                    OffsetPoint offsetPoint = ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint();
                    if (!(dungeonRoomInfo.getBlock(offsetPoint, 0).getBlock() instanceof AbstractSkullBlock)) {
                        System.out.println("setblock "+offsetPoint+" to skul on "+dungeonRoomInfo.getName());
                        dungeonRoomInfo.setBlock(offsetPoint, Blocks.PLAYER_HEAD.defaultBlockState());
                    }
                } else if (value instanceof DungeonRedstoneKeyState.DungeonRedstoneKeyData) {
                    OffsetPoint offsetPoint = ((DungeonRedstoneKeyState.DungeonRedstoneKeyData) value).getSecretPoint();
                    if (!(dungeonRoomInfo.getBlock(offsetPoint, 0).getBlock() instanceof AbstractSkullBlock)) {
                        System.out.println("setblock "+offsetPoint+" to skul on "+dungeonRoomInfo.getName());
                        dungeonRoomInfo.setBlock(offsetPoint, Blocks.PLAYER_HEAD.defaultBlockState());
                    }
                } else if (value instanceof DungeonWizardCrystalState.DungeonWizardCrystalData) {
                    OffsetPoint offsetPoint = ((DungeonWizardCrystalState.DungeonWizardCrystalData) value).getSecretPoint();
                        if (!(dungeonRoomInfo.getBlock(offsetPoint, 0).getBlock() instanceof AbstractSkullBlock)) {
                            System.out.println("setblock "+offsetPoint+" to skul on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.PLAYER_HEAD.defaultBlockState());
                        }
                } else if (value instanceof DungeonSecretChestState.DungeonSecretChestData) {
                    OffsetPoint offsetPoint = ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint();
                        if (!dungeonRoomInfo.getBlock(offsetPoint, 0).is(Blocks.CHEST)) {
                            System.out.println("setblock "+offsetPoint+" to chest on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.CHEST.defaultBlockState());
                        }
                } else if (value instanceof DungeonOnewayLeverState.DungeonOnewayLeverData) {
                    OffsetPoint offsetPoint = ((DungeonOnewayLeverState.DungeonOnewayLeverData) value).getLeverPoint();
                        if (!dungeonRoomInfo.getBlock(offsetPoint, 0).is(Blocks.LEVER)) {
                            System.out.println("setblock "+offsetPoint+" to lever on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.CEILING).setValue(LeverBlock.FACING, Direction.WEST));
                        }
                } else if (value instanceof DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) {
                    OffsetPoint offsetPoint = ((DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) value).getSecretPoint();
                        if (!dungeonRoomInfo.getBlock(offsetPoint, 0).is(Blocks.CHEST)) {
                            System.out.println("setblock "+offsetPoint+" to chest on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.CHEST.defaultBlockState());
                        }
                    OffsetPoint offsetPoint2 = ((DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) value).getSecretPoint2();
                        if (!dungeonRoomInfo.getBlock(offsetPoint2, 0).is(Blocks.CHEST)) {
                            System.out.println("setblock "+offsetPoint2+" to chest on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint2, Blocks.CHEST.defaultBlockState());
                        }
                }
            }
        }
    }
    @DGCommand("dgdebug check")
    public void checkCommand() {
        File fileroot = new File(Main.getConfigDir(), "processorinput");
        CBORMapper cborMapper = new CBORMapper();
        for (File f : fileroot.listFiles()) {
            if (!f.getName().endsWith(".roomdata.cbor")) {
                continue;
            }
            try {
                DungeonRoomInfo dri = cborMapper.readValue(f, DungeonRoomInfo.class);
                System.out.println("Starting at " + dri.getName() + " - " + dri.getUuid());
                for (Map.Entry<String, DungeonMechanicData> value2 : dri.getMechanics().entrySet()) {
                    DungeonMechanicData value = value2.getValue();
                    if ((value instanceof DungeonSecretEssenceState.DungeonSecretEssenceData) && ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint().getY() == 0) {
                        OffsetPoint offsetPoint = ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint();
                        if (dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                            dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                            System.out.println("Fixing " + value2.getKey() + " - as secret " + value.getClass().getSimpleName() + " - at " + ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint());
                        }
                    } else  if ((value instanceof DungeonSecretChestState.DungeonSecretChestData) && ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint().getY() == 0) {
                        OffsetPoint offsetPoint = ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint();
                        if (dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                            dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                            System.out.println("Fixing " + value2.getKey() + " - as secret " + value.getClass().getSimpleName() + " - at " + ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint());
                        }
                    } else if (value instanceof DungeonOnewayDoorState.DungeonOnewayDoorData) {
                        for (OffsetPoint offsetPoint : ((DungeonOnewayDoorState.DungeonOnewayDoorData) value).getSecretPoint().getOffsetPointList()) {
                            if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                System.out.println("Fixing " + value2.getKey() + " - o-door - at " + offsetPoint);
                            }
                        }
                    } else if (value instanceof DungeonDoorState.DungeonDoorData) {
                        for (OffsetPoint offsetPoint : ((DungeonDoorState.DungeonDoorData) value).getSecretPoint().getOffsetPointList()) {
                            if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                System.out.println("Fixing " + value2.getKey() + " - door - at " + offsetPoint);
                            }
                        }
                    } else if (value instanceof DungeonBreakableWallState.DungeonBreakableWallData) {
                        for (OffsetPoint offsetPoint : ((DungeonBreakableWallState.DungeonBreakableWallData) value).getSecretPoint().getOffsetPointList()) {
                            if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                System.out.println("Fixing " + value2.getKey() + " - wall - at " + offsetPoint);
                            }
                        }
                    } else if (value instanceof DungeonTombState.DungeonTombData) {
                        for (OffsetPoint offsetPoint : ((DungeonTombState.DungeonTombData) value).getSecretPoint().getOffsetPointList()) {
                            if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                System.out.println("Fixing " + value2.getKey() + " - crypt - at " + offsetPoint);
                            }
                        }
                    }
                }
                cborMapper.writeValue(f, dri);
            } catch (Exception e) {
                e.printStackTrace();
            }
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
            File f = Main.getConfigDir();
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

    @DGCommand("dgdebug requeststaticresource {uuid}")
    public void requestStaticResource(String uuid) {
        UUID uid = UUID.fromString(uuid);
        StaticResourceCache.INSTANCE.getResource(uid).thenAccept(a -> {
            ChatTransmitter.addToQueue(Component.literal(a.getResourceID() + ": " + a.getValue() + ": " + a.isExists()));
        });
    }

    // TODO: room editor is not in the first 26.1 build
//    @DGCommand("dgdebug transferschematic {ignoreAir}")
//    public void transferSchematic(boolean ignoreAir) {
//        FeatureRegistry.ADVANCED_ROOMEDIT.overwrite(ignoreAir);
//        ChatTransmitter.sendDebugChat("TRANSFERRED SCHEMATIC");
//    }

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
        new Thread(DungeonsGuide.THREAD_GROUP, () -> {
            Minecraft.getInstance().execute(() -> {
                Minecraft.getInstance().setScreen(adapter);
            });
        }).start();
    }

    @DGCommand("dgdebug convertroomdata")
    public void convertRoomDataCommand() {
        try {
            File out = new File(Main.getConfigDir(), "convertedroomdata");
            BlockState[] table = RoomDataConverter.buildLegacyTable();
            RoomDataConverter.writeTable(table, new File(out, "legacy_blocks.json"));
            for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
                RoomDataConverter.convert(dungeonRoomInfo, table);
            }
            DungeonRoomInfoRegistry.saveAll(new File(out, "roomdata"));
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fConverted room data to " + out.getAbsolutePath()));
        } catch (Exception e) {
            e.printStackTrace();
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §cRoom data conversion failed: " + e));
        }
    }

    @DGCommand("dgdebug processroomcollection")
    public void processRoomCollectionCommand() {
        File[] dirs = new File(Main.getConfigDir(), "roomcollection").listFiles(File::isDirectory);
        if (dirs == null) {
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §cNo roomcollection folder"));
            return;
        }
        File out = new File(Main.getConfigDir(), "processedroomdata");
        File legacy = new File(Main.getConfigDir(), "roomdata-legacy");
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
            File out = new File(Main.getConfigDir(), "upgradedroomdata");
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
            if (mc.screen != null) capture.addProperty("screen", mc.screen.getTitle().getString());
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

            File dir = new File(Main.getConfigDir(), "itemcapture");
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

            File dir = new File(Main.getConfigDir(), "sidebarcapture");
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

            File dir = new File(Main.getConfigDir(), "tablistcapture");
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
