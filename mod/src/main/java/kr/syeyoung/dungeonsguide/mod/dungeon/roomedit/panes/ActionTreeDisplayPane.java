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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.panes;

import kr.syeyoung.dungeonsguide.mod.dungeon.actions.AbstractAction;
import kr.syeyoung.dungeonsguide.mod.dungeon.actions.tree.ActionDAG;
import kr.syeyoung.dungeonsguide.mod.dungeon.actions.tree.ActionDAGNode;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.gui.DomElement;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.layouter.Layouter;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.ConstraintBox;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.Size;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.Renderer;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

public class ActionTreeDisplayPane extends Widget implements Renderer, Layouter {
    private int offsetX = 0;
    private int offsetY = 0;
    private float scale;

    private final DungeonRoom dungeonRoom;
    private final ActionDAG tree;
    private List<AbstractAction> linearified;
    public ActionTreeDisplayPane(DungeonRoom dungeonRoom, ActionDAG tree) {
        this.dungeonRoom = dungeonRoom;
        this.tree = tree;
        try {
            List<ActionDAGNode> dagNodes = tree.topologicalSortIterator(tree.getCount() - 1).next();
            this.linearified = dagNodes.stream().map(ActionDAGNode::getAction).collect(Collectors.toList());
        } catch (Exception e) {
            linearified = new ArrayList<AbstractAction>();
            e.printStackTrace();
        }
        scale = 1.0f;
    }

    @Override
    public List<Widget> build(DomElement buildContext) {
        return Collections.emptyList();
    }

    @Override
    public Size layout(DomElement buildContext, ConstraintBox constraintBox) {
        return new Size(constraintBox.getMaxWidth(), constraintBox.getMaxHeight());
    }

    @Override
    public void doRender(float partialTicks, RenderingContext context, DomElement buildContext) {
        Font fr = Minecraft.getInstance().font;
        context.pushClip(buildContext.getAbsBounds(), buildContext.getSize(), 0, 0, buildContext.getSize().getWidth(), buildContext.getSize().getHeight());
        context.pose().pushMatrix();
        context.pose().translate(offsetX, offsetY);
        context.pose().scale(scale,scale);
        int x = renderTree(context, tree.getActionDAGNode(), 5, 5, fr, null, new HashMap<ActionDAGNode, Point>());
        renderLinearified(context, linearified, x, 5, fr);
        context.pose().popMatrix();
        context.popClip();
    }

    public int renderTree(RenderingContext context, ActionDAGNode actionTree, int x, int y, Font fr, Point drawLineFrom, HashMap<ActionDAGNode, Point> drawnPoints) {
        if (drawnPoints.containsKey(actionTree)) {
            // recursive, fu
            Point pt = drawnPoints.get(actionTree);
            context.drawLine(drawLineFrom.x, drawLineFrom.y, pt.x, pt.y, 1, 0xFFFF0000);
            return 0;
        }

        Dimension dim = renderAction(context, actionTree.getAction(), x, y, fr);
        if (drawLineFrom != null) {
            context.drawLine(drawLineFrom.x, drawLineFrom.y, x + dim.width / 2, y, 1, 0xFFFFFFFF);
        }
        Point pt = new Point(x + dim.width / 2, y + dim.height);

        drawnPoints.put(actionTree, new Point(x + dim.width / 2, y + dim.height / 2));

        int xOff = 0;
        for (ActionDAGNode tree:actionTree.getAllChildren()) {
            xOff += renderTree(context, tree, x + xOff, y + dim.height + 10, fr, pt, drawnPoints) + 10;
        }

        return Math.max(xOff, dim.width);
    }

    public void renderLinearified(RenderingContext context, List<AbstractAction> actions, int x, int y, Font fr) {
        Point lastPt = null;
        int y2 = y;

        for (AbstractAction action : actions) {
            Dimension dim = renderAction(context, action, x, y2, fr);
            if (lastPt != null) {
                context.drawLine(lastPt.x, lastPt.y, x + dim.width / 2, y2, 1, 0xFFFFFFFF);
            }
            lastPt = new Point(x + dim.width / 2, y2 + dim.height);
            y2 += dim.height + 10;
        }
    }

    public Dimension renderAction(RenderingContext context, AbstractAction action, int x, int y, Font fr) {
        String[] lines = action.toString().split("\n");
        int maxWidth = 0;
        for (String line : lines) {
            if (fr.width(line) > maxWidth) maxWidth= fr.width(line);
        }
        int offset = 2;
        int height = (fr.lineHeight + offset) * lines.length;

        context.drawRect(x,y,x + maxWidth +10, y + height + 10, 0xff000000);
        context.drawRect(x+1,y+1,x + maxWidth +8, y + height + 8, 0xff4d4d4d);
        for (int i = 0; i < lines.length; i++) {
            context.drawString(lines[i], x + 5, y + 5 + i*(fr.lineHeight + offset), 0xffffffff, false);
        }

        return new Dimension(maxWidth + 10, height + 10);
    }

    private double lastX;
    private double lastY;
    @Override
    public boolean mouseClicked(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int mouseButton, boolean childHandled) {
        if (childHandled) return false;
        getDomElement().obtainFocus();
        lastX = relMouseX;
        lastY = relMouseY;
        return true;
    }

    @Override
    public void mouseClickMove(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int clickedMouseButton, long timeSinceLastClick) {
        offsetX += (int) (relMouseX - lastX);
        offsetY += (int) (relMouseY - lastY);
        lastX = relMouseX;
        lastY = relMouseY;
    }

    @Override
    public boolean mouseScrolled(int absMouseX, int absMouseY, double relMouseX0, double relMouseY0, int scrollAmount, boolean childHandled) {
        if (scrollAmount > 0) scale += 0.1;
        if (scrollAmount < 0) scale -= 0.1;
        if (scale < 0) scale = 0.1f;
        return true;
    }
}
