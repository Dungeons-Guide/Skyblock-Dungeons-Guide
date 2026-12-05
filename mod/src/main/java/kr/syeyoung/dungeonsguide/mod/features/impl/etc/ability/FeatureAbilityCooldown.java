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

package kr.syeyoung.dungeonsguide.mod.features.impl.etc.ability;


import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatch;
import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import net.minecraft.world.entity.EquipmentSlot;
import kr.syeyoung.dungeonsguide.mod.utils.SkyblockUtils;
import kr.syeyoung.dungeonsguide.mod.SkyblockStatus;
import kr.syeyoung.dungeonsguide.mod.config.types.TCBoolean;
import kr.syeyoung.dungeonsguide.mod.config.types.TCInteger;
import kr.syeyoung.dungeonsguide.mod.events.annotations.DGEventHandler;
import kr.syeyoung.dungeonsguide.mod.events.impl.DGTickEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureParameter;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.richtext.DefaultTextHUDFeatureStyleFeature;
import kr.syeyoung.dungeonsguide.mod.features.richtext.DefaultingDelegatingTextStyle;
import kr.syeyoung.dungeonsguide.mod.features.richtext.NullTextStyle;
import kr.syeyoung.dungeonsguide.mod.features.richtext.TextHUDFeature;
import kr.syeyoung.dungeonsguide.mod.gui.elements.richtext.TextSpan;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChatReceivedEvent;

import java.util.*;

public class FeatureAbilityCooldown extends TextHUDFeature {

    public FeatureAbilityCooldown() {
        super("Misc.HUD", "View Ability Cooldowns", "A handy hud for viewing cooldown abilities", "etc.abilitycd2");
        registerDefaultStyle("abilityname", DefaultingDelegatingTextStyle.derive("Feature Default - Abilityname", () -> FeatureRegistry.DEFAULT_STYLE.getStyle(DefaultTextHUDFeatureStyleFeature.Styles.NAME)));
        registerDefaultStyle("separator", DefaultingDelegatingTextStyle.derive("Feature Default - Separator", () -> FeatureRegistry.DEFAULT_STYLE.getStyle(DefaultTextHUDFeatureStyleFeature.Styles.SEPARATOR)));
        registerDefaultStyle("number", DefaultingDelegatingTextStyle.derive("Feature Default - Number", () -> FeatureRegistry.DEFAULT_STYLE.getStyle(DefaultTextHUDFeatureStyleFeature.Styles.VALUE)));
        registerDefaultStyle("unit",DefaultingDelegatingTextStyle.derive("Feature Default", () -> FeatureRegistry.DEFAULT_STYLE.getStyle(DefaultTextHUDFeatureStyleFeature.Styles.NAME)));
        registerDefaultStyle("ready",DefaultingDelegatingTextStyle.derive("Feature Default", () -> FeatureRegistry.DEFAULT_STYLE.getStyle(DefaultTextHUDFeatureStyleFeature.Styles.WARNING))); // kinda warning
        addParameter("disable", new FeatureParameter<Boolean>("disable", "Disable outside of dungeon", "Disable the feature when out of dungeon", false, TCBoolean.INSTANCE));
        addParameter("decimal", new FeatureParameter<Integer>("decimal", "Decimal places", "ex) 2 -> Cooldown: 3.21 3-> Cooldown: 3.210", 0, TCInteger.INSTANCE));
    }

    @Override
    public boolean isHUDViewable() {
        return SkyblockStatus.isOnSkyblock() && (!this.<Boolean>getParameter("disable").getValue() || (this.<Boolean>getParameter("disable").getValue() && SkyblockStatus.isOnDungeon()));
    }


