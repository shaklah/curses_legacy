package net.shaklah.curseslegacy.hearts;

public enum HeartKind {
	SOUL("soul"),
	CURSED("cursed"),
	SILVER("silver");

	private final String id;

	HeartKind(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public String translationKey() {
		return "heart.curseslegacy." + id;
	}
}
