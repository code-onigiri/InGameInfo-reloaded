package df11zomgraves.ingameinfo.value;

public final class ExpressionChecks {
    public static void main(final String[] args) {
        check("{health}{health} / {health}", "2020 / 20");
        check("{a_b} {} {unknown} {health} {", "{a_b} {} {unknown} 20 {");
        check("{health}{{ 2 + 3 }}{health}", "20520");
        check("{price} {health}", "$1\\{health} 20");
        check("$a{{ format(\"%1$d\", 42) }}", "\u00a7a42");
        check("{{ format(\"%1$.2f %1$+d\", 42) }}", "42.00 +42");
        check("{{ format(\"%d %<.2f\", 42) }}", "42 42.00");
        check("{{ format(\"%c %c\", 128512, \"😀x\") }}", "😀 😀");
        check("{health} {{ \"{health}\" $a", "20 {{ \"{health}\" $a");
        check("{{ \"}}\" }} {health}", "}} 20");
        check("{{ format(\"%2$s %1$s %s %5%\", \"A\", \"B\") }}", "B A A     %");
        check("{{ format(\"%<<d\", 42) }}", "{{ format(\"%<<d\", 42) }}");
        check("{{ format(\"%2$d\", 42) }}", "{{ format(\"%2$d\", 42) }}");
        check("{{ \"broken }} {{ 2 + 3 }}", "{{ \"broken }} 5");
        check("{{ 1 / 0 }} {{ 1 % 0 }}", "{{ 1 / 0 }} {{ 1 % 0 }}");
        final String raw = "§? $a{{ format(\"%1$d\", 42) }}";
        if (!raw.equals(new ValueSimple.ValueString().setRawValue(raw, false).getRawValue(false))) {
            throw new AssertionError("Saving a HUD line must preserve literal section signs and format specifiers");
        }
    }

    private static void check(final String input, final String expected) {
        final Value value = new ValueSimple.ValueString() {
            @Override
            protected String getVariableValue(final String tag) {
                if ("price".equals(tag)) return "$1\\{health}";
                return "health".equals(tag) ? "20" : super.getVariableValue(tag);
            }
        }.setRawValue(input, false);
        final String actual = value.getReplacedValue();
        if (!expected.equals(actual)) {
            throw new AssertionError(input + ": expected [" + expected + "], got [" + actual + "]");
        }
    }
}