    @Override
    public TextSpan getDummyText() {
        TextSpan dummy = new TextSpan(new NullTextStyle(), "");
        dummy.addChild(new TextSpan(getStyle("abilityname"), "Random Ability"));
        dummy.addChild(new TextSpan(getStyle("separator"), ": "));
        dummy.addChild(new TextSpan(getStyle("number"), "10"));
        dummy.addChild(new TextSpan(getStyle("unit"), "s\n"));
        dummy.addChild(new TextSpan(getStyle("abilityname"), "Random Ability2"));
        dummy.addChild(new TextSpan(getStyle("separator"), ": "));
        dummy.addChild(new TextSpan(getStyle("number"), "10"));
        dummy.addChild(new TextSpan(getStyle("unit"), "m "));
        dummy.addChild(new TextSpan(getStyle("number"), "9"));
        dummy.addChild(new TextSpan(getStyle("unit"), "s\n"));
        dummy.addChild(new TextSpan(getStyle("abilityname"), "Random Ability"));
        dummy.addChild(new TextSpan(getStyle("separator"), ": "));
        dummy.addChild(new TextSpan(getStyle("ready"), "READY"));
        return dummy;
    }

    private static final Map<String, SkyblockAbility> skyblockAbilities = new HashMap<>();
    private static final Map<String, List<SkyblockAbility>> skyblockAbilitiesByItemID = new HashMap<>();

