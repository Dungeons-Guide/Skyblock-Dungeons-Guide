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
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;

import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import kr.syeyoung.dungeonsguide.mod.utils.SkyblockUtils;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import kr.syeyoung.dungeonsguide.mod.online.staticresource.StaticResourceCache;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import org.apache.commons.lang3.math.NumberUtils;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class RoomProcessorTrivia extends GeneralRoomProcessor {

    public RoomProcessorTrivia(DungeonRoom dungeonRoom) {
        super(dungeonRoom);
    }


    private final List<Component> questionDialog = new ArrayList<>();
    private boolean questionDialogStart = false;

    private boolean parseDialog = false;
    @Override
    public void chatReceived(Component chat) {
        super.chatReceived(chat);
        if (!FeatureRegistry.SOLVER_KAHOOT.isEnabled()) return;
        String ch2 = chat.getString();
        if (parseDialog) {
            parseDialog = false;
            parseDialog();
        }
        if (QUESTION_START.matches(chat)) {
            questionDialogStart = true;
            questionDialog.clear();
        }
        if (questionDialogStart && DIALOG_LINE.matches(chat)) {
            questionDialog.add(chat);
        }

        if (QUESTION_END.matches(chat)) {
            questionDialogStart = false;
            parseDialog = true;
        }
    }
    private static final ComponentMatcher QUESTION_START = ComponentMatcher.compile("§[6l]Question ");
    private static final ComponentMatcher DIALOG_LINE = ComponentMatcher.compile("^   ");
    private static final ComponentMatcher QUESTION_END = ComponentMatcher.compile("§6 ⓒ");

    private void parseDialog() {
        String question = TextUtils.getVisibleText(questionDialog.get(1)).trim();
        String answerA = getAnswer(questionDialog.get(2));
        String answerB = getAnswer(questionDialog.get(3));
        String answerC = getAnswer(questionDialog.get(4));
        match(question, answerA, answerB, answerC);

    }
    String correctAnswer;


    private String getAnswer(Component answerLine) {
        String visible = TextUtils.getVisibleText(answerLine).trim();
        int space = visible.indexOf(' ');
        return space == -1 ? "" : visible.substring(space + 1);
    }
    private void match(String question, String a, String b, String c) {
        StaticResourceCache.INSTANCE.getResource(StaticResourceCache.TRIVIA_ANSWERS).thenAccept(value -> {
            JSONObject answersJSON = new JSONObject(value.getValue());

            String semi_answers = answersJSON.getString(question.toLowerCase().trim());
            String theRealAnswer;
            if (semi_answers == null) theRealAnswer = null;
            else {
                semi_answers = takeCareOfPlaceHolders(semi_answers);
                String[] answers = semi_answers.split(",");
                if (match(answers, a)) theRealAnswer = "A";
                else if (match(answers, b)) theRealAnswer = "B";
                else if (match(answers, c)) theRealAnswer = "C";
                else theRealAnswer = semi_answers;
            }
            if (theRealAnswer == null)
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §eTrivia §7:: §cCouldn't determine the answer! (no question found)"));
            else if (theRealAnswer.length() >1)
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §eTrivia §7:: §cCouldn't determine the answer! ("+theRealAnswer+")"));
            else
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §eTrivia §7:: "+theRealAnswer+"§f is the correct answer!"));
            correctAnswer = theRealAnswer;
        });
    }

    private String takeCareOfPlaceHolders(String input) {
        String str = input;
        if (str.contains("$year")) {
            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §fuses §eInventiveTalent§7(https://github.com/InventivetalentDev)§e's Skyblock Api §fto fetch current skyblock year!"));
            try {
                str = str.replace("$year", SkyblockUtils.getSkyblockYear()+"");
            } catch (IOException e) {
                str = str.replace("$year", "Couldn't determine current skyblock year :: "+e.getMessage());
            }
        }
        return str;
    }
    private boolean match(String[] match, String match2) {
        for (String s : match) {
            if (NumberUtils.isNumber(s)) {
                if (match2.toLowerCase().contains(s)) return true;
            } else {
                if (match2.equalsIgnoreCase(s)) return true;
            }
        }
        return false;
    }

    @Override
    public void drawWorld(RenderWorldEvent event) {
        super.drawWorld(event);
        if (!FeatureRegistry.SOLVER_KAHOOT.isEnabled()) return;
        if (correctAnswer == null) return;

        OffsetPoint op = (OffsetPoint) getDungeonRoom().getDungeonRoomInfo().getProperties().get(correctAnswer);
        if (op != null) {
            BlockPos solution = op.getBlockPos(getDungeonRoom());
            RenderUtils.highlightBoxAColor(event.container, new AABB(solution.getX(), solution.getY(), solution.getZ(), solution.getX()+1, solution.getY() + 1, solution.getZ() + 1),  FeatureRegistry.SOLVER_KAHOOT.getTargetColor(), event.partialTicks, false);
        }
    }

    public static class Generator implements RoomProcessorGenerator<RoomProcessorTrivia> {
        @Override
        public RoomProcessorTrivia createNew(DungeonRoom dungeonRoom) {
            RoomProcessorTrivia defaultRoomProcessor = new RoomProcessorTrivia(dungeonRoom);
            return defaultRoomProcessor;
        }
    }

    @Override
    public boolean readGlobalChat() {
        return true;
    }
}
