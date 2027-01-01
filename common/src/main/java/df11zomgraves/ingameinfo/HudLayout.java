package df11zomgraves.ingameinfo;

import df11zomgraves.ingameinfo.gui.overlay.Info;
import df11zomgraves.ingameinfo.gui.overlay.InfoText;
import df11zomgraves.ingameinfo.handler.ConfigurationHandler;
import df11zomgraves.ingameinfo.reference.Alignment;
import df11zomgraves.ingameinfo.tag.Tag;
import df11zomgraves.ingameinfo.value.Value;
import df11zomgraves.ingameinfo.value.ValueComplex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Render-thread state shared by all loaders. Only drawing depends on the graphics API. */
final class HudLayout {
    private static final Alignment[] ALIGNMENTS = Alignment.values();
    private final Matcher marker = Pattern.compile("\\{ICON\\|( *)\\}").matcher("");
    private final StringBuilder buffer = new StringBuilder();
    final List<Info> lines = new ArrayList<>();
    final List<Info> icons = new ArrayList<>();

    void update(final Minecraft client, final Map<Alignment, List<List<Value>>> format) {
        lines.clear();
        if (client.level == null || client.player == null) {
            return;
        }
        Tag.setWorld(client.level);
        Tag.setPlayer(client.player);
        try {
            final int width = (int) (client.getWindow().getGuiScaledWidth() / ConfigurationHandler.scale);
            final int height = (int) (client.getWindow().getGuiScaledHeight() / ConfigurationHandler.scale);
            final Font font = client.font;
            final int step = font.lineHeight + 1;
            for (final Alignment alignment : ALIGNMENTS) {
                final List<List<Value>> group = format.get(alignment);
                if (group == null) continue;
                final int first = lines.size();
                for (final List<Value> line : group) {
                    icons.clear();
                    final String raw = evaluate(line);
                    if (raw.isEmpty()) continue;
                    final String text = placeIcons(raw, font::width);
                    final int x = alignment.getX(width, alignment.needsTextWidth() ? font.width(text) : 0);
                    final InfoText row = new InfoText(font, text, x, 0);
                    for (int i = 0; i < icons.size(); i++) row.children.add(icons.get(i));
                    lines.add(row);
                }
                int y = alignment.getY(height, (lines.size() - first) * step);
                for (int i = first; i < lines.size(); i++, y += step) lines.get(i).y = y;
            }
        } finally {
            icons.clear();
            Tag.setWorld(null);
            Tag.setPlayer(null);
        }
        ValueComplex.ValueFile.tick();
    }

    private String evaluate(final List<Value> line) {
        buffer.setLength(0);
        for (final Value value : line) {
            try {
                if (value.isValidSize()) {
                    final String result = value.getReplacedValue();
                    if (line.size() == 1 && result != null) return result;
                    buffer.append(result);
                }
            } catch (final Exception e) {
                InGameInfoXML.logger.debug("Failed to get value!", e);
                buffer.append("null");
            }
        }
        return buffer.toString();
    }

    // Measure the already expanded prefix so earlier icons and formatting affect later positions.
    String placeIcons(final String raw, final ToIntFunction<String> width) {
        int placed = 0;
        int from = 0;
        if (raw.indexOf("{ICON|") >= 0) {
            buffer.setLength(0);
            marker.reset(raw);
            while (marker.find()) {
                buffer.append(raw, from, marker.start());
                if (placed < icons.size()) {
                    icons.get(placed++).x = buffer.isEmpty() ? 0 : width.applyAsInt(buffer.toString());
                }
                buffer.append(raw, marker.start(1), marker.end(1));
                from = marker.end();
            }
            marker.reset("");
        }
        // Conditions can evaluate an icon without emitting its marker.
        while (icons.size() > placed) icons.remove(icons.size() - 1);
        return from == 0 ? raw : buffer.append(raw, from, raw.length()).toString();
    }
}
