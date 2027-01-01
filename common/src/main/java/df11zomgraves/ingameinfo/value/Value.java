package df11zomgraves.ingameinfo.value;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import df11zomgraves.ingameinfo.InGameInfoXML;
import df11zomgraves.ingameinfo.gui.overlay.Info;
import df11zomgraves.ingameinfo.tag.TagRegistry;
import net.minecraft.client.Minecraft;

public abstract class Value {
	protected static final Minecraft minecraft = Minecraft.getInstance();
    protected static List<Info> info;

    private String name = null;
    private String[] aliases = new String[0];
    protected String value = "";
    public final List<Value> values = new ArrayList<Value>();

    public Value setName(final String name) {
        this.name = name;
        return this;
    }

    public String getName() {
        return this.name;
    }

    public Value setAliases(final String... aliases) {
        this.aliases = aliases;
        return this;
    }

    public String[] getAliases() {
        return this.aliases;
    }

    public String getType() {
        return ValueRegistry.INSTANCE.forClass(getClass());
    }

    public Value setRawValue(final String value, final boolean isText) {
        this.value = "";
        return this;
    }

    public String getRawValue(final boolean isText) {
        return this.value;
    }

    protected String replaceVariables(final String str) {
        if (str.indexOf('{') < 0) return str;
        return Expression.replaceInText(str, this::replaceTags, true);
    }

    private String replaceTags(final String str) {
        StringBuilder result = null;
        int from = 0;
        for (int open = str.indexOf('{'); open >= 0; open = str.indexOf('{', open + 1)) {
            int end = open + 1;
            while (end < str.length()) {
                final char c = str.charAt(end);
                if (!(c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9')) break;
                end++;
            }
            if (end == open + 1 || end == str.length() || str.charAt(end) != '}') continue;
            final String replacement = getVariableValue(str.substring(open + 1, end));
            if (open == 0 && end + 1 == str.length()) return replacement;
            if (result == null) result = new StringBuilder(str.length());
            result.append(str, from, open).append(replacement);
            from = end + 1;
            open = end;
        }
        return result == null ? str : result.append(str, from, str.length()).toString();
    }

    public abstract boolean isSimple();

    public abstract boolean isValidSize();

    public abstract String getValue();

    public boolean isValid() {
        return true;
    }

    protected String getValue(final int index) {
        return this.values.get(index).getReplacedValue();
    }

    protected int getIntValue() {
        return Integer.parseInt(getReplacedValue());
    }

    protected int getIntValue(final int index) {
        return Integer.parseInt(getValue(index));
    }

    protected long getLongValue(final int index) {
        return Long.parseLong(getValue(index));
    }

    protected double getDoubleValue() {
        return Double.parseDouble(getReplacedValue());
    }

    protected double getDoubleValue(final int index) {
        return Double.parseDouble(getValue(index));
    }

    protected boolean getBooleanValue() {
        return parseBoolean(getReplacedValue());
    }

    protected boolean getBooleanValue(final int index) {
        return parseBoolean(getValue(index));
    }

    private static boolean parseBoolean(final String value) {
        return Boolean.parseBoolean(value) || "1".equals(value);
    }

    protected String getVariableValue(final String var) {
        try {
            final String value = TagRegistry.INSTANCE.getValue(var);
            if (value != null) {
                return value;
            }
        } catch (final Exception e) {
        	InGameInfoXML.logger.debug("Failed to get value!", e);
            return "{" + var + "}";
        }

        return "{" + var + "}";
    }

    public String getReplacedValue() {
        return replaceVariables(getValue());
    }

    @Override
    public String toString() {
        return String.format(Locale.ENGLISH, "[%s] '%s'", getClass(), this.value);
    }

    public static void setInfo(final List<Info> info) {
        Value.info = info;
    }

    public static Value fromString(final String str) {
        return ValueRegistry.INSTANCE.forName(str);
    }

    public static String toString(final Value value) {
        return ValueRegistry.INSTANCE.forClass(value.getClass());
    }
}
