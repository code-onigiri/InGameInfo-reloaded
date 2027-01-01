package df11zomgraves.ingameinfo.integration;

import df11zomgraves.ingameinfo.tag.TagRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/** Optional Mekanism radiation and held-item energy tags. */
public final class MekanismIntegration {
    private static final String MANAGER = "mekanism.api.radiation.IRadiationManager";
    private static final String ATTACHMENTS = "mekanism.common.registries.MekanismAttachmentTypes";
    private static final String CAPABILITIES = "mekanism.common.capabilities.Capabilities";
    private static final String CLIENT_RADIATION = "mekanism.common.lib.radiation.ClientRadiation";
    private static final String RADIATION_MANAGER = "mekanism.common.lib.radiation.RadiationManager";

    private MekanismIntegration() {
    }

    private static Player player() {
        return Minecraft.getInstance().player;
    }

    private static Object cachedManager;
    private static boolean managerResolved;
    private static Object cachedAttachment;
    private static boolean attachmentResolved;
    private static Object cachedRadiationCapability;
    private static boolean radiationCapabilityResolved;
    private static Object cachedEnergyCapability;
    private static boolean energyCapabilityResolved;
    private static boolean forgeEnergy;
    private static Boolean clientRadiation;

    private static Object manager() {
        if (!managerResolved) {
            cachedManager = Reflect.staticField(MANAGER, "INSTANCE");
            managerResolved = true;
        }
        return cachedManager;
    }

    private static boolean hasClientRadiation() {
        if (clientRadiation == null) {
            clientRadiation = Reflect.cls(CLIENT_RADIATION) != null;
        }
        return clientRadiation;
    }

    private static double number(final Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0D;
    }

    private static double personal() {
        final Player player = player();
        if (player == null) {
            return 0.0D;
        }
        if (!attachmentResolved) {
            cachedAttachment = Reflect.staticField(ATTACHMENTS, "RADIATION");
            attachmentResolved = true;
        }
        if (cachedAttachment != null) {
            final Object value = Reflect.call(player, "getData", cachedAttachment);
            if (value instanceof Number) {
                return ((Number) value).doubleValue();
            }
        }
        if (!radiationCapabilityResolved) {
            cachedRadiationCapability = Reflect.staticField(CAPABILITIES, "RADIATION_ENTITY");
            radiationCapabilityResolved = true;
        }
        if (cachedRadiationCapability == null) {
            return 0.0D;
        }
        Object optional = Reflect.call(player, "getCapability", cachedRadiationCapability, null);
        if (optional == null) {
            optional = Reflect.call(player, "getCapability", cachedRadiationCapability);
        }
        return number(Reflect.call(Reflect.call(optional, "orElse", (Object) null), "getRadiation"));
    }

    private static double environmental() {
        if (hasClientRadiation()) {
            return number(Reflect.callStatic(CLIENT_RADIATION, "getClientEnvironmentalRadiation"));
        }
        return number(Reflect.call(Reflect.callStatic(RADIATION_MANAGER, "get"), "getClientEnvironmentalRadiation"));
    }

    private static double maximum() {
        if (hasClientRadiation()) {
            return number(Reflect.callStatic(CLIENT_RADIATION, "getClientMaxMagnitude"));
        }
        return number(Reflect.call(Reflect.callStatic(RADIATION_MANAGER, "get"), "getClientMaxMagnitude"));
    }

    private static String severity() {
        final Object scale = hasClientRadiation()
                ? Reflect.callStatic(CLIENT_RADIATION, "getClientScale")
                : Reflect.call(Reflect.callStatic(RADIATION_MANAGER, "get"), "getClientScale");
        return scale == null ? "none" : scale.toString().toLowerCase(Locale.ENGLISH);
    }

    private static boolean enabled() {
        final Object value = Reflect.call(manager(), "isRadiationEnabled");
        return value instanceof Boolean && (Boolean) value;
    }

