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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor;

import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderHUDEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.LivingTickEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.LivingDeathEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ScreenRenderEvent;

import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicState;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.SkyblockStatus;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonActionContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.ISecret;
import kr.syeyoung.dungeonsguide.mod.pathfinding.abilitysetting.AlgorithmSetting;
import kr.syeyoung.dungeonsguide.mod.pathfinding.preset.RoomPreset;
import kr.syeyoung.dungeonsguide.mod.pathfinding.world.CoordinateMapBackedPathfindWorld;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.events.impl.BlockUpdateEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.KeyBindPressedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.PlayerInteractEntityEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.Items;
import net.minecraft.util.*;
import org.apache.commons.lang3.tuple.Pair;
import kr.syeyoung.dungeonsguide.mod.events.impl.PlayerInteractEvent;

import java.awt.*;
import java.util.*;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.chat.ChatProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

public class GeneralRoomProcessor implements RoomProcessor {

    @Getter
    private CoordinateMapBackedPathfindWorld pathfinderWorld;

    @Getter
    @Setter
    private DungeonRoom dungeonRoom;
    public GeneralRoomProcessor(DungeonRoom dungeonRoom) {
        this.dungeonRoom = dungeonRoom;

        roomPreset = dungeonRoom.getContext().getPreset().getRoomPreset(dungeonRoom.getDungeonRoomInfo().getUuid());
        algorithmSetting = roomPreset.getEffectiveAlgorithmSetting(dungeonRoom.getDungeonRoomInfo());

        // TODO: move pathfiner world to somewhere outside later.
        setupPathfinderWorld();
    }

    private void setupPathfinderWorld() {
        HashSet<BlockPos> poses = new HashSet<>();
        for (DungeonMechanicState value : dungeonRoom.getMechanics().values()) {
            if (value instanceof DungeonTombState) {
                for (OffsetPoint offsetPoint : ((DungeonTombState) value).blockedPoints()) {
                    poses.add(offsetPoint.getBlockPos(dungeonRoom));
                }
            } else if (value instanceof DungeonBreakableWallState) {
                for (OffsetPoint offsetPoint : ((DungeonBreakableWallState) value).blockedPoints()) {
                    poses.add(offsetPoint.getBlockPos(dungeonRoom));
                }
            }
        }
        pathfinderWorld = new CoordinateMapBackedPathfindWorld(dungeonRoom.getCoordinateMap(), algorithmSetting, dungeonRoom.getRoomBounds(), poses);
    }


    @Override
    public void tick() {
        for (DungeonMechanicState value : dungeonRoom.getMechanics().values()) {
            if (value instanceof ISecret) ((ISecret) value).tick(dungeonRoom);
        }
    }

    @Override
    public void drawScreen(RenderHUDEvent event) {
        if (FeatureRegistry.ADVANCED_ROOMEDIT.isEnabled() && FeatureRegistry.DEBUG.isEnabled()) {
            if (!(Minecraft.getInstance().hitResult instanceof EntityHitResult)) return;
            Entity en = ((EntityHitResult) Minecraft.getInstance().hitResult).getEntity();

            if (DungeonActionContext.getSpawnLocation().containsKey(en.getId())) {
                event.context.drawString("Spawned at " + DungeonActionContext.getSpawnLocation().get(en.getId()), Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2, Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2, 0xFFFFFFFF, false);
            }
        }
    }

    @Override
    public void drawWorld(RenderWorldEvent event) {
        if (FeatureRegistry.DEBUG.isEnabled() && (EditingContext.getEditingContext() != null && EditingContext.getEditingContext().getWorldInteraction() == null)) {
            for (Map.Entry<String, DungeonMechanicState> value : dungeonRoom.getMechanics().entrySet()) {
                if (value.getValue() == null) continue;
                value.getValue().highlight(event.container, new Color(0,255,255,50), value.getKey(), event.partialTicks);
            }
        }
    }

    private static final ComponentMatcher SEARCHED_CHEST = ComponentMatcher.compile("^§cThis chest has already been searched!$");
    private static final ComponentMatcher REDSTONE_KEY = ComponentMatcher.compile("^§aYou found a Secret Redstone Key!$");
    private static final ComponentMatcher WIZARD_DONE = ComponentMatcher.compile("^§e[NPC] Wizard§f: Oh my lovely crystal ball, mi so happy$");

