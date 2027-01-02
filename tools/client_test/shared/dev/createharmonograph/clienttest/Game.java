package dev.createharmonograph.clienttest;

import java.io.File;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Controls the game from another thread. The same code runs on every version, so the few things that have another name or place
 * in some of them are looked up while it runs.
 */
final class Game {

	private static final int GUI_SCALE = 2;
	private static final int PONDER_SCENE_SECONDS = 120;

	private final Minecraft mc = Minecraft.getInstance();
	private int checks;
	private int failures;
	private int pictures;

	// Waiting

	<T> T onClient(Callable<T> task) {
		return on(mc, task);
	}

	<T> T onServer(Callable<T> task) {
		return on(server(), task);
	}

	private static <T> T on(Executor thread, Callable<T> task) {
		CompletableFuture<T> result = new CompletableFuture<>();
		thread.execute(() -> {
			try {
				result.complete(task.call());
			} catch (Throwable error) {
				result.completeExceptionally(error);
			}
		});
		try {
			return result.get(5, TimeUnit.MINUTES);
		} catch (Exception error) {
			throw new IllegalStateException(error.getCause() == null ? error : error.getCause());
		}
	}

	void waitFor(String what, int seconds, BooleanSupplier condition) {
		long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
		while (!condition.getAsBoolean()) {
			if (System.nanoTime() > end)
				throw new IllegalStateException("Waited " + seconds + " seconds until " + what);
			pause(100);
		}
	}

	/** Prints whether something is true, or becomes true soon. */
	void check(String what, BooleanSupplier condition) {
		checks++;
		try {
			waitFor(what, 20, condition);
			print("ok " + what);
		} catch (RuntimeException error) {
			failures++;
			print("FAILED " + what + ": " + error.getMessage());
		}
	}

	void fail(Throwable error) {
		failures++;
		print("FAILED " + error);
		error.printStackTrace();
	}

	void finish() {
		print("done: " + checks + " checks, " + pictures + " pictures, " + failures + " failures");
		mc.execute(mc::stop);
	}

	private static void print(String text) {
		System.out.println("[client test] " + text);
	}

	static void pause(int milliseconds) {
		try {
			Thread.sleep(milliseconds);
		} catch (InterruptedException error) {
			throw new IllegalStateException(error);
		}
	}

	// The world

	void openNewWorld() {
		waitFor("the title screen", 600, () -> mc.isRunning() && onClient(() -> screen() instanceof TitleScreen
			&& find(mc, "overlay") == null));
		onClient(() -> {
			createWorld();
			return null;
		});
		waitFor("the world", 300, () -> server() != null && onClient(() -> mc.player != null && mc.level != null
			&& screen() == null));
	}

	/** A flat one, where cheats are allowed. */
	private void createWorld() {
		String name = "client-test-" + System.currentTimeMillis();
		WorldOptions options = new WorldOptions(1, false, false);
		Function<HolderLookup.Provider, Object> flat = registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
			.getOrThrow(WorldPresets.FLAT)
			.value()
			.createWorldDimensions();
		Object flows = mc.createWorldOpenFlows();
		Method create = method(flows.getClass(), "createFreshLevel");
		List<Object> arguments = new ArrayList<>(List.of(name, settings(name), options, flat));
		if (create.getParameterCount() == 5)
			arguments.add(null);
		invoke(create, flows, arguments.toArray());
	}

	private static LevelSettings settings(String name) {
		return (LevelSettings) build(shortest(LevelSettings.class), name);
	}

	/** Some loaders add one with more parameters. */
	private static Constructor<?> shortest(Class<?> type) {
		return Stream.of(type.getConstructors())
			.min(Comparator.comparing(Constructor::getParameterCount))
			.orElseThrow();
	}

