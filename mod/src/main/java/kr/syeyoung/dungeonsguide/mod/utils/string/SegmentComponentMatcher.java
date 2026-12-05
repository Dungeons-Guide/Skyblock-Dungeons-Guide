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

package kr.syeyoung.dungeonsguide.mod.utils.string;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

// fixed pieces (text + style per character) with .+ gaps between them, matched on the flattened component.
// gaps are greedy, leftmost start, no backtracking across pieces: a styled gap that fails moves only its own neighbouring piece
public class SegmentComponentMatcher implements ComponentMatcher, ComponentMatch {
    private static final int WHITE = 0xFFFFFF;
    private static final int OBFUSCATED = 1, BOLD = 2, STRIKETHROUGH = 4, UNDERLINED = 8, ITALIC = 16;

    record Spec(boolean any, int rgb, int flags, FontDescription font, Integer shadow) {
        boolean matches(int rgb, int flags, FontDescription font, Integer shadow) {
            return any || this.rgb == rgb && this.flags == flags && this.font.equals(font) && Objects.equals(this.shadow, shadow);
        }
    }

    private static final Spec PLAIN = new Spec(false, WHITE, 0, FontDescription.DEFAULT, null);
    private static final Spec ANY = new Spec(true, WHITE, 0, FontDescription.DEFAULT, null);

    private final boolean anchoredStart, anchoredEnd;
    private final int[][] pieceText;
    private final Spec[][] pieceSpecs;
    private final boolean leadingGap, trailingGap;
    private final Spec[] gapSpecs;
    private final Map<String, Integer> groups = new HashMap<>();
    private final int[] gapStart, gapEnd;
    private final int[][] failure, reverseFailure;
    private int[] matchedText;

    SegmentComponentMatcher(String pattern) {
        int start = 0, end = pattern.length();
        anchoredStart = pattern.startsWith("^");
        if (anchoredStart) start++;
        anchoredEnd = end > start && pattern.charAt(end - 1) == '$' && !escaped(pattern, end - 1);
        if (anchoredEnd) end--;

        List<int[]> texts = new ArrayList<>();
        List<Spec[]> specs = new ArrayList<>();
        List<Spec> gaps = new ArrayList<>();
        List<Integer> text = new ArrayList<>();
        List<Spec> textSpecs = new ArrayList<>();
        Spec spec = PLAIN;
        boolean leading = false, lastWasGap = false;
        for (int i = start; i < end; ) {
            char ch = pattern.charAt(i);
            if (ch == '§') {
                if (i + 1 >= end) throw new IllegalArgumentException("Dangling § in " + pattern);
                char code = pattern.charAt(i + 1);
                if (code == '[') {
                    int close = pattern.indexOf(']', i + 2);
                    if (close == -1 || close >= end) throw new IllegalArgumentException("Unclosed §[ in " + pattern);
                    spec = parseSpec(pattern.substring(i + 2, close), pattern);
                    i = close + 1;
                } else if (code == '?') {
                    spec = ANY;
                    i += 2;
                } else {
                    spec = parseSpec(String.valueOf(code), pattern);
                    i += 2;
                }
                continue;
            }
            String name = null;
            int gapEndIndex = -1;
            if (pattern.startsWith("(?<", i)) {
                int close = pattern.indexOf('>', i + 3);
                if (close == -1 || !pattern.startsWith(".+)", close + 1)) throw new IllegalArgumentException("Groups must be (?<name>.+) in " + pattern);
                name = pattern.substring(i + 3, close);
                gapEndIndex = close + 4;
            } else if (pattern.startsWith(".+", i)) {
                gapEndIndex = i + 2;
            }
            if (gapEndIndex != -1) {
                if (lastWasGap) throw new IllegalArgumentException("Adjacent gaps in " + pattern);
                if (text.isEmpty() && texts.isEmpty()) leading = true;
                else flush(text, textSpecs, texts, specs);
                if (name != null && groups.put(name, gaps.size()) != null) throw new IllegalArgumentException("Duplicate group " + name + " in " + pattern);
                gaps.add(spec);
                lastWasGap = true;
                i = gapEndIndex;
                continue;
            }
            if (ch == '.' || ch == '(' || ch == ')' || ch == '*' || ch == '+' || ch == '?')
                throw new IllegalArgumentException("Unsupported " + ch + " at " + i + " in " + pattern + " (only .+ and (?<name>.+) gaps)");
            if (ch == '^' || ch == '$') throw new IllegalArgumentException("Unescaped " + ch + " inside " + pattern);
            if (ch == '\\') {
                if (i + 1 >= end) throw new IllegalArgumentException("Dangling \\ in " + pattern);
                i++;
            }
            int cp = pattern.codePointAt(i);
            i += Character.charCount(cp);
            text.add(cp);
            textSpecs.add(spec);
            lastWasGap = false;
        }
        trailingGap = lastWasGap && !(texts.isEmpty() && text.isEmpty());
        if (!text.isEmpty()) flush(text, textSpecs, texts, specs);
        leadingGap = leading;
        pieceText = texts.toArray(new int[0][]);
        pieceSpecs = specs.toArray(new Spec[0][]);
        gapSpecs = gaps.toArray(new Spec[0]);
        gapStart = new int[gapSpecs.length];
        gapEnd = new int[gapSpecs.length];
        failure = new int[pieceText.length][];
        reverseFailure = new int[pieceText.length][];
        for (int k = 0; k < pieceText.length; k++) {
            int[] piece = pieceText[k];
            int[] reversed = new int[piece.length];
            for (int i = 0; i < piece.length; i++) reversed[i] = piece[piece.length - 1 - i];
            failure[k] = failureTable(piece);
            reverseFailure[k] = failureTable(reversed);
        }
    }