    @Override
    public void chatReceived(Component chat) {
        if (lastChest != null && SEARCHED_CHEST.matches(chat)) {
            for (DungeonMechanicState mechanic : getDungeonRoom().getMechanics().values()) {
                if (mechanic instanceof DungeonSecretChestState) {
                    DungeonSecretChestState chest = (DungeonSecretChestState) mechanic;
                    if (chest.getSecretPoint().getBlockPos(getDungeonRoom()).equals(lastChest)) {
                        chest.markFound();
                    }
                } else if (mechanic instanceof DungeonSecretDoubleChestState) {
                    DungeonSecretDoubleChestState chest = (DungeonSecretDoubleChestState) mechanic;
                    if (chest.getData().getSecretPoint().getBlockPos(dungeonRoom).equals(lastChest)) {
                        chest.markFound();
                    } else if (chest.getData().getSecretPoint2().getBlockPos(dungeonRoom).equals(lastChest)) {
                        chest.markFound();
                    }
                }
            }
            lastChest = null;
        }
        if (REDSTONE_KEY.matches(chat)) {   
            for (DungeonMechanicState value : getDungeonRoom().getMechanics().values()) {
                if (value instanceof DungeonRedstoneKeyState) {
                    ((DungeonRedstoneKeyState) value).setDidClickOnRedstoneKey(true);
                }
            }
        }
        if (WIZARD_DONE.matches(chat)) {
            for (DungeonMechanicState value : getDungeonRoom().getMechanics().values()) {
                if (value instanceof DungeonWizardState) {
                    ((DungeonWizardState) value).setDidCompleteQuest(true);
                }
            }
        }
    }

    private int stack = 0;
    private long secrets2 = 0;
    @Override
    public void actionbarReceived(Component chat) {
        if (!SkyblockStatus.isOnDungeon()) return;
        if (dungeonRoom.getTotalSecrets() == -1) {
            ChatTransmitter.sendDebugChat(Component.empty().append(chat.copy()).append(" - received"));
        }
        if (!TextUtils.getVisibleText(chat).contains("/")) return;
        BlockPos pos = Minecraft.getInstance().player.blockPosition();

        DungeonContext context = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
        Point pt1 = context.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(pos.offset(2, 0, 2));
        Point pt2 = context.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(pos.offset(-2, 0, -2));
        if (!pt1.equals(pt2)) {
            stack = 0;
            secrets2 = -1;
            return;
        }
        BlockPos pos2 = dungeonRoom.getRoomBounds().getMin().offset(5, 0, 5);

        String text = TextUtils.getVisibleText(chat);
        int secretsIndex = text.indexOf(" Secrets");
        int secrets = 0;
        if (secretsIndex != -1) {
            String before = text.substring(0, secretsIndex).trim();
            String it = before.substring(before.lastIndexOf(' ') + 1);
            secrets = Integer.parseInt(it.split("/")[1]);
        }

        if (secrets2 == secrets) stack++;
        else {
            stack = 0;
            secrets2 = secrets;
        }

        if (stack == 4 && dungeonRoom.getTotalSecrets() != secrets) {
            dungeonRoom.setTotalSecrets(secrets);
            if (FeatureRegistry.DUNGEON_INTERMODCOMM.isEnabled())
                ChatProcessor.sendChatMessage("/pchat $DG-Comm " + pos2.getX() + "/" + pos2.getZ() + " " + secrets);
        }
    }

    @Override
    public boolean readGlobalChat() {
        return false;
    }


    @Override
    public void onPostGuiRender(ScreenRenderEvent.Post event) {

    }

    private static final ComponentMatcher MIMIC = ComponentMatcher.compile("§?Mimic");

    @Override
    public void onEntityUpdate(LivingTickEvent updateEvent) {
        if (updateEvent.entityLiving instanceof ArmorStand &&
                updateEvent.entityLiving.getName() != null &&
                // old: TextUtils.getFormattedText(updateEvent.entityLiving.getName()).contains("Mimic")
                MIMIC.matches(updateEvent.entityLiving.getName()) &&
                !dungeonRoom.getContext().isGotMimic()) {
            dungeonRoom.getContext().setGotMimic(true);
//            ChatProcessor.sendChatMessage("/pc $DG-Mimic");
        }
    }


    private BlockPos lastChest;

