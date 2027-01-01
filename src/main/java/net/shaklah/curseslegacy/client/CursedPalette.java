package net.shaklah.curseslegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shaklah.curseslegacy.CurseslegacyMod;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = CurseslegacyMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class CursedPalette extends BakedModelWrapper<BakedModel> {
	private static ShaderInstance surface;
	static ShaderInstance mask;

	@SubscribeEvent
	public static void registerShaders(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(),
				new ResourceLocation(CurseslegacyMod.MODID, "curse_surface"), DefaultVertexFormat.NEW_ENTITY),
				shader -> surface = shader);
		event.registerShader(new ShaderInstance(event.getResourceProvider(),
				new ResourceLocation(CurseslegacyMod.MODID, "curse_mask"), DefaultVertexFormat.PARTICLE),
				shader -> mask = shader);
	}
	private static final Set<String> ITEMS = Set.of("cursed_sword", "cursed_helmet", "cursed_chestplate",
			"cursed_leggings", "cursed_boots", "cursed_shield", "cursed_heart", "heart_of_hate",
			"shard_of_hate", "earring_of_forgiveness");
	private final Map<BakedModel, BakedModel> variants = new IdentityHashMap<>();
	private final RenderType renderType;

	private CursedPalette(BakedModel model, RenderType renderType) {
		super(model);
		this.renderType = renderType;
	}

	@SubscribeEvent
	public static void onBake(ModelEvent.ModifyBakingResult event) {
		event.getModels().replaceAll((key, model) -> CurseslegacyMod.MODID.equals(key.getNamespace())
				&& ITEMS.contains(key.getPath())
				? new CursedPalette(model, key.getPath().equals("cursed_sword") ? SWORD : CURSED_ITEM) : model);
	}

	@Override
	public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
		BakedModel transformed = originalModel.applyTransform(context, pose, leftHand);
		if (context == ItemDisplayContext.GUI) return transformed;
		return wrap(transformed);
	}

	private BakedModel wrap(BakedModel model) {
		return model == originalModel ? this : variants.computeIfAbsent(model, variant -> new CursedPalette(variant, renderType));
	}

	@Override
	public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
		return originalModel.getRenderPasses(stack, fabulous).stream()
				.map(this::wrap).toList();
	}

	@Override
	public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
		return List.of(renderType);
	}

	private static final RenderType CURSED_ITEM = surfaceType(InventoryMenu.BLOCK_ATLAS, 0);
	private static final RenderType SWORD = surfaceType(InventoryMenu.BLOCK_ATLAS, 1);

	static RenderType fireType(ResourceLocation texture) {
		return surfaceType(texture, 2);
	}

	static RenderType energyType(ResourceLocation texture) {
		return surfaceType(texture, 3);
	}

	private static RenderType surfaceType(ResourceLocation texture, int maskMode) {
		RenderType base = maskMode == 3 ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
		return new RenderType("curseslegacy:palette", base.format(), base.mode(), base.bufferSize(), false, false,
				() -> {
					base.setupRenderState();
					RenderSystem.setShader(() -> surface);
					surface.safeGetUniform("MaskMode").set(maskMode);
				}, base::clearRenderState) {};
	}
}