    private static int[] failureTable(int[] piece) {
        int[] fail = new int[piece.length];
        for (int i = 1, q = 0; i < piece.length; i++) {
            while (q > 0 && piece[i] != piece[q]) q = fail[q - 1];
            if (piece[i] == piece[q]) q++;
            fail[i] = q;
        }
        return fail;
    }

    private static void flush(List<Integer> text, List<Spec> textSpecs, List<int[]> texts, List<Spec[]> specs) {
        texts.add(text.stream().mapToInt(Integer::intValue).toArray());
        specs.add(textSpecs.toArray(new Spec[0]));
        text.clear();
        textSpecs.clear();
    }

    @Override
    public boolean matches(Component component) {
        return run(component);
    }

    @Override
    public ComponentMatch match(Component component) {
        if (!run(component)) return null;
        Flat flat = Flat.of(component);
        matchedText = Arrays.copyOf(flat.codePoints, flat.length);
        return this;
    }

    @Override
    public String group(String name) {
        Integer gap = groups.get(name);
        if (gap == null) throw new IllegalArgumentException("No group " + name);
        return new String(matchedText, gapStart[gap], gapEnd[gap] - gapStart[gap]);
    }

    private boolean run(Component component) {
        Flat flat = Flat.of(component);
        int n = flat.length;
        int pieces = pieceText.length;

        if (pieces == 0) {
            if (gapSpecs.length == 0) return true;
            if (!gapFits(flat, 0, 0, n)) return false;
            gapStart[0] = 0;
            gapEnd[0] = n;
            return true;
        }
        if (leadingGap) return placeFrom(flat, 0, 0, 0);
        if (anchoredStart) return pieceAt(flat, 0, 0) && placeFrom(flat, pieceText[0].length, 1, 0);
        if (pieces == 1 && anchoredEnd && !trailingGap) return pieceAt(flat, 0, n - pieceText[0].length);
        // leftmost first: KMP left to right, stopping at the first hit whose styles and remaining pieces fit
        int[] text = pieceText[0], fail = failure[0], codePoints = flat.codePoints;
        int length = text.length;
        for (int i = 0, q = 0; i < n; i++) {
            int cp = codePoints[i];
            while (q > 0 && text[q] != cp) q = fail[q - 1];
            if (text[q] == cp) q++;
            if (q == length) {
                int position = i - length + 1;
                if (stylesAt(flat, 0, position) && placeFrom(flat, position + length, 1, 0)) return true;
                q = fail[q - 1];
            }
        }
        return false;
    }