    @Override
    public void onInteractBlock(PlayerInteractEvent event) {

        if (event.pos != null) {
            BlockState iBlockState = event.world.getBlockState(event.pos);
            if (iBlockState.is(Blocks.CHEST) || iBlockState.is(Blocks.TRAPPED_CHEST))
                lastChest = event.pos;
        }

        if (event.entityPlayer.getMainHandItem().is(Items.STICK) &&
                FeatureRegistry.ADVANCED_ROOMEDIT.isEnabled() &&
                FeatureRegistry.DEBUG.isEnabled()) {
            EditingContext ec = EditingContext.getEditingContext();
            if (ec != null && ec.getWorldInteraction() != null && event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
                ec.getWorldInteraction().onBlockClicked(event.pos);
            }
            try {
                if (ec != null && event.pos != null && (Minecraft.getInstance().level.getBlockState(event.pos).is(Blocks.SPONGE) || Minecraft.getInstance().level.getBlockState(event.pos).is(Blocks.WET_SPONGE))) {
                    int nextId = 1;
                    while (ec.getRoom().getDungeonRoomInfo().getMechanics().containsKey("ent-" + nextId)) nextId++;
                    DungeonRoomDoor2State.DungeonRoomDoor2Data door2 = new DungeonRoomDoor2State.DungeonRoomDoor2Data();
                    ec.getRoom().getDungeonRoomInfo().getMechanics().put("ent-" + nextId, door2);
                    Direction enumFacing = event.face;
                    enumFacing = enumFacing.getClockWise();
                    for (int x = -1; x <= 1; x++) {
                        for (int y = 0; y < 4; y++) {
                            BlockPos pos = event.pos.offset(enumFacing.getStepX() * x, y, enumFacing.getStepZ() * x);
                            door2.getBlocks().getOffsetPointList().add(new OffsetPoint(dungeonRoom, pos));
                        }
                    }
                    door2.getPfPoint().setPosInWorld(dungeonRoom, event.pos.relative(event.face).relative(event.face));
                    if (ec.getWorldInteraction() == null) {
                        ec.getGuiDungeonRoomEdit().getSep().buildElements();
                    }
                }
            } catch (Exception  e) {e.printStackTrace();}
        }
    }

    @Override
    public void onEntityDeath(LivingDeathEvent deathEvent) {
        if (EditingContext.getEditingContext() != null && EditingContext.getEditingContext().getRoom() == getDungeonRoom()) {
            if (deathEvent.entity instanceof Bat) {
                DungeonSecretBatState.DungeonSecretBatData secret = new DungeonSecretBatState.DungeonSecretBatData();
                secret.setSecretPoint(new OffsetPoint(dungeonRoom,
                        DungeonActionContext.getSpawnLocation().get(deathEvent.entity.getId())
                ));
                EditingContext.getEditingContext().getGuiDungeonRoomEdit().getSep().createNewMechanic("BAT-"+ UUID.randomUUID(), secret);
            }
        }
    }

    @Override
    public void onKeybindPress(KeyBindPressedEvent keyInputEvent) {

    }

    @Override
    public void onInteract(PlayerInteractEntityEvent event) {

    }

    public static final BlockState STONE = Blocks.POLISHED_GRANITE.defaultBlockState();
    @Override
    public void onBlockUpdate(BlockUpdateEvent blockUpdateEvent) {
        for (Pair<BlockPos, BlockState> updatedBlock : blockUpdateEvent.getUpdatedBlocks()) {
            if (updatedBlock.getRight().equals(STONE)) continue;
            pathfinderWorld.resetBlock(updatedBlock.getLeft());
        }
    }

    @Override
    public void chunkUpdate(LevelChunk oldChunk, LevelChunk newChunk) {
        LevelChunkSection[] oldSections = oldChunk.getSections();
        LevelChunkSection[] newSections = newChunk.getSections();
        int baseX = newChunk.getPos().getMinBlockX();
        int baseZ = newChunk.getPos().getMinBlockZ();
        for (int i = 0; i < newSections.length; i++) {
            if (oldSections[i].hasOnlyAir() && newSections[i].hasOnlyAir()) continue;
            int baseY = SectionPos.sectionToBlockCoord(newChunk.getSectionYFromSectionIndex(i));
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState newState = newSections[i].getBlockState(x, y, z);
                        if (oldSections[i].getBlockState(x, y, z) == newState || newState.equals(STONE)) continue;
                        pathfinderWorld.resetBlock(new BlockPos(baseX + x, baseY + y, baseZ + z));
                    }
                }
            }
        }
    }



    @Getter
    private AlgorithmSetting algorithmSetting;
    @Getter
    private RoomPreset roomPreset;


    public static class Generator implements RoomProcessorGenerator<GeneralRoomProcessor> {
        @Override
        public GeneralRoomProcessor createNew(DungeonRoom dungeonRoom) {
            GeneralRoomProcessor defaultRoomProcessor = new GeneralRoomProcessor(dungeonRoom);
            return defaultRoomProcessor;
        }
    }
}
