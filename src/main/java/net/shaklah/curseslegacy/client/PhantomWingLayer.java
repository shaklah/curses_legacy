package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.shaklah.curseslegacy.CurseslegacyMod;
import net.shaklah.curseslegacy.item.CursedItem;
import net.shaklah.curseslegacy.network.WingBeatMessage.Kind;
import net.shaklah.curseslegacy.procedures.WingFlight;
import java.util.WeakHashMap;

final class PhantomWingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private final WeakHashMap<AbstractClientPlayer, Hover> hoverStates = new WeakHashMap<>();

	private static final class Hover {
		private float previous;
		private float current;
		private int tick = -1;

		float amount(int now, float partialTick, boolean active) {
			if (tick != now) {
				int elapsed = tick < 0 ? 1 : Math.max(1, now - tick);
				previous = current;
				current = Mth.clamp(current + elapsed * (active ? 1F / 7F : -1F / 9F), 0F, 1F);
				tick = now;
			}
			return WingMotion.smooth(Mth.lerp(partialTick, previous, current));
		}
	}
	private static final RenderType WINGS = CursedPalette.energyType(new ResourceLocation(
			CurseslegacyMod.MODID, "textures/entities/phantom_wing.png"));
	private final PhantomWingModel model = new PhantomWingModel();

	PhantomWingLayer(PlayerRenderer renderer) {
		super(renderer);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float limbSwing, float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
		if (player.isSpectator() || !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof CursedItem.Chestplate)) {
			return;
		}
		var beat = CursedJumpEvents.beat(player);
		float time = beat == null ? 20F : player.tickCount + partialTick - beat.tick();
		boolean jumping = beat != null && beat.kind() != Kind.NORMAL && time >= 0 && time < 12;
		boolean hovering = !player.onGround() && player.isShiftKeyDown() && player.getY() <= player.yo
				&& !player.isFallFlying() && !player.isInWaterOrBubble() && !player.getAbilities().flying;
		Hover state = hovering ? hoverStates.computeIfAbsent(player, key -> new Hover()) : hoverStates.get(player);
		float amount = state == null ? 0F : state.amount(player.tickCount, partialTick, hovering);
		if (!hovering && amount <= 0F) hoverStates.remove(player);
		if (!jumping && amount <= 0F) return;
		float clearance = WingFlight.clearance(player, true);
		if (clearance <= 0F) {
			hoverStates.remove(player);
			return;
		}

		float rise = WingMotion.smooth(time / 4F);
		float release = WingMotion.smooth((time - 5F) / 7F);
		float strength = jumping ? rise * (1F - release) : 0F;
		float hover = (1F - strength) * amount;
		Kind kind = jumping ? beat.kind() : Kind.UP;
		float turn = kind.dash() ? -Mth.wrapDegrees(beat.yaw() - player.yBodyRot) * Mth.DEG_TO_RAD : 0F;
		model.animate(kind, time, strength, hover);
		float opacity = 0.8F * (strength + hover);
		if (opacity < 0.01F) return;
		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		pose.translate(0, (3.6F - 0.65F * hover) / 16F, 2.3F / 16F);
		pose.mulPose(Axis.YP.rotation(turn));
		float tilt = kind.dash() ? WingMotion.dashTilt(time) * strength : 0F;
		if (clearance < 1F) pose.scale(1F, 1F, clearance);
		pose.mulPose(Axis.XP.rotation(Math.max(tilt, (float) Math.acos(clearance))));
		pose.mulPose(Axis.XP.rotation(hover * (WingMotion.hoverSway(age) - 0.12F)));
		var consumer = buffers.getBuffer(WINGS);
		for (int side : new int[]{-1, 1}) {
			pose.pushPose();
			pose.translate(side * 2.15F / 16F, 0, 0);
			float size = 0.12F + 0.88F * (strength + hover);
			if (kind.boostedAir()) size += 0.5F * strength;
			model.render(pose, consumer, side, size, opacity, age);
			pose.popPose();
		}
		pose.popPose();
	}
}
