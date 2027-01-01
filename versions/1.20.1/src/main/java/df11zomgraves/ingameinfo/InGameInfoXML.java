package df11zomgraves.ingameinfo;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import df11zomgraves.ingameinfo.api.PluginLoader;
import df11zomgraves.ingameinfo.client.ClientSetup;
import df11zomgraves.ingameinfo.command.arguments.InGameInfoArgumentTypes;
import df11zomgraves.ingameinfo.handler.ConfigurationHandler;
import df11zomgraves.ingameinfo.handler.Ticker;
import df11zomgraves.ingameinfo.network.PacketHandler;
import df11zomgraves.ingameinfo.reference.Names;
import df11zomgraves.ingameinfo.tag.TagRegistry;
import df11zomgraves.ingameinfo.value.ValueRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(Names.MODID)
public class InGameInfoXML {
	public static Logger logger = LogManager.getLogger(Names.MODID);
	public static long seed = 0;
	public static double mspt = -1;
	public static double tps = -1;
	public static boolean serverInstalled = false;
	public static boolean existMSPT = false;
	/** True while the seed was set locally via /igi setseed; a late seed response must not overwrite it. */
	public static boolean seedSetLocally = false;
	/** Time the first still-unanswered MSPT request was sent, or 0 when none is outstanding. */
	public static long msptRequestSentAt = 0;

	public InGameInfoXML(FMLJavaModLoadingContext context) {
		PacketHandler.init();
		IEventBus modEventBus = context.getModEventBus();
		if (FMLEnvironment.dist == Dist.CLIENT) {
			ClientSetup.registerConfigScreen();
			ConfigurationHandler.migrateLegacyConfig();
			context.registerConfig(ModConfig.Type.CLIENT, ConfigurationHandler.SPEC);
		}
		modEventBus.addListener(this::clientSetup);
		InGameInfoArgumentTypes.COMMAND_ARGUMENT_TYPES.register(modEventBus);
	}

	public static boolean isModLoaded(final String modId) {
		return ModList.get() != null && ModList.get().isLoaded(modId);
	}

	private void clientSetup(final FMLClientSetupEvent event) {
		if (FMLLoader.getLoadingModList().getModFileById("chloride") != null)
			logger.warn("Chloride installed. may cause FPS do not display. use Xenon instead.");
		
		IEventBus bus = MinecraftForge.EVENT_BUS;
		// InGameInfoCore has no @SubscribeEvent methods; Ticker drives it directly.
		bus.register(Ticker.INSTANCE);
		ValueRegistry.INSTANCE.init();
		TagRegistry.INSTANCE.init();
		PluginLoader.load();
		InGameInfoCore core = InGameInfoCore.INSTANCE;
		Path configPath = FMLPaths.CONFIGDIR.get();
		Path modConfigPath = Paths.get(configPath.toAbsolutePath().toString());
		core.setConfigDirectory(modConfigPath.toFile());
		core.setConfigFile(ConfigurationHandler.configName);
		core.reloadConfig();
		event.enqueueWork(InGameInfoArgumentTypes::registerArgumentTypes);
	}
}
