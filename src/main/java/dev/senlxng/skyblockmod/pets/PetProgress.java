package dev.senlxng.skyblockmod.pets;

/**
 * Turns the Pet widget's "xp/needed" readings into XP gained, across level-ups. Pure Java.
 */
public final class PetProgress {
	private String name;
	private int level = -1;
	private double xp = Double.NaN;
	private double needed = Double.NaN;

	/** XP gained since the last reading (0 when unknown, or when the pet changed). */
	public double observe(String petName, int lvl, double curXp, double curNeeded) {
		double gain = 0;
		boolean same = petName != null && petName.equals(name);
		if (same && !Double.isNaN(xp) && !Double.isNaN(curXp)) {
			if (lvl == level && curXp >= xp) {
				gain = curXp - xp;
			} else if (lvl == level + 1 && !Double.isNaN(needed)) {
				gain = Math.max(0, needed - xp) + curXp;
			}
		}
		name = petName;
		level = lvl;
		xp = curXp;
		needed = curNeeded;
		return gain;
	}

	public void reset() {
		name = null;
		level = -1;
		xp = Double.NaN;
		needed = Double.NaN;
	}
}