    // places pieces first..last right to left after headEnd; gap g sits between headEnd and piece first (if a gap exists there)
    private boolean placeFrom(Flat flat, int headEnd, int first, int firstGap) {
        int n = flat.length;
        int pieces = pieceText.length;
        int gap = gapSpecs.length - 1;
        int boundary = n;

        if (first == pieces) {
            if (trailingGap) {
                if (!gapFits(flat, gap, headEnd, n)) return false;
                gapStart[gap] = headEnd;
                gapEnd[gap] = n;
                return true;
            }
            return !anchoredEnd || headEnd == n;
        }

        for (int k = pieces - 1; k >= first; k--) {
            int length = pieceText[k].length;
            boolean gapAfter = k < pieces - 1 || trailingGap;
            int maxStart, minStart = headEnd + (k > first || leadingGap || first > 0 ? 1 : 0);
            if (k == pieces - 1 && !trailingGap) {
                maxStart = n - length;
                if (anchoredEnd) minStart = Math.max(minStart, maxStart);
            } else {
                maxStart = boundary - length - 1;
            }
            int position = rightmost(flat, k, minStart, maxStart, gapAfter ? gap : -1, boundary);
            if (position < 0) return false;
            if (gapAfter) {
                gapStart[gap] = position + length;
                gapEnd[gap] = boundary;
                gap--;
            }
            boundary = position;
        }
        if (gap >= 0) {
            if (!gapFits(flat, gap, headEnd, boundary)) return false;
            gapStart[gap] = headEnd;
            gapEnd[gap] = boundary;
            return true;
        }
        return boundary == headEnd;
    }

    // rightmost start in [minStart, maxStart] whose text, styles and following gap (if any) fit: KMP on the reversed piece, right to left
    private int rightmost(Flat flat, int piece, int minStart, int maxStart, int gapAfter, int boundary) {
        if (minStart < 0) minStart = 0;
        if (maxStart > flat.length - pieceText[piece].length) maxStart = flat.length - pieceText[piece].length;
        if (minStart > maxStart) return -1;
        int length = pieceText[piece].length;
        if (minStart == maxStart) {
            if (!pieceAt(flat, piece, minStart)) return -1;
            return gapAfter < 0 || gapFits(flat, gapAfter, minStart + length, boundary) ? minStart : -1;
        }
        int[] text = pieceText[piece], fail = reverseFailure[piece], codePoints = flat.codePoints;
        for (int i = maxStart + length - 1, q = 0; i >= minStart; i--) {
            int cp = codePoints[i];
            while (q > 0 && text[length - 1 - q] != cp) q = fail[q - 1];
            if (text[length - 1 - q] == cp) q++;
            if (q == length) {
                if (stylesAt(flat, piece, i) && (gapAfter < 0 || gapFits(flat, gapAfter, i + length, boundary))) return i;
                q = fail[q - 1];
            }
        }
        return -1;
    }

    private boolean stylesAt(Flat flat, int piece, int position) {
        Spec[] specs = pieceSpecs[piece];
        for (int i = 0; i < specs.length; i++) {
            int at = position + i;
            if (!specs[i].matches(flat.rgb[at], flat.flags[at], flat.font[at], flat.shadow[at])) return false;
        }
        return true;
    }

    private boolean pieceAt(Flat flat, int piece, int position) {
        int[] text = pieceText[piece];
        if (position < 0 || position + text.length > flat.length) return false;
        int[] codePoints = flat.codePoints;
        for (int i = 0; i < text.length; i++) if (codePoints[position + i] != text[i]) return false;
        Spec[] specs = pieceSpecs[piece];
        for (int i = 0; i < text.length; i++) {
            int at = position + i;
            if (!specs[i].matches(flat.rgb[at], flat.flags[at], flat.font[at], flat.shadow[at])) return false;
        }
        return true;
    }

    private boolean gapFits(Flat flat, int gap, int from, int to) {
        if (to - from < 1) return false;
        Spec spec = gapSpecs[gap];
        if (spec.any()) return true;
        for (int i = from; i < to; i++) if (!spec.matches(flat.rgb[i], flat.flags[i], flat.font[i], flat.shadow[i])) return false;
        return true;
    }

    private static boolean escaped(String pattern, int index) {
        int backslashes = 0;
        for (int i = index - 1; i >= 0 && pattern.charAt(i) == '\\'; i--) backslashes++;
        return backslashes % 2 == 1;
    }