	/** Fills in every parameter by its type, because their order isn't the same in every version. */
	private static Object build(Constructor<?> constructor, String name) {
		Class<?>[] types = constructor.getParameterTypes();
		Object[] arguments = new Object[types.length];
		int lastBoolean = List.of(types)
			.lastIndexOf(boolean.class);
		for (int i = 0; i < types.length; i++) {
			if (types[i] == String.class)
				arguments[i] = name;
			else if (types[i] == GameType.class)
				arguments[i] = GameType.CREATIVE;
			else if (types[i] == Difficulty.class)
				arguments[i] = Difficulty.PEACEFUL;
			else if (types[i] == WorldDataConfiguration.class)
				arguments[i] = WorldDataConfiguration.DEFAULT;
			else if (types[i] == boolean.class)
				// "Hardcore" and "locked" come first, and "commands are allowed" is the last one.
				arguments[i] = i == lastBoolean && constructor.getDeclaringClass() == LevelSettings.class;
			else
				arguments[i] = build(shortest(types[i]), name);
		}
		try {
			return constructor.newInstance(arguments);
		} catch (ReflectiveOperationException error) {
			throw new IllegalStateException(error);
		}
	}

	MinecraftServer server() {
		return mc.getSingleplayerServer();
	}

	LocalPlayer player() {
		return mc.player;
	}

	ServerPlayer serverPlayer() {
		return server().getPlayerList()
			.getPlayers()
			.get(0);
	}

	void command(String command) {
		onServer(() -> {
			server().getCommands()
				.performPrefixedCommand(server().createCommandSourceStack()
					.withSuppressedOutput(), command);
			return null;
		});
	}

	<T extends BlockEntity> T serverBlockEntity(BlockPos pos, Class<T> type) {
		return as(type, server().overworld()
			.getBlockEntity(pos));
	}

	<T extends BlockEntity> T clientBlockEntity(BlockPos pos, Class<T> type) {
		return as(type, mc.level.getBlockEntity(pos));
	}

	private static <T> T as(Class<T> type, Object thing) {
		return type.isInstance(thing) ? type.cast(thing) : null;
	}

	// The player

	void fly() {
		onClient(() -> {
			mc.player.getAbilities().flying = true;
			mc.player.onUpdateAbilities();
			return null;
		});
	}

	/** Puts the player's eyes somewhere, and turns them to something. */
	void look(double x, double y, double z, double atX, double atY, double atZ) {
		double dx = atX - x;
		double dy = atY - y;
		double dz = atZ - z;
		double yaw = Math.toDegrees(Math.atan2(-dx, dz));
		double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		double feet = y - mc.player.getEyeHeight();
		String teleport = String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", x, feet, z, yaw, pitch);
		waitFor("the player is there", 60, () -> {
			// Someone who isn't flying yet starts to fall right away, so that takes another try.
			fly();
			command(teleport);
			pause(200);
			return onClient(() -> mc.player.position()
				.distanceTo(new Vec3(x, feet, z)) < 0.1);
		});
	}

	/** By its id, because dyes don't have the same place in the code of every version. */
	void hold(String item) {
		command("item replace entity @a weapon.mainhand with " + item);
		waitFor("the player holds " + item, 30, () -> onClient(() -> BuiltInRegistries.ITEM.getKey(mc.player
			.getMainHandItem()
			.getItem())
			.toString()
			.equals(item)));
	}

