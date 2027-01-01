package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.hearts.HeartManager;
import net.shaklah.curseslegacy.procedures.WingFlight;
import net.shaklah.curseslegacy.sanity.SanityManager;
import top.theillusivec4.curios.api.CuriosApi;

import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT)
public final class MediaHarness {
	private static final File DIR = new File("media");
	private static final File CMD = new File(DIR, "cmd.txt");
	private static final File OUT = new File(DIR, "out.txt");
	private static final File SHOTS = new File(DIR, "shots");
	private static final File FRAMES = new File(DIR, "frames");

	private static final Deque<String> QUEUE = new ArrayDeque<>();
	private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "media-writer");
		t.setDaemon(true);
		return t;
	});

	private static long cmdConsumed;
	private static long notBefore;
	private static boolean readyLogged;
	private static String pendingShot;
	private static Rec rec;
	private static double[] hold;
	private static boolean rotForced;
	private static float rotYaw;
	private static float rotPitch;
	private static Turn turn;
	private static int attackEvery;
	private static long nextAttackTick;
	private static long tickCounter;
	private static Robot robot;

	private MediaHarness() {
	}

	private record Turn(float fromYaw, float fromPitch, float toYaw, float toPitch, long start, long ms) {
	}

	private static final class Rec {
		final String name;
		final double interval;
		double nextDue;
		int frames;
		final File dir;

		Rec(String name, double fps) {
			this.name = name;
			this.interval = 1000.0 / fps;
			this.nextDue = Util.getMillis();
			this.dir = new File(FRAMES, name);
			this.dir.mkdirs();
		}
	}

	static synchronized void log(String msg) {
		String line = String.format(Locale.ROOT, "[%d] %s", Util.getMillis(), msg);
		try {
			DIR.mkdirs();
			Files.writeString(OUT.toPath(), line + "\n", StandardCharsets.UTF_8,
					java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
		} catch (Throwable ignored) {
		}
	}

	private static void pollCommands() {
		try {
			if (!CMD.exists()) {
				return;
			}
			byte[] all = Files.readAllBytes(CMD.toPath());
			if (all.length < cmdConsumed) {
				cmdConsumed = 0;
			}
			if (all.length <= cmdConsumed) {
				return;
			}
			int from = (int) cmdConsumed;
			int lastNl = -1;
			for (int i = all.length - 1; i >= from; i--) {
				if (all[i] == '\n') {
					lastNl = i;
					break;
				}
			}
			if (lastNl < 0) {
				return;
			}
			String text = new String(all, from, lastNl - from + 1, StandardCharsets.UTF_8);
			cmdConsumed = lastNl + 1;
			for (String raw : text.split("\n")) {
				String line = raw.trim();
				if (!line.isEmpty() && !line.startsWith("#")) {
					QUEUE.add(line);
				}
			}
		} catch (Throwable t) {
			log("poll fail " + t);
		}
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (!readyLogged && mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.options.save();
			mc.setScreen(new TitleScreen());
			return;
		}
		if (!readyLogged && mc.screen instanceof TitleScreen) {
			readyLogged = true;
			resetChannels();
			mc.options.pauseOnLostFocus = false;
			mc.options.renderDistance().set(8);
			mc.options.framerateLimit().set(60);
			mc.options.fov().set(70);
			mc.options.guiScale().set(3);
			log("READY");
		}
		pollCommands();
		long now = Util.getMillis();
		if (attackEvery > 0 && mc.player != null && mc.level != null && mc.screen == null) {
			tickCounter++;
			if (tickCounter >= nextAttackTick) {
				attackOnce(mc, "auto");
				nextAttackTick = tickCounter + attackEvery;
			}
		}
		if (now < notBefore || QUEUE.isEmpty()) {
			return;
		}
		String line = QUEUE.poll();
		try {
			handle(mc, line, now);
		} catch (Throwable t) {
			log("ERR [" + line + "] " + t);
			t.printStackTrace();
		}
	}

	private static void resetChannels() {
		try {
			DIR.mkdirs();
			SHOTS.mkdirs();
			FRAMES.mkdirs();
			Files.write(CMD.toPath(), new byte[0]);
			cmdConsumed = 0;
			Files.write(OUT.toPath(), new byte[0]);
		} catch (Throwable ignored) {
		}
	}

	private static boolean defer(Minecraft mc, String line, long now, boolean needScreen) {
		if (mc.player == null || mc.level == null || (!needScreen && mc.screen != null)) {
			QUEUE.addFirst(line);
			notBefore = now + 250;
			return true;
		}
		return false;
	}

	private static void handle(Minecraft mc, String line, long now) throws Exception {
		String[] p = line.split("\\s+");
		String cmd = p[0].toLowerCase(Locale.ROOT);
		String rest = line.length() > cmd.length() ? line.substring(p[0].length()).trim() : "";
		switch (cmd) {
			case "wait": {
				notBefore = now + Long.parseLong(p[1]);
				return;
			}
			case "echo": {
				log(rest);
				return;
			}
			case "quit": {
				log("quit requested");
				WRITER.shutdown();
				mc.stop();
				return;
			}
			case "world": {
				if (!(mc.screen instanceof TitleScreen)) {
					QUEUE.addFirst(line);
					notBefore = now + 500;
					return;
				}
				WorldOpenFlows flows = mc.createWorldOpenFlows();
				if (p[1].equals("fresh")) {
					deleteTree(new File(mc.gameDirectory, "saves/mediaworld").toPath());
					LevelSettings settings = new LevelSettings("mediaworld", GameType.CREATIVE, false, Difficulty.NORMAL,
							true, new GameRules(), WorldDataConfiguration.DEFAULT);
					WorldOptions options = new WorldOptions(20261231L, true, false);
					log("creating world");
					flows.createFreshLevel("mediaworld", settings, options, WorldPresets::createNormalWorldDimensions);
				} else {
					log("loading world");
					flows.loadLevel(new TitleScreen(), "mediaworld");
				}
				return;
			}
			case "state": {
				state(mc);
				return;
			}
			case "robot": {
				robotKey(p[1], p[2]);
				return;
			}
			case "screen": {
				if (p[1].equals("close")) {
					if (mc.player != null) {
						mc.player.closeContainer();
					}
					mc.setScreen(null);
					log("screen closed");
				}
				return;
			}
			case "inv": {
				if (defer(mc, line, now, false)) {
					return;
				}
				mc.setScreen(new InventoryScreen(mc.player));
				log("inv opened");
				return;
			}
			case "toasts": {
				mc.getToasts().clear();
				log("toasts cleared");
				return;
			}
			case "tutorial": {
				mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
				mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
				log("tutorial " + mc.options.tutorialStep);
				return;
			}
			case "mouse": {
				Screen screen = mc.screen;
				if (screen != null) {
					screen.mouseMoved(Double.parseDouble(p[1]), Double.parseDouble(p[2]));
				}
				return;
			}
			case "hoverslot": {
				if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> acs) {
					int idx = Integer.parseInt(p[1]);
					if (idx >= 0 && idx < acs.getMenu().slots.size()) {
						net.minecraft.world.inventory.Slot s = acs.getMenu().getSlot(idx);
						int left = 0;
						int top = 0;
						for (String fn : new String[] { "leftPos", "topPos" }) {
							try {
								java.lang.reflect.Field f = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField(fn);
								f.setAccessible(true);
								if (fn.equals("leftPos")) {
									left = f.getInt(acs);
								} else {
									top = f.getInt(acs);
								}
							} catch (Throwable t) {
								log("hoverslot reflect fail " + t);
							}
						}
						double mx = left + s.x + 8;
						double my = top + s.y + 8;
						acs.mouseMoved(mx, my);
						acs.setFocused(null);
						log("hoverslot " + idx + " at " + mx + "," + my + " left=" + left + " top=" + top);
					} else {
						log("hoverslot bad idx " + idx);
					}
				} else {
					log("hoverslot no container screen " + mc.screen);
				}
				return;
			}
			case "click": {
				if (defer(mc, line, now, true)) {
					return;
				}
				int slot = Integer.parseInt(p[1]);
				int button = p.length > 2 ? Integer.parseInt(p[2]) : 0;
				ClickType type = p.length > 3 ? ClickType.valueOf(p[3].toUpperCase(Locale.ROOT)) : ClickType.PICKUP;
				mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, button, type, mc.player);
				log("click " + slot + " " + type);
				return;
			}
		}
		if (cmd.equals("use")) {
			if (defer(mc, line, now, false)) {
				return;
			}
			BlockPos pos = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
			mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			log("use " + pos);
			return;
		}
		if (mc.player == null || mc.level == null) {
			QUEUE.addFirst(line);
			notBefore = now + 250;
			return;
		}
		MinecraftServer server = mc.getSingleplayerServer();
		if (server == null) {
			QUEUE.addFirst(line);
			notBefore = now + 250;
			return;
		}
		switch (cmd) {
			case "cmd": {
				server.execute(() -> runCommand(server, rest));
				return;
			}
			case "script": {
				File f = new File(DIR, rest);
				if (!f.isAbsolute()) {
					f = new File(DIR, rest);
				}
				final File scriptFile = f;
				server.execute(() -> {
					try {
						for (String s : Files.readAllLines(scriptFile.toPath(), StandardCharsets.UTF_8)) {
							String c = s.trim();
							if (!c.isEmpty() && !c.startsWith("#")) {
								runCommand(server, c);
							}
						}
						log("script done " + scriptFile.getName());
					} catch (Throwable t) {
						log("script fail " + t);
					}
				});
				return;
			}
			case "slots": {
				if (mc.player != null) {
					var menu = mc.player.containerMenu;
					StringBuilder sb = new StringBuilder();
					sb.append("menu ").append(menu.getClass().getSimpleName()).append(" id=").append(menu.containerId)
							.append(" slots=").append(menu.slots.size()).append(" ::");
					for (int i = 0; i < menu.slots.size(); i++) {
						var s = menu.slots.get(i);
						String n = s.getItem().isEmpty() ? "-"
								: ForgeRegistries.ITEMS.getKey(s.getItem().getItem()) + "x" + s.getItem().getCount();
						sb.append(' ').append(i).append('/').append(s.getContainerSlot()).append('=').append(n);
						if ((i + 1) % 9 == 0) {
							log(sb.toString());
							sb.setLength(0);
						}
					}
					if (sb.length() > 0) {
						log(sb.toString());
					}
				}
				return;
			}
			case "menuslot": {
				int idx = Integer.parseInt(p[1]);
				String id = p[2];
				int count = p.length > 3 ? Integer.parseInt(p[3]) : 1;
				server.execute(() -> withPlayer(server, sp -> {
					if (idx < 0 || idx >= sp.containerMenu.slots.size()) {
						log("menuslot out of range " + idx + " size=" + sp.containerMenu.slots.size());
						return;
					}
					ItemStack stack = id.equals("none") ? ItemStack.EMPTY : stackOf(id, count);
					sp.containerMenu.getSlot(idx).set(stack);
					sp.containerMenu.broadcastChanges();
					log("menuslot " + idx + " " + id + " x" + count + " -> " + sp.containerMenu.getSlot(idx).getItem().getItem());
				}));
				return;
			}
			case "heartsdbg": {
				server.execute(() -> withPlayer(server, sp -> log(String.format(Locale.ROOT,
						"heartsdbg health=%.2f soul=%.2f/%.2f cursed=%.2f/%.2f silver=%.2f/%.2f chest=%s current=%.2f",
						sp.getHealth(), HeartManager.getSoulHp(sp), HeartManager.maxSoulHp(sp),
						HeartManager.getCursedHp(sp), HeartManager.maxCursedHp(sp),
						HeartManager.getSilverHp(sp), HeartManager.silverMax(sp), HeartManager.chestHearts(sp),
						HeartManager.currentHealth(sp)))));
				return;
			}
			case "bot": {
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					if (p.length < 2) {
						sp.removeAllEffects();
						log("bot cleared");
					} else {
						String eff = p[1];
						int secs = p.length > 2 ? Integer.parseInt(p[2]) : 30;
						int amp = p.length > 3 ? Integer.parseInt(p[3]) : 0;
						runCommand(server, "effect give @p " + eff + " " + secs + " " + amp + " true");
					}
				});
				return;
			}
			case "wingdbg": {
				LocalPlayer pl = mc.player;
				log("wingdbg shift=" + pl.isShiftKeyDown() + " keyShift=" + mc.options.keyShift.isDown()
						+ " inputShift=" + pl.input.shiftKeyDown + " jumping=" + pl.input.jumping
						+ " onGround=" + pl.onGround() + " y=" + pl.getY() + " yo=" + pl.yo
						+ " clearance=" + WingFlight.clearance(pl, true) + " canUse=" + WingFlight.canUse(pl)
						+ " ring=" + net.shaklah.curseslegacy.item.CursedEquipment.hasRing(pl)
						+ " chest=" + pl.getItemBySlot(EquipmentSlot.CHEST).getItem()
						+ " abilitiesFlight=" + pl.getAbilities().flying + " mayfly=" + pl.getAbilities().mayfly
						+ " pose=" + pl.getPose() + " speed=" + pl.getDeltaMovement());
				return;
			}
			case "save": {
				server.execute(() -> {
					server.saveEverything(false, false, true);
					log("saved");
				});
				return;
			}
			case "hearts": {
				int soul = Integer.parseInt(p[1]);
				int cursed = Integer.parseInt(p[2]);
				server.execute(() -> withPlayer(server, sp -> HeartManager.setHearts(sp, soul, cursed)));
				return;
			}
			case "heartsreset": {
				server.execute(() -> withPlayer(server, HeartManager::resetHearts));
				return;
			}
			case "sanity": {
				float v = Float.parseFloat(p[1]);
				server.execute(() -> withPlayer(server, sp -> SanityManager.setSanity(sp, v)));
				return;
			}
			case "sanityreset": {
				server.execute(() -> withPlayer(server, SanityManager::resetSanity));
				return;
			}
			case "gamemode": {
				GameType type = GameType.valueOf(p[1].toUpperCase(Locale.ROOT));
				server.execute(() -> withPlayer(server, sp -> sp.setGameMode(type)));
				return;
			}
			case "curio": {
				server.execute(() -> withPlayer(server, sp -> {
					ItemStack stack = p[1].equals("none") ? ItemStack.EMPTY : stackOf(p[1], p.length > 2 ? Integer.parseInt(p[2]) : 1);
					boolean ok = CuriosApi.getCuriosInventory(sp).map(inv -> {
						inv.setEquippedCurio("ring", 0, stack);
						return inv.findFirstCurio(stack.getItem()).isPresent();
					}).orElse(false);
					log("curio " + p[1] + " ok=" + ok);
				}));
				return;
			}
			case "gear": {
				EquipmentSlot slot = switch (p[1].toLowerCase(Locale.ROOT)) {
					case "head" -> EquipmentSlot.HEAD;
					case "chest" -> EquipmentSlot.CHEST;
					case "legs" -> EquipmentSlot.LEGS;
					case "feet" -> EquipmentSlot.FEET;
					case "offhand" -> EquipmentSlot.OFFHAND;
					default -> EquipmentSlot.MAINHAND;
				};
				String id = p[2];
				int count = p.length > 3 ? Integer.parseInt(p[3]) : 1;
				server.execute(() -> withPlayer(server, sp -> {
					ItemStack stack = id.equals("none") ? ItemStack.EMPTY : stackOf(id, count);
					if (slot == EquipmentSlot.MAINHAND) {
						sp.getInventory().items.set(sp.getInventory().selected, stack);
					} else if (slot == EquipmentSlot.OFFHAND) {
						sp.getInventory().offhand.set(0, stack);
					} else {
						sp.setItemSlot(slot, stack);
					}
					sp.inventoryMenu.broadcastChanges();
					sp.containerMenu.broadcastChanges();
				}));
				return;
			}
			case "slot": {
				int n = Integer.parseInt(p[1]);
				server.execute(() -> withPlayer(server, sp -> sp.getInventory().selected = n));
				return;
			}
			case "heal": {
				server.execute(() -> withPlayer(server, sp -> {
					sp.setHealth(sp.getMaxHealth());
					sp.clearFire();
					sp.getFoodData().setFoodLevel(20);
					sp.getFoodData().setSaturation(20F);
					sp.getFoodData().setExhaustion(0F);
					sp.setDeltaMovement(Vec3.ZERO);
					sp.fallDistance = 0F;
				}));
				return;
			}
			case "clearfx": {
				server.execute(() -> withPlayer(server, sp -> sp.removeAllEffects()));
				return;
			}
			case "tp": {
				double x = Double.parseDouble(p[1]);
				double y = Double.parseDouble(p[2]);
				double z = Double.parseDouble(p[3]);
				float yaw = p.length > 4 ? Float.parseFloat(p[4]) : 0F;
				float pitch = p.length > 5 ? Float.parseFloat(p[5]) : 0F;
				server.execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().forEach(sp -> {
					sp.teleportTo(sp.serverLevel(), x, y, z, yaw, pitch);
					sp.setDeltaMovement(Vec3.ZERO);
					sp.fallDistance = 0F;
				}));
				return;
			}
			case "rot": {
				if (p[1].equals("off")) {
					rotForced = false;
					turn = null;
					log("rot off");
				} else {
					rotYaw = Float.parseFloat(p[1]);
					rotPitch = Float.parseFloat(p[2]);
					rotForced = true;
					turn = null;
					applyRotation(mc);
					log("rot " + rotYaw + " " + rotPitch);
				}
				return;
			}
			case "turn": {
				float ty = Float.parseFloat(p[1]);
				float tp = Float.parseFloat(p[2]);
				long ms = Long.parseLong(p[3]);
				turn = new Turn(rotYaw, rotPitch, ty, tp, now, Math.max(1L, ms));
				log("turn " + ty + " " + tp + " " + ms);
				return;
			}
			case "hold": {
				if (p[1].equals("off")) {
					hold = null;
					server.execute(() -> withPlayer(server, sp -> {
						if (!sp.isCreative()) {
							sp.getAbilities().mayfly = false;
							sp.onUpdateAbilities();
						}
					}));
					log("hold off");
				} else {
					hold = new double[] { Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]) };
					double hx = hold[0];
					double hy = hold[1];
					double hz = hold[2];
					server.execute(() -> withPlayer(server, sp -> {
						sp.teleportTo(sp.serverLevel(), hx, hy, hz, sp.getYRot(), sp.getXRot());
						sp.setDeltaMovement(Vec3.ZERO);
						sp.fallDistance = 0F;
						if (!sp.isCreative()) {
							sp.getAbilities().mayfly = true;
							sp.onUpdateAbilities();
						}
					}));
					log("hold " + hx + " " + hy + " " + hz);
				}
				return;
			}
			case "cam": {
				CameraType type = switch (p[1].toLowerCase(Locale.ROOT)) {
					case "first" -> CameraType.FIRST_PERSON;
					case "front" -> CameraType.THIRD_PERSON_FRONT;
					default -> CameraType.THIRD_PERSON_BACK;
				};
				mc.options.setCameraType(type);
				log("cam " + type);
				return;
			}
			case "fov": {
				int fov = Integer.parseInt(p[1]);
				mc.options.fov().set(fov);
				log("fov " + fov);
				return;
			}
			case "hidegui": {
				mc.options.hideGui = p[1].equals("on") || p[1].equals("true");
				log("hidegui " + mc.options.hideGui);
				return;
			}
			case "guiscale": {
				mc.options.guiScale().set(Integer.parseInt(p[1]));
				mc.resizeDisplay();
				log("guiscale " + mc.getWindow().getGuiScale());
				return;
			}
			case "key": {
				boolean down = p[p.length - 1].equals("on");
				for (int i = 1; i < p.length - 1; i++) {
					KeyMapping km = key(mc, p[i]);
					if (km != null) {
						km.setDown(down);
					}
				}
				return;
			}
			case "keys": {
				for (KeyMapping km : new KeyMapping[] { mc.options.keyJump, mc.options.keySprint, mc.options.keyShift,
						mc.options.keyUse, mc.options.keyAttack, mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft,
						mc.options.keyRight }) {
					km.setDown(false);
				}
				log("keys released");
				return;
			}
			case "attack": {
				if (mc.screen != null) {
					QUEUE.addFirst(line);
					notBefore = now + 250;
					return;
				}
				attackOnce(mc, "manual");
				return;
			}
			case "cdreset": {
				server.execute(() -> withPlayer(server, sp -> sp.getCooldowns().removeCooldown(
						ForgeRegistries.ITEMS.getValue(new ResourceLocation("curseslegacy:cursed_chestplate")))));
				return;
			}
			case "attackauto": {
				attackEvery = p[1].equals("off") ? 0 : Integer.parseInt(p[1]);
				nextAttackTick = 0;
				log("attackauto " + attackEvery);
				return;
			}
			case "swing": {
				mc.player.swing(InteractionHand.MAIN_HAND);
				return;
			}
			case "shot": {
				pendingShot = p[1];
				log("shot queued " + pendingShot);
				return;
			}
			case "record": {
				if (p[1].equals("start")) {
					rec = new Rec(p[2], Double.parseDouble(p[3]));
					log("record start " + p[2] + " fps=" + p[3]);
				} else {
					Rec done = rec;
					rec = null;
					if (done != null) {
						final String nm = done.name;
						final int n = done.frames;
						WRITER.submit(() -> log("record stopped " + nm + " frames=" + n));
					}
				}
				return;
			}
			default: {
				log("unknown command: " + line);
			}
		}
	}

	private static void state(Minecraft mc) {
		LocalPlayer pl = mc.player;
		if (pl == null) {
			log("state: no player screen=" + mc.screen);
			return;
		}
		StringBuilder sb = new StringBuilder();
		for (var eff : pl.getActiveEffects()) {
			if (sb.length() > 0) {
				sb.append(',');
			}
			sb.append(eff.getEffect().getDisplayName().getString()).append(':').append(eff.getDuration());
		}
		log(String.format(Locale.ROOT,
				"state pos=(%.2f,%.2f,%.2f) rot=(%.1f,%.1f) body=(%.1f) ground=%s creative=%s health=%.1f food=%d cam=%s fov=%d hideGui=%s fps=%d screen=%s effects=[%s]",
				pl.getX(), pl.getY(), pl.getZ(), pl.getYRot(), pl.getXRot(), pl.yBodyRot, pl.onGround(), pl.isCreative(),
				pl.getHealth(), pl.getFoodData().getFoodLevel(), mc.options.getCameraType(), mc.options.fov().get(),
				mc.options.hideGui, mc.getFps(), mc.screen == null ? "none" : mc.screen.getClass().getSimpleName(), sb));
	}

	private static void robotKey(String key, String action) throws Exception {
		if (robot == null) {
			robot = new Robot();
			robot.setAutoDelay(40);
		}
		int code = key.equalsIgnoreCase("shift") ? KeyEvent.VK_SHIFT : KeyEvent.VK_CONTROL;
		if (action.equals("down")) {
			robot.keyPress(code);
		} else {
			robot.keyRelease(code);
		}
		Thread.sleep(120);
		log("robot " + key + " " + action + " hasShiftDown=" + Screen.hasShiftDown() + " ctrl=" + Screen.hasControlDown());
	}

	private static KeyMapping key(Minecraft mc, String name) {
		return switch (name.toLowerCase(Locale.ROOT)) {
			case "jump" -> mc.options.keyJump;
			case "sprint" -> mc.options.keySprint;
			case "shift" -> mc.options.keyShift;
			case "use" -> mc.options.keyUse;
			case "attack" -> mc.options.keyAttack;
			case "forward" -> mc.options.keyUp;
			case "back" -> mc.options.keyDown;
			case "left" -> mc.options.keyLeft;
			case "right" -> mc.options.keyRight;
			default -> null;
		};
	}

	private static ItemStack stackOf(String id, int count) {
		Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
		if (item == null || item == Items.AIR) {
			log("unknown item " + id);
			return ItemStack.EMPTY;
		}
		return new ItemStack(item, count);
	}

	private static void withPlayer(MinecraftServer server, java.util.function.Consumer<ServerPlayer> action) {
		if (server.getPlayerList().getPlayers().isEmpty()) {
			return;
		}
		action.accept(server.getPlayerList().getPlayers().get(0));
	}

	private static void runCommand(MinecraftServer server, String command) {
		try {
			int result = server.getCommands().performPrefixedCommand(
					server.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
			if (result == 0) {
				log("cmd result 0: " + command);
			}
		} catch (Throwable t) {
			log("cmd fail [" + command + "] " + t);
		}
	}

	private static void attackOnce(Minecraft mc, String tag) {
		Entity target = findTarget(mc);
		if (target != null) {
			mc.gameMode.attack(mc.player, target);
			log(tag + " attack " + target.getId());
		} else {
			log(tag + " attack: no target");
		}
	}

	private static Entity findTarget(Minecraft mc) {
		LocalPlayer pl = mc.player;
		Vec3 start = pl.getEyePosition();
		Vec3 dir = pl.getViewVector(1.0F);
		double reach = 3.6D;
		Vec3 end = start.add(dir.scale(reach));
		AABB box = pl.getBoundingBox().expandTowards(dir.scale(reach)).inflate(1.0D);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(pl, start, end, box,
				e -> e instanceof LivingEntity && e != pl && e.isAlive() && !e.isSpectator(), reach * reach);
		return hit == null ? null : hit.getEntity();
	}

	@SubscribeEvent
	public static void onRenderTick(TickEvent.RenderTickEvent event) {
		if (event.phase != TickEvent.Phase.START) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		applyRotation(mc);
		applyHold(mc);
		long now = Util.getMillis();
		if (pendingShot != null && mc.player != null && mc.level != null) {
			String name = pendingShot;
			pendingShot = null;
			try {
				NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
				File out = new File(SHOTS, name + ".png");
				log("shot " + name + " " + img.getWidth() + "x" + img.getHeight());
				writePng(img, out, "shot " + name);
			} catch (Throwable t) {
				log("shot fail " + name + " " + t);
			}
		}
		if (rec != null && mc.player != null && mc.level != null && mc.screen == null) {
			if (now >= rec.nextDue) {
				try {
					NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
					rec.frames++;
					File out = new File(rec.dir, String.format(Locale.ROOT, "f%05d.png", rec.frames));
					writePng(img, out, null);
				} catch (Throwable t) {
					log("rec fail " + t);
				}
				rec.nextDue += rec.interval;
				if (rec.nextDue < now - rec.interval) {
					rec.nextDue = now + rec.interval;
				}
			}
		}
	}

	private static void writePng(NativeImage img, File out, String doneMsg) {
		WRITER.submit(() -> {
			try {
				out.getParentFile().mkdirs();
				img.writeToFile(out);
				if (doneMsg != null) {
					log("wrote " + doneMsg + " -> " + out.getName());
				}
			} catch (Throwable t) {
				log("write fail " + out.getName() + " " + t);
			} finally {
				img.close();
			}
		});
	}

	private static void applyRotation(Minecraft mc) {
		LocalPlayer pl = mc.player;
		if (pl == null) {
			return;
		}
		if (turn != null) {
			long now = Util.getMillis();
			float t = Math.min(1F, (now - turn.start) / (float) turn.ms);
			float e = t * t * (3F - 2F * t);
			float dyaw = net.minecraft.util.Mth.wrapDegrees(turn.toYaw - turn.fromYaw);
			rotYaw = turn.fromYaw + dyaw * e;
			rotPitch = turn.fromPitch + (turn.toPitch - turn.fromPitch) * e;
			if (t >= 1F) {
				rotYaw = turn.toYaw;
				rotPitch = turn.toPitch;
				rotForced = true;
				turn = null;
			}
		}
		if (!rotForced && turn == null) {
			return;
		}
		pl.setYRot(rotYaw);
		pl.setXRot(rotPitch);
		pl.yRotO = rotYaw;
		pl.xRotO = rotPitch;
		pl.setYHeadRot(rotYaw);
		pl.setYBodyRot(rotYaw);
		pl.yBodyRotO = rotYaw;
		pl.yHeadRotO = rotYaw;
	}

	private static void applyHold(Minecraft mc) {
		LocalPlayer pl = mc.player;
		if (hold == null || pl == null) {
			return;
		}
		pl.setPos(hold[0], hold[1], hold[2]);
		pl.xo = hold[0];
		pl.yo = hold[1];
		pl.zo = hold[2];
		pl.xOld = hold[0];
		pl.yOld = hold[1];
		pl.zOld = hold[2];
		pl.setDeltaMovement(Vec3.ZERO);
		pl.fallDistance = 0F;
		pl.resetFallDistance();
		pl.setOnGround(false);
		pl.hurtMarked = false;
	}

	private static void deleteTree(Path root) {
		try {
			if (!Files.exists(root)) {
				return;
			}
			try (Stream<Path> walk = Files.walk(root)) {
				walk.sorted(Comparator.reverseOrder()).forEach(p -> {
					try {
						Files.deleteIfExists(p);
					} catch (Throwable ignored) {
					}
				});
			}
		} catch (Throwable ignored) {
		}
	}
}
