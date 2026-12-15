package com.urntt.modlist.gametest;

import com.urntt.modlist.ModListClient;
import com.urntt.modlist.compat.OneConfigBridge;
import com.urntt.modlist.config.ConfigMode;
import com.urntt.modlist.config.ModListConfig;
import com.urntt.modlist.config.ModListSettings;
import com.urntt.modlist.config.Profile;
import com.urntt.modlist.config.ReportMode;
import com.urntt.modlist.config.ServerProfile;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared helpers for the client game tests.
 */
@SuppressWarnings("UnstableApiUsage")
final class GameTestSupport {
	static final Logger LOGGER = LoggerFactory.getLogger("modlist-gametest");

	private GameTestSupport() {
	}

	/** Changes the mod's configuration on the client thread. */
	static void configure(final ClientGameTestContext context, final Consumer<ModListConfig> change) {
		context.runOnClient(client -> change.accept(ModListClient.config()));
	}

	/**
	 * Restores custom mode and the default profile's defaults, removes every server profile, and restores OneConfig's
	 * defaults if it is installed.
	 */
	static void resetConfig(final ClientGameTestContext context) {
		configure(context, config -> {
			config.setMode(ConfigMode.CUSTOM);
			resetOneConfig();
			config.setJoinNotices(true);
			for (ServerProfile server : config.serverProfiles()) {
				config.removeServerProfile(server);
			}
			resetProfile(config.defaultProfile());
		});
	}

	/**
	 * Forgets the chosen mode, as in a configuration file without one. The mod offers no way to do that, so this uses
	 * reflection.
	 */
	static void clearMode(final ModListConfig config) {
		try {
			Field settingsField = ModListConfig.class.getDeclaredField("settings");
			settingsField.setAccessible(true);
			Object settings = settingsField.get(config);
			Field mode = settings.getClass().getDeclaredField("mode");
			mode.setAccessible(true);
			mode.set(settings, null);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("cannot clear the configuration mode", e);
		}
	}

	/** Sets every setting of {@code profile} to its default. */
	static void resetProfile(final Profile profile) {
		profile.setBrand("");
		profile.setHiddenNamespaces(List.of());
		profile.setFakeChannels(List.of());
		profile.setReportMode(ReportMode.ACTUAL);
		profile.setIgnoreUnknownRegistryEntries(false);
		profile.setIgnoreModProtocolMismatches(false);
		profile.setPlaceholders(Map.of());
		profile.setProtectHiddenTranslations(true);
	}

	/** The settings OneConfig holds, if it is installed. */
	static ModListSettings oneConfig() {
		return OneConfigBridge.settings().orElseThrow(() -> new AssertionError("OneConfig should be installed"));
	}

	/**
	 * Sets a field of the settings OneConfig holds, as OneConfig's screen would. The tests use reflection so that they
	 * compile without OneConfig.
	 */
	static void setOneConfig(final String field, final Object value) {
		ModListSettings settings = oneConfig();
		try {
			settings.getClass().getField(field).set(settings, value);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("cannot set OneConfig field " + field, e);
		}
	}

	/** Restores the defaults of the settings OneConfig holds, if it is installed. */
	static void resetOneConfig() {
		if (!OneConfigBridge.isAvailable()) {
			return;
		}
		setOneConfig("enabled", true);
		setOneConfig("joinNotices", true);
		setOneConfig("ignoreUnknownRegistryEntries", false);
		setOneConfig("ignoreModProtocolMismatches", false);
		setOneConfig("blockPlaceholder", "");
		setOneConfig("itemPlaceholder", "");
		setOneConfig("entityTypePlaceholder", "");
		setOneConfig("reportMode", ReportMode.ACTUAL.ordinal());
		setOneConfig("brand", "");
		setOneConfig("hiddenNamespaces", new ArrayList<String>());
		setOneConfig("fakeChannels", new ArrayList<String>());
		setOneConfig("protectHiddenTranslations", true);
	}

	static void switchLanguage(final ClientGameTestContext context, final String language) {
		CompletableFuture<Void> reload = context.computeOnClient(client -> {
			client.getLanguageManager().setSelected(language);
			client.options.languageCode = language;
			return client.reloadResourcePacks();
		});
		context.waitFor(client -> reload.isDone() && client.gui.overlay() == null);
	}

	static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	static void checkEquals(final Object expected, final Object actual, final String what) {
		if (!Objects.equals(expected, actual)) {
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
		}
	}
}