    static {
        register(new SkyblockAbility("Disgusting Healing", -1, -1, "REAPER_MASK"));
        register(new SkyblockAbility("Spirit Leap", -1, 5, "SPIRIT_LEAP"));
        register(new SkyblockAbility("Farmer's Grace", -1, -1, "RANCHERS_BOOTS"));
        register(new SkyblockAbility("Raise Souls", -1, 1, "SUMMONING_RING"));
        register(new SkyblockAbility("Instant Heal", 70, -1, "FLORID_ZOMBIE_SWORD"));
        register(new SkyblockAbility("Phantom Impel", -1, -1, "PHANTOM_ROD"));
        register(new SkyblockAbility("Implosion", 300, 10, "IMPLOSION_SCROLL"));
        register(new SkyblockAbility("Parley", -1, 5, "ASPECT_OF_THE_JERRY"));
        register(new SkyblockAbility("Guided Bat", 250, -1, "BAT_WAND"));
        register(new SkyblockAbility("Bat Swarm", -1, -1, "WITCH_MASK"));
        register(new SkyblockAbility("Flay", -1, -1, "SOUL_WHIP"));
        register(new SkyblockAbility("Instant Heal", 70, -1, "ZOMBIE_SWORD"));
        register(new SkyblockAbility("Mithril's Protection", -1, -1, "MITHRIL_COAT"));
        register(new SkyblockAbility("Second Wind", -1, 30, "SPIRIT_MASK"));
        register(new SkyblockAbility("Love Tap", -1, -1, "ZOMBIE_SOLDIER_CUTLASS"));
        register(new SkyblockAbility("Spiky", -1, -1, "PUFFERFISH_HAT"));
        register(new SkyblockAbility("Jingle Bells", -1, 1, "JINGLE_BELLS"));
        register(new SkyblockAbility("Wither Shield", 150, 10, "WITHER_SHIELD_SCROLL"));
        register(new SkyblockAbility("Wither Impact", 150, 5, "WITHER_SHIELD_SCROLL"));
        register(new SkyblockAbility("Brute Force", -1, -1, "WARDEN_HELMET"));
        register(new SkyblockAbility("Growth", -1, 4, "GROWTH_LEGGINGS"));
        register(new SkyblockAbility("Shadowstep", -1, 60, "SILENT_DEATH"));
        register(new SkyblockAbility("Creeper Veil", -1, -1, "WITHER_CLOAK"));
        register(new SkyblockAbility("Ice Bolt", 50, -1, "FROZEN_SCYTHE"));
        register(new SkyblockAbility("Rapid-fire", 10, -1, "JERRY_STAFF"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_HELMET_NEW"));
        register(new SkyblockAbility("Mist Aura", -1, -1, "SORROW_BOOTS"));
        register(new SkyblockAbility("Deploy", -1, -1, "RADIANT_POWER_ORB"));
        register(new SkyblockAbility("Ice Spray", 50, 5, "ICE_SPRAY_WAND"));
        register(new SkyblockAbility("Grand... Zapper?", -1, -1, "BLOCK_ZAPPER"));
        register(new SkyblockAbility("Seek the King", -1, 5, "ROYAL_PIGEON"));
        register(new SkyblockAbility("Mist Aura", -1, -1, "SORROW_CHESTPLATE"));
        register(new SkyblockAbility("Healing Boost", -1, -1, "REVIVED_HEART"));
        register(new SkyblockAbility("Deploy", -1, -1, "OVERFLUX_POWER_ORB"));
        register(new SkyblockAbility("Swing", -1, -1, "BONE_BOOMERANG"));
        register(new SkyblockAbility("Growth", -1, 4, "GROWTH_CHESTPLATE"));
        register(new SkyblockAbility("Squash 'em", -1, -1, "RECLUSE_FANG"));
        register(new SkyblockAbility("Roll em'", -1, -1, "PUMPKIN_DICER"));
        register(new SkyblockAbility("Cleave", -1, -1, "SUPER_CLEAVER"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_BOOTS_NEW"));
        register(new SkyblockAbility("Farmer's Delight", -1, -1, "BASKET_OF_SEEDS"));
        register(new SkyblockAbility("Block Damage", -1, 60, "GUARDIAN_CHESTPLATE"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_LEGGINGS"));
        register(new SkyblockAbility("Bone Shield", -1, -1, "SKELETON_HELMET"));
        register(new SkyblockAbility("Iron Punch", 70, 3, "GOLEM_SWORD"));
        register(new SkyblockAbility("Built-in Storage", -1, -1, "BUILDERS_WAND"));
        register(new SkyblockAbility("Nasty Bite", -1, -1, "MOSQUITO_BOW"));
        register(new SkyblockAbility("Ender Warp", 50, 45, "ENDER_BOW"));
        register(new SkyblockAbility("Cleave", -1, -1, "CLEAVER"));
        register(new SkyblockAbility("Party Time!", -1, -1, "PARTY_HAT_CRAB"));
        register(new SkyblockAbility("Giant's Slam", 100, 30, "GIANTS_SWORD"));
        register(new SkyblockAbility("Snow Placer", -1, -1, "SNOW_SHOVEL"));
        register(new SkyblockAbility("Greed", -1, -1, "MIDAS_SWORD"));
        register(new SkyblockAbility("Clownin' Around", -1, 316, "STARRED_BONZO_MASK"));
        register(new SkyblockAbility("Weather", -1, 5, "WEATHER_STICK"));
        register(new SkyblockAbility("ME SMASH HEAD", 100, -1, "EDIBLE_MACE"));
        register(new SkyblockAbility("Splash", 10, 1, "FISH_HAT"));
        register(new SkyblockAbility("Deploy", -1, -1, "PLASMAFLUX_POWER_ORB"));
        register(new SkyblockAbility("Dragon Rage", 100, -1, "ASPECT_OF_THE_DRAGON"));
        register(new SkyblockAbility("Burning Souls", 400, -1, "PIGMAN_SWORD"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_CHESTPLATE_NEW"));
        register(new SkyblockAbility("Fire Blast", 150, 30, "EMBER_ROD"));
        register(new SkyblockAbility("Commander Whip", -1, -1, "ZOMBIE_COMMANDER_WHIP"));
        register(new SkyblockAbility("Spooktacular", -1, -1, "GHOUL_BUSTER"));
        register(new SkyblockAbility("Cleave", -1, -1, "HYPER_CLEAVER"));
        register(new SkyblockAbility("Leap", 50, 1, "SILK_EDGE_SWORD"));
        register(new SkyblockAbility("Throw", 150, 5, "LIVID_DAGGER"));
        register(new SkyblockAbility("Raise Souls", -1, 1, "NECROMANCER_SWORD"));
        register(new SkyblockAbility("Double Jump", 50, -1, "SPIDER_BOOTS"));
        register(new SkyblockAbility("Speed Boost", 50, -1, "ROGUE_SWORD"));
        register(new SkyblockAbility("Spirit Glide", 250, 60, "THORNS_BOOTS"));
        register(new SkyblockAbility("Sting", 100, -1, "STINGER_BOW"));
        register(new SkyblockAbility("Roll em'", -1, -1, "MELON_DICER"));
        register(new SkyblockAbility("Explosive Shot", -1, -1, "EXPLOSIVE_BOW"));
        register(new SkyblockAbility("Heat-Seeking Rose", 35, 1, "FLOWER_OF_TRUTH"));
        register(new SkyblockAbility("Small Heal", 60, 1, "WAND_OF_HEALING"));
        register(new SkyblockAbility("Dreadlord", 40, -1, "CRYPT_DREADLORD_SWORD"));
        register(new SkyblockAbility("Shadow Fury", -1, 15, "STARRED_SHADOW_FURY"));
        register(new SkyblockAbility("Double Jump", 40, -1, "TARANTULA_BOOTS"));
        register(new SkyblockAbility("Acupuncture", 200, 5, "VOODOO_DOLL"));
        register(new SkyblockAbility("Showtime", 100, -1, "STARRED_BONZO_STAFF"));
        register(new SkyblockAbility("Heartstopper", -1, -1, "SCORPION_FOIL"));
        register(new SkyblockAbility("Rapid Fire", -1, 100, "MACHINE_GUN_BOW"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_HELMET"));
        register(new SkyblockAbility("Alchemist's Bliss", -1, -1, "NETHER_WART_POUCH"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_CHESTPLATE"));
        register(new SkyblockAbility("Instant Heal", 70, -1, "ORNATE_ZOMBIE_SWORD"));
        register(new SkyblockAbility("Shadow Fury", -1, 15, "SHADOW_FURY"));
        register(new SkyblockAbility("Healing Boost", -1, -1, "ZOMBIE_HEART"));
        register(new SkyblockAbility("Witherlord", 40, 3, "CRYPT_WITHERLORD_SWORD"));
        register(new SkyblockAbility("Revive", -1, -1, "REVIVE_STONE"));
        register(new SkyblockAbility("Raise Souls", -1, 1, "REAPER_SCYTHE"));
        register(new SkyblockAbility("Rejuvenate", -1, -1, "VAMPIRE_MASK"));
        register(new SkyblockAbility("Mist Aura", -1, -1, "SORROW_HELMET"));
        register(new SkyblockAbility("Place Dirt", -1, -1, "INFINIDIRT_WAND"));
        register(new SkyblockAbility("Clownin' Around", -1, 360, "BONZO_MASK"));
        register(new SkyblockAbility("Shadow Warp", 300, 10, "SHADOW_WARP_SCROLL"));
        register(new SkyblockAbility("Molten Wave", 500, 1, "MIDAS_STAFF"));
        register(new SkyblockAbility("Growth", -1, 4, "GROWTH_HELMET"));
        register(new SkyblockAbility("Howl", 150, 20, "WEIRD_TUBA"));
        register(new SkyblockAbility("Medium Heal", 80, 1, "WAND_OF_MENDING"));
        register(new SkyblockAbility("Throw", 20, -1, "AXE_OF_THE_SHREDDED"));
        register(new SkyblockAbility("Ink Bomb", 60, 30, "INK_WAND"));
        register(new SkyblockAbility("Whassup?", -1, -1, "AATROX_BATPHONE"));
        register(new SkyblockAbility("Deploy", -1, -1, "MANA_FLUX_POWER_ORB"));
        register(new SkyblockAbility("Extreme Focus", -1, -1, "END_STONE_BOW"));
        register(new SkyblockAbility("Healing Boost", -1, -1, "CRYSTALLIZED_HEART"));
        register(new SkyblockAbility("Mist Aura", -1, -1, "SORROW_LEGGINGS"));
        register(new SkyblockAbility("Showtime", 100, -1, "BONZO_STAFF"));
        register(new SkyblockAbility("Triple Shot", -1, -1, "RUNAANS_BOW"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_LEGGINGS_NEW"));
        register(new SkyblockAbility("Rejuvenate", -1, -1, "VAMPIRE_WITCH_MASK"));
        register(new SkyblockAbility("Terrain Toss", 250, 1, "YETI_SWORD"));
        register(new SkyblockAbility("Instant Transmission", 50, -1, "ASPECT_OF_THE_END"));
        register(new SkyblockAbility("Ether Transmission", 180, -1, "ASPECT_OF_THE_END"));
        register(new SkyblockAbility("Ether Transmission", 180, -1, "ASPECT_OF_THE_VOID"));
        register(new SkyblockAbility("Detonate", -1, 60, "CREEPER_LEGGINGS"));
        register(new SkyblockAbility("Extreme Focus", -1, -1, "END_STONE_SWORD"));
        register(new SkyblockAbility("Leap", 50, 1, "LEAPING_SWORD"));
        register(new SkyblockAbility("Fun Guy Bonus", -1, -1, "FUNGI_CUTTER"));
        register(new SkyblockAbility("Cleave", -1, -1, "GIANT_CLEAVER"));
        register(new SkyblockAbility("Tempest", -1, -1, "HURRICANE_BOW"));
        register(new SkyblockAbility("Big Heal", 100, 1, "WAND_OF_RESTORATION"));
        register(new SkyblockAbility("Growth", -1, 4, "GROWTH_BOOTS"));
        register(new SkyblockAbility("Stinger", 150, -1, "SCORPION_BOW"));
        register(new SkyblockAbility("Eye Beam", -1, -1, "PRECURSOR_EYE"));
        register(new SkyblockAbility("Water Burst", 20, -1, "SALMON_BOOTS"));
        register(new SkyblockAbility("Mining Speed Boost", -1, 10000, null));
        register(new SkyblockAbility("Pikobulus", -1, 110, null));
        // abilities

        register(new SkyblockAbility("Healing Circle", -1, 2, "DUNGEON_STONE"));
        register(new SkyblockAbility("Wish", -1, 120, "DUNGEON_STONE"));
        register(new SkyblockAbility("Guided Sheep", -1, 30, "DUNGEON_STONE"));
        register(new SkyblockAbility("Thunderstorm", -1, 500, "DUNGEON_STONE"));
        register(new SkyblockAbility("Throwing Axe", -1, 10, "DUNGEON_STONE"));
        register(new SkyblockAbility("Ragnarok", -1, 60, "DUNGEON_STONE"));
        register(new SkyblockAbility("Explosive Shot", -1, 40, "DUNGEON_STONE"));
        register(new SkyblockAbility("Rapid Fire", -1, 100, "DUNGEON_STONE"));
        register(new SkyblockAbility("Seismic Wave", -1, 15, "DUNGEON_STONE"));
        register(new SkyblockAbility("Castle of Stone", -1, 150, "DUNGEON_STONE"));
    }

    static void register(SkyblockAbility skyblockAbility) {
        if (!skyblockAbilities.containsKey(skyblockAbility.getName()))
            skyblockAbilities.put(skyblockAbility.getName(), skyblockAbility);
        if (skyblockAbility.getItemId() != null && skyblockAbility.getCooldown() != -1) {
            List<SkyblockAbility> skyblockAbility1 = skyblockAbilitiesByItemID.computeIfAbsent(skyblockAbility.getItemId(), (a) -> new ArrayList<>());
            skyblockAbility1.add(skyblockAbilities.get(skyblockAbility.getName()));
            skyblockAbilitiesByItemID.put(skyblockAbility.getItemId(), skyblockAbility1);
        }
    }

    private final TreeSet<UsedAbility> usedAbilities = new TreeSet<UsedAbility>((c1, c2) -> {
        int a = Comparator.comparingLong(UsedAbility::getCooldownEnd).compare(c1,c2);
        return c1.getAbility().getName().equals(c2.getAbility().getName()) ? 0 : a;
    });

    @Override
    public TextSpan getText() {
        TextSpan cooldowns = new TextSpan(new NullTextStyle(), "");

        for (UsedAbility usedAbility : usedAbilities) {
            long end = usedAbility.getCooldownEnd();
            if (System.currentTimeMillis() >= end) {
                if (System.currentTimeMillis() <= end + 20000) {
                    cooldowns.addChild(new TextSpan(getStyle("abilityname"), usedAbility.getAbility().getName()));
                    cooldowns.addChild(new TextSpan(getStyle("separator"), ": "));
                    cooldowns.addChild(new TextSpan(getStyle("ready"), "READY\n"));
                }
            } else {
                cooldowns.addChild(new TextSpan(getStyle("abilityname"), usedAbility.getAbility().getName()));
                cooldowns.addChild(new TextSpan(getStyle("separator"), ": "));
                long millies = end-System.currentTimeMillis();
                double decimalPlaces = (double ) Math.pow(10, 3- this.<Integer>getParameter("decimal").getValue());
                if (decimalPlaces == 0) {
                    cooldowns.addChild(new TextSpan(getStyle("unit"), this.<Integer>getParameter("decimal").getValue()+" decimal places? You'd be joking\n"));
                    continue;
                }
                millies = (long) (((millies-1) / decimalPlaces + 1) * decimalPlaces);
                long hr = (long) (millies / (1000 * 60 * 60));
                long min  = (long) (( millies / (1000*60)) % 60);
                double seconds = (millies/1000.0 ) % 60;
                String secondStr = String.format("%."+(this.<Integer>getParameter("decimal").getValue())+"f", seconds);

                if (hr > 0) {
                    cooldowns.addChild(new TextSpan(getStyle("number"), String.valueOf(hr)));
                    cooldowns.addChild(new TextSpan(getStyle("unit"), "h "));
                }
                if (hr > 0 || min > 0) {
                    cooldowns.addChild(new TextSpan(getStyle("number"), String.valueOf(min)));
                    cooldowns.addChild(new TextSpan(getStyle("unit"), "m "));
                }
                if (hr > 0 || min > 0 || seconds > 0) {
                    cooldowns.addChild(new TextSpan(getStyle("number"), secondStr));
                    cooldowns.addChild(new TextSpan(getStyle("unit"), "s "));
                }
                cooldowns.addChild(new TextSpan(getStyle("unit"), "\n"));
            }
        }
        return cooldowns;
    }

    private static final ComponentMatcher MANA_USED = ComponentMatcher.compile("§b-.+ Mana \\(§6(?<name>.+)§b\\)");
    private static final ComponentMatcher BONZO_MASK = ComponentMatcher.compile("^§aYour §9Bonzo's Mask §asaved your life!$");
    private static final ComponentMatcher USED_1194 = ComponentMatcher.compile("^§aUsed §?(?<name>.+)§a! §b\\(1194 Mana\\)$");
    private static final ComponentMatcher USED = ComponentMatcher.compile("^§aUsed §?(?<name>.+)§a!$");
    private static final ComponentMatcher PICKAXE_USED = ComponentMatcher.compile("^§aYou used your ");
    private static final ComponentMatcher PICKAXE_ABILITY = ComponentMatcher.compile("§aPickaxe Ability!$");

    private String lastActionbarAbility;

    @DGEventHandler()
    public void onChat(ChatReceivedEvent clientChatReceivedEvent) {
        if (clientChatReceivedEvent.type == 2) {
            ComponentMatch m = MANA_USED.match(clientChatReceivedEvent.message);
            if (m != null) {
                String name = m.group("name");
                if (!name.equalsIgnoreCase(lastActionbarAbility)) {
                    used(name);
                }
                lastActionbarAbility = name;
            } else {
                lastActionbarAbility = null;
            }
        } else {
            Component message = clientChatReceivedEvent.message;
            if (BONZO_MASK.matches(message)) {
                used("Clownin' Around");
            } else {
                ComponentMatch m = USED_1194.match(message);
                if (m != null) {
                    String abilityName = m.group("name");
                    used(abilityName);
                } else {
                    ComponentMatch m2 = USED.match(message);
                    if (m2 != null) {
                        String abilityName = m2.group("name");
                        used(abilityName);
                    } else if (PICKAXE_USED.matches(message) || PICKAXE_ABILITY.matches(message)) {
                        String nocolor = TextUtils.getVisibleText(message);
                        String abilityName = nocolor.substring(nocolor.indexOf("your") + 5, nocolor.indexOf("Pickaxe") - 1);
                        used(abilityName);
                    }
                }
            }
        }
    }

    private void used(String ability) {
        if (skyblockAbilities.containsKey(ability)) {
            SkyblockAbility skyblockAbility = skyblockAbilities.get(ability);
            if (skyblockAbility.getCooldown() > 0) {
                UsedAbility usedAbility = new UsedAbility(skyblockAbility, System.currentTimeMillis() + skyblockAbility.getCooldown() * 1000);
                for (int i = 0; i < 3; i++) usedAbilities.remove(usedAbility);
                usedAbilities.add(usedAbility);
            }
        } else {
            System.out.println("Unknown ability: "+ability);
        }
    }

    private static final ComponentMatcher LORE_COOLDOWN = ComponentMatcher.compile("^§8Cooldown: §a");
    private static final ComponentMatcher LORE_ABILITY = ComponentMatcher.compile("^§6Ability: ");
    private static final ComponentMatcher LORE_ITEM_ABILITY = ComponentMatcher.compile("^§6Item Ability: ");
    private static final ComponentMatcher LORE_RIGHT_CLICK = ComponentMatcher.compile("§6 §[el]RIGHT CLICK$");
    public void checkForCooldown(ItemStack itemStack) {
        if (itemStack.isEmpty()) return;
        CompoundTag extra = SkyblockUtils.getExtraAttributes(itemStack);
        String id = extra.getStringOr("id", "");
        List<SkyblockAbility> skyblockAbility = skyblockAbilitiesByItemID.get(id);

        List<Component> lore = itemStack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines();
        int thecd = -1;
        SkyblockAbility currentAbility = null;
        for (int i = 0; i < lore.size(); i++) {
            Component specific = lore.get(i);
            String visible = TextUtils.getVisibleText(specific);
            if (LORE_COOLDOWN.matches(specific) && currentAbility != null) {
                String thecdstr = visible.substring(10).trim();
                thecdstr = thecdstr.substring(0, thecdstr.length() - 1);
                thecd = Integer.parseInt(thecdstr);
                currentAbility.setCooldown(thecd);
                currentAbility = null;
            } else if (LORE_ABILITY.matches(specific) || LORE_ITEM_ABILITY.matches(specific)) {
                String ability = visible.substring(visible.indexOf(": ") + 2);
                if (LORE_RIGHT_CLICK.matches(specific)) ability = ability.substring(0, ability.length() - " RIGHT CLICK".length());
                ability = ability.trim();

                if (skyblockAbility != null) {
                    for (SkyblockAbility skyblockAbility1 : skyblockAbility) {
                        if (skyblockAbility1.getName().equals(ability)) {
                            currentAbility = skyblockAbility1;
                            break;
                        }
                    }
                }
                if (currentAbility == null)
                    currentAbility = skyblockAbilities.get(ability);
            }
        }
    }

    @DGEventHandler
    public void onTick(DGTickEvent event) {
        LocalPlayer sp = Minecraft.getInstance().player;
        if (sp == null) return;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            checkForCooldown(sp.getItemBySlot(slot));
        }
        for (ItemStack itemStack : sp.getInventory().getNonEquipmentItems()) {
            checkForCooldown(itemStack);
        }
    }
}