	/** A right click on the middle of a block's side. */
	void use(BlockPos pos, Direction side) {
		onClient(() -> {
			Vec3 middle = Vec3.atCenterOf(pos)
				.add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
			return mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(middle, side, pos, false));
		});
		pause(300);
	}

	/** A short press on the right mouse button, which also goes past everything that Create does with it. */
	void useWhatIsAhead() {
		onClient(() -> invoke(method(Minecraft.class, "startUseItem"), mc));
		pause(500);
	}

	/** Holds the right mouse button on the panel in the middle of the screen, moves the mouse, and lets go. */
	void useValuePanel(String picture, int pixels) {
		mc.execute(() -> mc.options.keyUse.setDown(true));
		waitFor("the values are on the screen", 30, () -> onClient(() -> screen() != null && screen().getClass()
			.getSimpleName()
			.equals("ValueSettingsScreen")));
		mc.execute(() -> mc.options.keyUse.setDown(false));
		pause(700);
		xdotool("mousemove_relative", "--", "" + pixels, "0");
		screenshot(picture);
		xdotool("mousedown", "3");
		xdotool("mouseup", "3");
		waitFor("the values are gone", 30, () -> onClient(() -> screen() == null));
	}

	// The screen

	Screen screen() {
		Object holder = hasField(Minecraft.class, "screen") ? mc : mc.gui;
		return (Screen) get(holder, "screen");
	}

	void setScreen(Screen screen) {
		Object holder = hasField(Minecraft.class, "screen") ? mc : mc.gui;
		invoke(method(holder.getClass(), "setScreen"), holder, screen);
	}

	/** Like the Escape key. Some screens only send what the player chose when they close. */
	void closeScreen() {
		onClient(() -> {
			screen().onClose();
			return null;
		});
		waitFor("the screen is gone", 30, () -> onClient(() -> screen() == null));
	}

	/** Like scrolling over the first choice on the screen of a Display Link. */
	void nextDisplaySource() {
		onClient(() -> {
			Object selector = get(screen(), "sourceTypeSelector");
			int now = (int) invoke(method(selector.getClass(), "getState"), selector);
			invoke(method(selector.getClass(), "setState"), selector, now + 1);
			return invoke(method(selector.getClass(), "onChanged"), selector);
		});
	}

	/** What the first line of a Display Board says. */
	String displayText(BlockPos pos) {
		Object board = mc.level.getBlockEntity(pos);
		Object controller = invoke(method(board.getClass(), "getController"), board);
		if (controller == null)
			return "";
		Object line = ((List<?>) invoke(method(controller.getClass(), "getLines"), controller)).get(0);
		StringBuilder text = new StringBuilder();
		for (Object section : (List<?>) invoke(method(line.getClass(), "getSections"), line))
			text.append(((Component) invoke(method(section.getClass(), "getText"), section)).getString());
		return text.toString();
	}

	/** Moves the real mouse to a slot of the screen that is open. */
	void hoverSlot(int number) {
		int[] pos = onClient(() -> {
			Slot slot = ((AbstractContainerMenu) mc.player.containerMenu).getSlot(number);
			return new int[] { (int) get(screen(), "leftPos") + slot.x + 8, (int) get(screen(), "topPos") + slot.y + 8 };
		});
		xdotool("mousemove", "--window", window(), "" + pos[0] * GUI_SCALE, "" + pos[1] * GUI_SCALE);
		waitFor("the mouse is on the slot", 30, () -> onClient(() -> get(screen(), "hoveredSlot") != null));
	}

	void key(String what, String key) {
		xdotool("windowfocus", window());
		xdotool(what, key);
		pause(300);
	}

	/** Real input, like that from a mouse and a keyboard. */
	private static String xdotool(String... arguments) {
		List<String> command = new ArrayList<>(List.of("xdotool"));
		command.addAll(List.of(arguments));
		try {
			Process process = new ProcessBuilder(command).redirectErrorStream(true)
				.start();
			String output = new String(process.getInputStream()
				.readAllBytes()).trim();
			if (process.waitFor() != 0)
				throw new IllegalStateException(command + ": " + output);
			return output;
		} catch (java.io.IOException | InterruptedException error) {
			throw new IllegalStateException(error);
		}
	}

	private static String window() {
		return xdotool("search", "--onlyvisible", "--name", "Minecraft").split("\n")[0];
	}

	/** With the game's own code. Gives the world a moment to appear first. */
	void screenshot(String name) {
		pause(600);
		takePicture(name);
	}

	private void takePicture(String name) {
		File folder = mc.gameDirectory;
		File file = new File(folder, "screenshots/" + name + ".png");
		onClient(() -> {
			Object target = hasMethod(Minecraft.class, "getMainRenderTarget")
				? invoke(method(Minecraft.class, "getMainRenderTarget"), mc)
				: invoke(method(mc.gameRenderer.getClass(), "mainRenderTarget"), mc.gameRenderer);
			Consumer<Object> ignored = message -> {};
			for (Method grab : Screenshot.class.getMethods()) {
				if (!grab.getName()
					.equals("grab"))
					continue;
				if (grab.getParameterCount() == 5)
					return invoke(grab, null, folder, name + ".png", target, 1, ignored);
				if (grab.getParameterCount() == 4)
					return invoke(grab, null, folder, name + ".png", target, ignored);
			}
			throw new IllegalStateException("The game can't take pictures anymore");
		});
		waitFor("there is a picture named " + name, 60, () -> file.length() > 0);
		pictures++;
	}

	/** Plays every scene from start to finish, with a picture every few seconds. */
	void ponder(ItemStack about) {
		Class<?> type = ponderClass("foundation.ui.PonderUI");
		onClient(() -> {
			setScreen((Screen) invoke(method(type, "of", ItemStack.class), null, about));
			return null;
		});
		waitFor("Ponder", 30, () -> onClient(() -> type.isInstance(screen())));
		int scenes = onClient(() -> ((List<?>) get(screen(), "scenes")).size());
		for (int number = 1; number <= scenes; number++) {
			int scene = number;
			long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(PONDER_SCENE_SECONDS);
			int picture = 0;
			while (!onClient(() -> isFinished(activeScene()))) {
				if (System.nanoTime() > end)
					throw new IllegalStateException("Scene " + scene + " of Ponder doesn't end");
				pause(2000);
				takePicture("ponder-%d-%02d".formatted(scene, ++picture));
			}
			print("ok scene " + scene + " of Ponder plays until its end");
			checks++;
			if (scene < scenes) {
				onClient(() -> invoke(method(type, "scroll", boolean.class), screen(), true));
				pause(1000);
			}
		}
		onClient(() -> {
			setScreen(null);
			return null;
		});
	}

	private Object activeScene() {
		return invoke(method(screen().getClass(), "getActiveScene"), screen());
	}

	private static boolean isFinished(Object scene) {
		return (boolean) invoke(method(scene.getClass(), "isFinished"), scene);
	}

	private static Class<?> ponderClass(String name) {
		for (String place : List.of("net.createmod.ponder.", "com.zurrtum.create.client.ponder."))
			try {
				return Class.forName(place + name);
			} catch (ClassNotFoundException ignored) {
				// The next one, then.
			}
		throw new IllegalStateException("There is no " + name);
	}

	// Things that aren't in the same place in every version

	private static Object find(Object holder, String name) {
		return hasField(holder.getClass(), name) ? get(holder, name) : get(((Minecraft) holder).gui, name);
	}

	private static boolean hasField(Class<?> type, String name) {
		return field(type, name) != null;
	}

	private static Field field(Class<?> type, String name) {
		for (Class<?> at = type; at != null; at = at.getSuperclass())
			for (Field field : at.getDeclaredFields())
				if (field.getName()
					.equals(name))
					return open(field);
		return null;
	}

	private static Object get(Object holder, String name) {
		try {
			return field(holder.getClass(), name).get(holder);
		} catch (IllegalAccessException error) {
			throw new IllegalStateException(error);
		}
	}

	private static boolean hasMethod(Class<?> type, String name) {
		for (Method method : type.getMethods())
			if (method.getName()
				.equals(name))
				return true;
		return false;
	}

	/** Without parameters given, any method with that name will do. */
	private static Method method(Class<?> type, String name, Class<?>... parameters) {
		for (Class<?> at = type; at != null; at = at.getSuperclass())
			for (Method method : at.getDeclaredMethods())
				if (method.getName()
					.equals(name) && !method.isBridge()
					&& (parameters.length == 0 || List.of(method.getParameterTypes())
						.equals(List.of(parameters))))
					return open(method);
		throw new IllegalStateException(type + " has no " + name);
	}

	private static <T extends AccessibleObject> T open(T thing) {
		thing.setAccessible(true);
		return thing;
	}

	private static Object invoke(Method method, Object holder, Object... arguments) {
		try {
			return method.invoke(Modifier.isStatic(method.getModifiers()) ? null : holder, arguments);
		} catch (InvocationTargetException error) {
			throw new IllegalStateException(error.getCause());
		} catch (IllegalAccessException error) {
			throw new IllegalStateException(error);
		}
	}
}
