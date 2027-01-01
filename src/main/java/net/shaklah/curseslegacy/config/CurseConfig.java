package net.shaklah.curseslegacy.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class CurseConfig {
	public static final ForgeConfigSpec SPEC;

	public static final ForgeConfigSpec.DoubleValue MAX_SANITY;
	public static final ForgeConfigSpec.DoubleValue LOW_SANITY_THRESHOLD;
	public static final ForgeConfigSpec.BooleanValue ENABLE_INSANITY;
	public static final ForgeConfigSpec.DoubleValue SPELL_CAST_SANITY_COST;
	public static final ForgeConfigSpec.BooleanValue ENABLE_NIGHTMARE_CREATURES;
	public static final ForgeConfigSpec.BooleanValue ENABLE_HUD;
	public static final ForgeConfigSpec.BooleanValue ENABLE_LOW_SANITY_EFFECTS;
	public static final ForgeConfigSpec.BooleanValue ENABLE_SCREEN_SHADERS;
	public static final ForgeConfigSpec.BooleanValue ENABLE_SANITY_SOUNDS;
	public static final ForgeConfigSpec.DoubleValue SANITY_SOUND_VOLUME;
	public static final ForgeConfigSpec.BooleanValue SHOW_SANITY_NUMBER;

	static {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

		builder.push("sanity");
		MAX_SANITY = builder
				.comment("Максимальное значение рассудка.")
				.defineInRange("maxSanity", 100.0D, 1.0D, 10000.0D);
		LOW_SANITY_THRESHOLD = builder
				.comment("Порог предупреждений и галлюцинаций при низком рассудке.")
				.defineInRange("lowSanityThreshold", 30.0D, 0.0D, 10000.0D);
		ENABLE_INSANITY = builder
				.comment("Включить игровой эффект безумия при нулевом рассудке, включая потерю здоровья и маны.")
				.define("enableInsanity", true);
		SPELL_CAST_SANITY_COST = builder
				.comment("Потеря рассудка за 20 маны в Iron's Spells 'n Spellbooks. Максимум 5 за заклинание. Проклятый шлем удваивает потерю и предел. Значение 0 отключает расход.")
				.defineInRange("spellCastSanityCost", 1.0D, 0.0D, 100.0D);

		builder.push("nightmare");
		ENABLE_NIGHTMARE_CREATURES = builder
				.comment("Разрешить нападения кошмарных гончих при низком рассудке.")
				.define("enableNightmareCreatures", true);
		builder.pop();
		builder.pop();

		builder.push("hud");
		ENABLE_HUD = builder
				.comment("Показывать индикатор рассудка. Для эффектов рассудка индикатор должен быть включён.")
				.define("enableHud", true);
		ENABLE_LOW_SANITY_EFFECTS = builder
				.comment("Включить виньетку, капилляры, анимацию глаза и галлюцинации.")
				.define("enableLowSanityEffects", true);
		ENABLE_SCREEN_SHADERS = builder
				.comment("Включить обесцвечивание и искажение экрана. Можно отключить при несовместимости с другими шейдерами.")
				.define("enableScreenShaders", true);
		ENABLE_SANITY_SOUNDS = builder
				.comment("Включить сердцебиение и звуки галлюцинаций.")
				.define("enableSanitySounds", true);
		SANITY_SOUND_VOLUME = builder
				.comment("Громкость сердцебиения и звуков галлюцинаций от 0 до 1.")
				.defineInRange("sanitySoundVolume", 0.8D, 0.0D, 1.0D);
		SHOW_SANITY_NUMBER = builder
				.comment("Показывать число над индикатором рассудка.")
				.define("showNumber", false);
		builder.pop();

		SPEC = builder.build();
	}

	private CurseConfig() {
	}
}
