package net.shaklah.curseslegacy.client.model;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class Modelcursedarmor {
	private Modelcursedarmor() {}

	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("curseslegacy", "modelcursedarmor"), "main");
	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();
		PartDefinition Head = partdefinition.addOrReplaceChild("Head",
				CubeListBuilder.create().texOffs(0, 112).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.6F)).texOffs(58, 94).addBox(-8.0F, -5.7F, -8.0F, 16.0F, 0.0F, 16.0F, new CubeDeformation(0.0F)).texOffs(33, 97)
						.addBox(-5.0F, -8.7F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.0F)).texOffs(33, 120).addBox(-4.0F, -5.5F, -6.0F, 8.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(53, 124)
						.addBox(-5.05F, -5.75F, -5.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(53, 124).mirror().addBox(4.05F, -5.75F, -5.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
				PartPose.offset(0.0F, 0.0F, 0.0F));
		PartDefinition cube_r1 = Head.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(28, 94).addBox(-2.0F, -5.2F, -1.0F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.5F, -12.0F, 1.0F, -1.3526F, 0.0F, 0.0F));
		PartDefinition cube_r2 = Head.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(6, 98).addBox(-3.0F, -5.2F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, -7.5F, -0.75F, -0.5672F, 0.0F, 0.0F));
		PartDefinition Body = partdefinition.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(6, 3).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.75F)).texOffs(0, 41)
				.addBox(-4.5F, 9.25F, -2.5F, 9.0F, 9.0F, 5.0F, new CubeDeformation(0.5F)).texOffs(81, 17).addBox(2.7F, 2.0F, -3.8F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));
		PartDefinition MLL_r1 = Body.addOrReplaceChild("MLL_r1", CubeListBuilder.create().texOffs(34, 72).mirror().addBox(-3.5F, -2.5F, 0.1F, 6.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false),
				PartPose.offsetAndRotation(8.1362F, 10.5132F, 4.9F, -0.0428F, -0.0366F, -0.1265F));
		PartDefinition WML_r1 = Body.addOrReplaceChild("WML_r1", CubeListBuilder.create().texOffs(20, 72).mirror().addBox(-4.5F, -2.5F, 0.0F, 7.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false),
				PartPose.offsetAndRotation(7.3862F, 10.6132F, 5.65F, 0.1718F, -0.1014F, -0.2384F));
		PartDefinition FML_r1 = Body.addOrReplaceChild("FML_r1", CubeListBuilder.create().texOffs(22, 63).mirror().addBox(-1.0F, -2.05F, -0.9F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
				PartPose.offsetAndRotation(4.1F, 8.7F, 4.55F, 0.1192F, 0.2615F, -1.7992F));
		PartDefinition FRONTTAIL_r1 = Body.addOrReplaceChild("FRONTTAIL_r1", CubeListBuilder.create().texOffs(42, 24).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(1.25F, 5.5F, -2.55F, 0.0F, 3.1416F, 0.0F));
		PartDefinition PSCARF_r1 = Body.addOrReplaceChild("PSCARF_r1", CubeListBuilder.create().texOffs(30, 27).addBox(1.0F, -2.0F, -5.0F, 2.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(3.95F, 0.1F, 2.0F, 0.0F, 0.0F, 0.2618F));
		PartDefinition SCARFTWO_r1 = Body.addOrReplaceChild("SCARFTWO_r1", CubeListBuilder.create().texOffs(39, 4).addBox(-2.0F, -2.0F, -3.0F, 7.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(2.25F, 2.75F, -0.5F, 0.0F, 0.0F, -0.5672F));
		PartDefinition SCARF_r1 = Body.addOrReplaceChild("SCARF_r1", CubeListBuilder.create().texOffs(36, 4).addBox(-5.0F, -1.0F, -4.1F, 10.0F, 3.0F, 7.0F, new CubeDeformation(0.25F)),
				PartPose.offsetAndRotation(-1.0F, 1.25F, 0.75F, 0.0F, 0.0F, 0.3054F));
		PartDefinition FLL_r1 = Body.addOrReplaceChild("FLL_r1", CubeListBuilder.create().texOffs(22, 63).mirror().addBox(-1.0F, -1.95F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
				PartPose.offsetAndRotation(9.75F, 8.45F, 5.0F, -0.0483F, 0.002F, -0.1194F));
		PartDefinition FFL_r1 = Body.addOrReplaceChild("FFL_r1", CubeListBuilder.create().texOffs(22, 63).mirror().addBox(-1.0F, -2.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
				PartPose.offsetAndRotation(2.5F, 3.75F, 3.25F, 0.2608F, 0.0226F, -0.0843F));
		PartDefinition WFL_r1 = Body.addOrReplaceChild("WFL_r1", CubeListBuilder.create().texOffs(8, 62).mirror().addBox(-2.0F, -5.0F, -1.0F, 3.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false),
				PartPose.offsetAndRotation(1.6F, 5.2F, 4.7F, 0.2608F, 0.0226F, -0.0843F));
		PartDefinition FLR_r1 = Body.addOrReplaceChild("FLR_r1", CubeListBuilder.create().texOffs(22, 63).addBox(-1.0F, -1.95F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-9.75F, 8.45F, 5.0F, -0.0483F, -0.002F, 0.1194F));
		PartDefinition WLR_r1 = Body.addOrReplaceChild("WLR_r1", CubeListBuilder.create().texOffs(34, 72).addBox(-2.5F, -2.5F, 0.1F, 6.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-8.1362F, 10.5132F, 4.9F, -0.0428F, 0.0366F, 0.1265F));
		PartDefinition FMR_r1 = Body.addOrReplaceChild("FMR_r1", CubeListBuilder.create().texOffs(22, 63).addBox(-1.0F, -2.05F, -0.9F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-4.1F, 8.7F, 4.55F, 0.1192F, -0.2615F, 1.7992F));
		PartDefinition WMR_r1 = Body.addOrReplaceChild("WMR_r1", CubeListBuilder.create().texOffs(20, 72).addBox(-2.5F, -2.5F, 0.0F, 7.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-7.3862F, 10.6132F, 5.65F, 0.1718F, 0.1014F, 0.2384F));
		PartDefinition FFR_r1 = Body.addOrReplaceChild("FFR_r1", CubeListBuilder.create().texOffs(22, 63).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-2.5F, 3.75F, 3.25F, 0.2608F, -0.0226F, 0.0843F));
		PartDefinition WFR_r1 = Body.addOrReplaceChild("WFR_r1", CubeListBuilder.create().texOffs(8, 62).addBox(-1.0F, -5.0F, -1.0F, 3.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-1.6F, 5.2F, 4.7F, 0.2608F, -0.0226F, 0.0843F));
		PartDefinition LTAIL_r1 = Body.addOrReplaceChild("LTAIL_r1", CubeListBuilder.create().texOffs(55, 24).addBox(-2.0F, -2.0F, 0.0F, 3.0F, 7.0F, 1.0F, new CubeDeformation(0.25F)),
				PartPose.offsetAndRotation(3.5F, 4.15F, 3.5F, 0.4349F, 0.0368F, -0.0791F));
		PartDefinition RTAIL_r1 = Body.addOrReplaceChild("RTAIL_r1", CubeListBuilder.create().texOffs(42, 24).addBox(-3.0F, -2.0F, -1.05F, 4.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-1.5F, 3.7F, 3.55F, 0.3914F, -0.0334F, 0.0807F));
		PartDefinition RightArm = partdefinition.addOrReplaceChild("RightArm", CubeListBuilder.create().texOffs(112, 24).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.offset(-5.0F, 2.0F, 0.0F));
		PartDefinition cube_r3 = RightArm.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(87, 33).addBox(-4.0F, -4.0F, -2.0F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.15F)),
				PartPose.offsetAndRotation(-0.45F, 5.75F, -0.5F, 0.0F, 0.0F, 0.0873F));
		PartDefinition RightArmLayer_r1 = RightArm.addOrReplaceChild("RightArmLayer_r1", CubeListBuilder.create().texOffs(90, 0).addBox(-8.0F, -24.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.75F)),
				PartPose.offsetAndRotation(-0.5F, 22.25F, 0.0F, 0.0F, 0.0F, 0.2007F));
		PartDefinition LeftArm = partdefinition.addOrReplaceChild("LeftArm",
				CubeListBuilder.create().texOffs(112, 40).mirror().addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)).mirror(false).texOffs(101, 11).addBox(-1.0F, 1.25F, -3.0F, 5.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)),
				PartPose.offset(5.0F, 2.0F, 0.0F));
		PartDefinition RightArmLayer_r2 = LeftArm.addOrReplaceChild("RightArmLayer_r2", CubeListBuilder.create().texOffs(73, 9).addBox(-8.0F, -24.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.6F)),
				PartPose.offsetAndRotation(-4.75F, 22.0F, 0.0F, 0.0F, 3.1416F, 0.0F));
		PartDefinition RightLeg = partdefinition.addOrReplaceChild("RightLeg", CubeListBuilder.create().texOffs(107, 0).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)).mirror(false),
				PartPose.offset(-1.9F, 12.0F, 0.0F));
		PartDefinition bootpl_r1 = RightLeg.addOrReplaceChild("bootpl_r1", CubeListBuilder.create().texOffs(89, 16).addBox(-3.7F, -12.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.6F)),
				PartPose.offsetAndRotation(1.7F, 12.0F, -0.7F, -0.1309F, 0.0F, 0.0F));
		PartDefinition LeftLeg = partdefinition.addOrReplaceChild("LeftLeg", CubeListBuilder.create().texOffs(107, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.offset(1.9F, 12.0F, 0.0F));
		PartDefinition bootpl_r2 = LeftLeg.addOrReplaceChild("bootpl_r2", CubeListBuilder.create().texOffs(89, 16).mirror().addBox(-0.1F, -12.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.6F)).mirror(false),
				PartPose.offsetAndRotation(-1.7F, 12.0F, -0.7F, -0.1309F, 0.0F, 0.0F));
		return LayerDefinition.create(meshdefinition, 128, 128);
	}
}
