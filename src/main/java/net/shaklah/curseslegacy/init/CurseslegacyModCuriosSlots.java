package net.shaklah.curseslegacy.init;
import top.theillusivec4.curios.api.SlotTypeMessage;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.resources.ResourceLocation;

@Mod.EventBusSubscriber(modid = "curseslegacy", bus = Mod.EventBusSubscriber.Bus.MOD)
public class CurseslegacyModCuriosSlots {
	@SubscribeEvent
	public static void enqueueIMC(final InterModEnqueueEvent event) {
		InterModComms.sendTo("curios", SlotTypeMessage.REGISTER_TYPE,
				() -> new SlotTypeMessage.Builder("earring").icon(new ResourceLocation("curseslegacy:slot/empty_earring_slot")).size(2).build());
	}
}
