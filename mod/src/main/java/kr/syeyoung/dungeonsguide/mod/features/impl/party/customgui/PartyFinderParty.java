/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2024  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.features.impl.party.customgui;

import net.minecraft.core.component.DataComponents;
import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import lombok.AllArgsConstructor;
import lombok.Data;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.ArrayList;
import java.util.List;

public class PartyFinderParty {
    public ItemStack itemStack;
    public String leader = "";
    public List<MemberData> members = new ArrayList<>();

    public String note = "";
    public boolean canJoin = true;
    public int requiredDungeonLevel = 0;
    public int requiredClassLevel = 0;

    @Data @AllArgsConstructor
    public static class MemberData {
        private String name;
        private String clazz;
        private int classLv;
    }

    public static PartyFinderParty fromItemStack(ItemStack itemStack) {
        PartyFinderParty party = fromItemNbt(itemStack);
        party.itemStack = itemStack;
        return party;
    }

    private static PartyFinderParty fromItemNbt(ItemStack itemStack) {
        if (itemStack.has(DataComponents.LORE)) {
            return fromLore(itemStack.getHoverName(), itemStack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        }
        return new PartyFinderParty();
    }

    private static final ComponentMatcher NOTE = ComponentMatcher.compile("^§7Note: ");
    private static final ComponentMatcher REQUIRES = ComponentMatcher.compile("^§cRequires ");
    private static final ComponentMatcher DUNGEON_LEVEL = ComponentMatcher.compile("^§7Dungeon Level Required: §b");
    private static final ComponentMatcher CLASS_LEVEL = ComponentMatcher.compile("^§7Class Level Required: §b");
    private static final ComponentMatcher MEMBERS = ComponentMatcher.compile("^§7Members:");

    private static PartyFinderParty fromLore(Component name, List<Component> tagList) {
        PartyFinderParty party = new PartyFinderParty();
        for (int i = 0; i < tagList.size(); i++) {
            Component line = tagList.get(i);
            String text = line.getString();
            if (NOTE.matches(line)) {
                party.note = text.substring(text.indexOf(": ") + 2).trim();
                while (i + 1 < tagList.size()) {
                    Component nextLine = tagList.get(i + 1);
                    if (nextLine.getString().isBlank()) break;
                    if (CLASS_LEVEL.matches(nextLine) || DUNGEON_LEVEL.matches(nextLine) || MEMBERS.matches(nextLine)) break;
                    i++;
                    party.note += " " + nextLine.getString().trim();
                }
            } else if (REQUIRES.matches(line)) {
                party.canJoin = false;
            } else if (DUNGEON_LEVEL.matches(line)) {
                party.requiredDungeonLevel = Integer.parseInt(text.substring(text.indexOf(": ") + 2));
            } else if (CLASS_LEVEL.matches(line)) {
                party.requiredClassLevel = Integer.parseInt(text.substring(text.indexOf(": ") + 2));
            } else if (text.startsWith(" ") && text.contains(":")) {
                String dungeonClass = text.trim();
                String playerName = dungeonClass.split(":")[0].trim();
                String playerClazzData = dungeonClass.split(":")[1].trim();
                String clazz = playerClazzData.split(" ")[0];
                String clazzLv;
                if (!playerClazzData.contains(" ")){
                    clazzLv = playerClazzData.split(" ")[1];
                    clazzLv = clazzLv.replace("(", "").replace(")", "");
                } else {
                    clazzLv = "0";
                }
                party.members.add(new MemberData(playerName, clazz, Integer.parseInt(clazzLv)));
            }
        }
        TextColor color = name.getStyle().getColor();
        ChatFormatting formatting = color == null ? null : ChatFormatting.getByName(color.serialize());
        party.leader = (formatting == null ? "" : formatting.toString()) + name.getString().split("'")[0];
        return party;
    }
}
