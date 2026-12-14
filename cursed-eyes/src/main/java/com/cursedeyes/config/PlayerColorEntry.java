package com.cursedeyes.config;

/**
 * Per-player color override entry.
 * UUID takes priority over player name when both are present.
 */
public class PlayerColorEntry {
	public String uuid = "";
	public String name = "";
	public int colorRgb = 0xFDE047;
	public boolean enabled = true;
	public boolean applyInOpenEyes = true;

	public PlayerColorEntry() {
	}

	public PlayerColorEntry(String uuid, String name, int colorRgb, boolean enabled, boolean applyInOpenEyes) {
		this.uuid = uuid == null ? "" : uuid.trim();
		this.name = name == null ? "" : name.trim();
		this.colorRgb = colorRgb & 0xFFFFFF;
		this.enabled = enabled;
		this.applyInOpenEyes = applyInOpenEyes;
	}

	public PlayerColorEntry copy() {
		return new PlayerColorEntry(uuid, name, colorRgb, enabled, applyInOpenEyes);
	}
}