    private static Object energyHandler() {
        final Player player = player();
        if (player == null || player.getMainHandItem().isEmpty()) return null;
        if (!energyCapabilityResolved) {
            final Object strict = Reflect.staticField(CAPABILITIES, "STRICT_ENERGY");
            // NeoForge wraps the item capability; Forge wraps the resulting handler instead.
            cachedEnergyCapability = Reflect.call(strict, "item");
            forgeEnergy = cachedEnergyCapability == null;
            if (forgeEnergy) cachedEnergyCapability = strict;
            energyCapabilityResolved = true;
        }
        if (cachedEnergyCapability == null) return null;
        final Object capability = Reflect.call(player.getMainHandItem(), "getCapability", cachedEnergyCapability);
        final Object handler = forgeEnergy ? Reflect.call(capability, "orElse", (Object) null) : capability;
        return number(Reflect.call(handler, "getEnergyContainerCount")) > 0 ? handler : null;
    }

    private static String heldEnergy(final String method) {
        // Preserve the full long (NeoForge) or FloatingLong (Forge), even above 2^53 J.
        final Object energy = Reflect.call(energyHandler(), method, 0);
        return energy instanceof Number ? energy.toString() : "0";
    }

    private static String dose(final double value) {
        return String.format(Locale.ENGLISH, "%.3f", !Double.isFinite(value) || value <= 0.0D ? 0.0D : value);
    }

    public static class Personal extends IntegrationTag {
        public Personal() { super("mekanism"); }
        @Override protected String value() { return dose(enabled() ? personal() : 0.0D); }
    }

    public static class Environmental extends IntegrationTag {
        public Environmental() { super("mekanism"); }
        @Override protected String value() { return dose(enabled() ? environmental() : 0.0D); }
    }

    public static class Maximum extends IntegrationTag {
        public Maximum() { super("mekanism"); }
        @Override protected String value() { return dose(enabled() ? maximum() : 0.0D); }
    }

    public static class Severity extends IntegrationTag {
        public Severity() { super("mekanism"); }
        @Override protected String value() { return enabled() ? severity() : "none"; }
    }

    public static class Enabled extends IntegrationTag {
        public Enabled() { super("mekanism"); }
        @Override protected String value() { return enabled() ? "true" : "false"; }
    }

    public static class Percent extends IntegrationTag {
        public Percent() { super("mekanism"); }
        @Override protected String value() {
            if (!enabled()) return "0.0";
            final double max = maximum();
            return String.format(Locale.ENGLISH, "%.1f", max <= 0.0D ? 0.0D : environmental() * 100.0D / max);
        }
    }

    public static class HeldEnergy extends IntegrationTag {
        public HeldEnergy() { super("mekanism"); }
        @Override protected String value() { return heldEnergy("getEnergy"); }
    }

    public static class HeldEnergyMax extends IntegrationTag {
        public HeldEnergyMax() { super("mekanism"); }
        @Override protected String value() { return heldEnergy("getMaxEnergy"); }
    }

    public static class HeldEnergyPercent extends IntegrationTag {
        public HeldEnergyPercent() { super("mekanism"); }
        @Override protected String value() {
            final Object handler = energyHandler();
            final double max = number(Reflect.call(handler, "getMaxEnergy", 0));
            return max <= 0 ? "0.0" : String.format(Locale.ENGLISH, "%.1f", number(Reflect.call(handler, "getEnergy", 0)) * 100.0D / max);
        }
    }

    public static void register() {
        TagRegistry.INSTANCE.register(new Personal().setName("mekanismradiation"));
        TagRegistry.INSTANCE.register(new Environmental().setName("mekanismradiationlevel"));
        TagRegistry.INSTANCE.register(new Maximum().setName("mekanismradiationmax"));
        TagRegistry.INSTANCE.register(new Severity().setName("mekanismradiationseverity"));
        TagRegistry.INSTANCE.register(new Enabled().setName("mekanismradiationenabled"));
        TagRegistry.INSTANCE.register(new Percent().setName("mekanismradiationpercent"));
        TagRegistry.INSTANCE.register(new HeldEnergy().setName("mekanismheldenergy"));
        TagRegistry.INSTANCE.register(new HeldEnergyMax().setName("mekanismheldenergymax"));
        TagRegistry.INSTANCE.register(new HeldEnergyPercent().setName("mekanismheldenergypercent"));
    }
}
