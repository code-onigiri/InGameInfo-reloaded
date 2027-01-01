package df11zomgraves.ingameinfo;

import df11zomgraves.ingameinfo.gui.overlay.InfoText;
import df11zomgraves.ingameinfo.integration.Ae2Integration;
import df11zomgraves.ingameinfo.integration.Reflect;
import df11zomgraves.ingameinfo.tag.TagRegistry;
import df11zomgraves.ingameinfo.value.ExpressionChecks;

public final class HudChecks {
    public static void main(final String[] args) {
        ExpressionChecks.main(args);
        final HudLayout hud = new HudLayout();
        final InfoText first = new InfoText(null, "");
        final InfoText second = new InfoText(null, "");
        hud.icons.add(first);
        hud.icons.add(second);
        final String text = hud.placeIcons("A{ICON|  }B{ICON| }C", s -> s.length() * 3);
        if (!"A  B C".equals(text) || first.x != 3 || second.x != 12) {
            throw new AssertionError("Wrong icon spacing or position: " + text);
        }
        if (!"{ICON|x}".equals(hud.placeIcons("{ICON|x}", String::length)) || !hud.icons.isEmpty()) {
            throw new AssertionError("Invalid markers must not draw queued icons");
        }
        final java.awt.Point point = new java.awt.Point(1, 2);
        Reflect.field(point, "x");
        point.x = 3;
        if (!Integer.valueOf(3).equals(Reflect.field(point, "x")) || Reflect.field(point, "missing") != null
                || !Long.valueOf(Long.MAX_VALUE).equals(Reflect.staticField("java.lang.Long", "MAX_VALUE"))
                || !"bc".equals(Reflect.call("abc", "substring", 1))
                || !"b".equals(Reflect.call("abc", "substring", 1, 2))
                || !"fallback".equals(Reflect.call(java.util.Optional.empty(), "orElse", "fallback"))) {
            throw new AssertionError("Reflective lookups must cache members, not their values");
        }
        Ae2Integration.register();
        Ae2Integration.applyServerInfo(new Ae2Integration.NetworkInfo("block", true, 7, "default", 2.5, 4, 1, 0.5, 1));
        if (!"2.5".equals(TagRegistry.INSTANCE.getValue("ae2gridpowerover"))
                || !"7".equals(TagRegistry.INSTANCE.getValue("ae2channels"))) {
            throw new AssertionError("AE2 fractional power and legacy aliases must resolve");
        }
        Ae2Integration.applyServerInfo(null);
        if (!"none".equals(TagRegistry.INSTANCE.getValue("ae2networkover"))
                || !"0".equals(TagRegistry.INSTANCE.getValue("ae2channelsover"))) {
            throw new AssertionError("AE2 tags must not retain the previous grid");
        }
    }
}