    private static Spec parseSpec(String body, String pattern) {
        String[] parts = body.split(",", -1);
        int rgb = WHITE, flags = 0;
        FontDescription font = FontDescription.DEFAULT;
        Integer shadow = null;
        int properties = parts[0].indexOf('=') == -1 ? 1 : 0;
        for (char code : (properties == 1 ? parts[0] : "").toCharArray()) {
            ChatFormatting formatting = ChatFormatting.getByCode(code);
            if (formatting == null) throw new IllegalArgumentException("Unknown style code " + code + " in " + pattern);
            if (formatting == ChatFormatting.RESET) continue;
            if (TextColor.fromLegacyFormat(formatting) != null) rgb = TextColor.fromLegacyFormat(formatting).getValue();
            else flags |= flag(formatting);
        }
        for (int i = properties; i < parts.length; i++) {
            int equals = parts[i].indexOf('=');
            if (equals == -1) throw new IllegalArgumentException("Bad style property " + parts[i] + " in " + pattern);
            String key = parts[i].substring(0, equals), value = parts[i].substring(equals + 1);
            switch (key) {
                case "color" -> {
                    if (!value.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Bad color " + value + " in " + pattern);
                    rgb = Integer.parseInt(value.substring(1), 16);
                }
                case "bgcolor" -> {
                    if (value.matches("#[0-9a-fA-F]{6}")) shadow = 0xFF000000 | Integer.parseInt(value.substring(1), 16);
                    else if (value.matches("#[0-9a-fA-F]{8}")) shadow = (int) Long.parseLong(value.substring(1), 16);
                    else throw new IllegalArgumentException("Bad bgcolor " + value + " in " + pattern);
                }
                case "font" -> font = new FontDescription.Resource(Identifier.parse(value));
                default -> throw new IllegalArgumentException("Unknown style property " + key + " in " + pattern);
            }
        }
        return new Spec(false, rgb, flags, font, shadow);
    }

    private static int flag(ChatFormatting formatting) {
        return switch (formatting) {
            case OBFUSCATED -> OBFUSCATED;
            case BOLD -> BOLD;
            case STRIKETHROUGH -> STRIKETHROUGH;
            case UNDERLINE -> UNDERLINED;
            case ITALIC -> ITALIC;
            default -> 0;
        };
    }

    // the last flattened component per thread: every matcher asked about the same component instance reuses it
    static final class Flat {
        private static final ThreadLocal<Flat> CURRENT = ThreadLocal.withInitial(Flat::new);
        private static final int WHITE = 0xFFFFFF;

        Component component;
        int length;
        int[] codePoints = new int[128], rgb = new int[128], flags = new int[128];
        FontDescription[] font = new FontDescription[128];
        Integer[] shadow = new Integer[128];

        static Flat of(Component component) {
            Flat flat = CURRENT.get();
            if (flat.component != component) flat.fill(component);
            return flat;
        }

        private void fill(Component component) {
            this.component = component;
            length = 0;
            component.visit((style, text) -> {
                append(style, text);
                return Optional.empty();
            }, Style.EMPTY);
        }

        private void append(Style style, String text) {
            int baseRgb = style.getColor() == null ? WHITE : style.getColor().getValue();
            int baseFlags = (style.isObfuscated() ? 1 : 0) | (style.isBold() ? 2 : 0) | (style.isStrikethrough() ? 4 : 0)
                    | (style.isUnderlined() ? 8 : 0) | (style.isItalic() ? 16 : 0);
            FontDescription runFont = style.getFont();
            Integer runShadow = style.getShadowColor();
            int currentRgb = baseRgb, currentFlags = baseFlags;
            for (int i = 0, n = text.length(); i < n; ) {
                char ch = text.charAt(i);
                if (ch == '§') {
                    if (i + 1 >= n) break;
                    ChatFormatting formatting = ChatFormatting.getByCode(text.charAt(i + 1));
                    if (formatting == ChatFormatting.RESET) {
                        currentRgb = baseRgb;
                        currentFlags = baseFlags;
                    } else if (formatting != null && TextColor.fromLegacyFormat(formatting) != null) {
                        currentRgb = TextColor.fromLegacyFormat(formatting).getValue();
                        currentFlags = 0;
                    } else if (formatting == ChatFormatting.OBFUSCATED) currentFlags |= 1;
                    else if (formatting == ChatFormatting.BOLD) currentFlags |= 2;
                    else if (formatting == ChatFormatting.STRIKETHROUGH) currentFlags |= 4;
                    else if (formatting == ChatFormatting.UNDERLINE) currentFlags |= 8;
                    else if (formatting == ChatFormatting.ITALIC) currentFlags |= 16;
                    i += 2;
                    continue;
                }
                int cp = text.codePointAt(i);
                i += Character.charCount(cp);
                if (length == codePoints.length) {
                    int capacity = length * 2;
                    codePoints = Arrays.copyOf(codePoints, capacity);
                    rgb = Arrays.copyOf(rgb, capacity);
                    flags = Arrays.copyOf(flags, capacity);
                    font = Arrays.copyOf(font, capacity);
                    shadow = Arrays.copyOf(shadow, capacity);
                }
                codePoints[length] = cp;
                rgb[length] = currentRgb;
                flags[length] = currentFlags;
                font[length] = runFont;
                shadow[length] = runShadow;
                length++;
            }
        }
    }
}
