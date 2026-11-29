/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2026  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.gui.elements;

import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.DomElement;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.richtext.BreakWord;
import kr.syeyoung.dungeonsguide.mod.gui.elements.richtext.RichText;
import kr.syeyoung.dungeonsguide.mod.gui.elements.richtext.TextSpan;
import kr.syeyoung.dungeonsguide.mod.gui.elements.richtext.shaders.Shader;
import kr.syeyoung.dungeonsguide.mod.gui.elements.richtext.shaders.SingleColorShader;
import kr.syeyoung.dungeonsguide.mod.gui.elements.richtext.styles.ParentDelegatingTextStyle;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedExportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Export;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.StringDecomposer;

import java.util.Collections;
import java.util.List;

public class ComponentText extends AnnotatedExportOnlyWidget {
    @Export(attributeName = "text")
    public final BindableAttribute<Component> text = new BindableAttribute<>(Component.class, Component.empty());
    @Export(attributeName = "size")
    public final BindableAttribute<Double> size = new BindableAttribute<>(Double.class, 8.0);

    private final ParentDelegatingTextStyle textStyle = ParentDelegatingTextStyle.ofDefault();
    private final RichText richText = new RichText(new TextSpan(textStyle, ""), BreakWord.WORD, false, RichText.TextAlign.LEFT);
    @Override
    public List<Widget> build(DomElement buildContext) {
        return Collections.singletonList(richText);
    }

    @Export(attributeName = "break")
    public final BindableAttribute<Text.WordBreak> wordBreak = new BindableAttribute<>(Text.WordBreak.class, Text.WordBreak.WORD);

    @Export(attributeName = "lineSpacing")
    public final BindableAttribute<Double> lineSpacing = new BindableAttribute<>(Double.class, 1.0);

    @Export(attributeName = "align")
    public final BindableAttribute<Text.TextAlign> textAlign = new BindableAttribute<>(Text.TextAlign.class, Text.TextAlign.LEFT);

    @Export(attributeName = "color")
    public final BindableAttribute<Integer> color = new BindableAttribute<>(Integer.class, 0xFF000000);

    public ComponentText() {
        text.addOnUpdate((a,b) -> {
            updateText();
        });
        wordBreak.addOnUpdate((a,b) -> {
            richText.setBreakWord(b == Text.WordBreak.WORD ? BreakWord.WORD : BreakWord.ALL);
        });
        lineSpacing.addOnUpdate((a,b) -> {
            updateText();
        });
        size.addOnUpdate((a,b) -> {
            updateText();
        });
        textAlign.addOnUpdate((a,b) -> {
            richText.setAlign(b == Text.TextAlign.LEFT ? RichText.TextAlign.LEFT : b == Text.TextAlign.CENTER ? RichText.TextAlign.CENTER : RichText.TextAlign.RIGHT);
        });
        color.addOnUpdate((a,b) -> {
            updateText();
        });
    }

    private void updateText() {
        textStyle.textShader = new SingleColorShader(color.getValue());
        textStyle.underlineShader = new SingleColorShader(color.getValue());
        textStyle.strikeThroughShader = new SingleColorShader(color.getValue());
        textStyle.topAscent = lineSpacing.getValue() - 1;
        textStyle.size = size.getValue();
        TextSpan textSpan = new TextSpan(textStyle, "");
        addSpans(textSpan, text.getValue());
        richText.setRootSpan(textSpan);
    }

    // StringDecomposer applies the styles and embedded § codes the way vanilla's font does; runs of one style become one span
    private static void addSpans(TextSpan parent, Component component) {
        StringBuilder run = new StringBuilder();
        Style[] runStyle = new Style[1];
        StringDecomposer.iterateFormatted(component, Style.EMPTY, (position, style, codePoint) -> {
            if (runStyle[0] != null && !runStyle[0].equals(style)) {
                parent.addChild(new TextSpan(toTextStyle(runStyle[0]), run.toString()));
                run.setLength(0);
            }
            runStyle[0] = style;
            run.appendCodePoint(codePoint);
            return true;
        });
        if (run.length() > 0)
            parent.addChild(new TextSpan(toTextStyle(runStyle[0]), run.toString()));
    }

    private static ParentDelegatingTextStyle toTextStyle(Style style) {
        TextColor textColor = style.getColor();
        Shader textShader = textColor == null ? null : new SingleColorShader(textColor.getValue() | 0xFF000000);
        return new ParentDelegatingTextStyle()
                .setTextShader(textShader)
                .setBold(style.isBold())
                .setStrikeThroughShader(textShader)
                .setStrikeThrough(style.isStrikethrough())
                .setUnderlineShader(textShader)
                .setUnderline(style.isUnderlined())
                .setItalics(style.isItalic());
    }
}
