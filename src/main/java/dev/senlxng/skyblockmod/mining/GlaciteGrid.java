package dev.senlxng.skyblockmod.mining;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The Glacite Map's memory, pure Java: for every block column of the Dwarven Mines
 * (x and z from -512 to 511) which ore or gemstone was last seen there ({@link OreKind}
 * ordinal + 1, 0 = nothing). The tunnels don't move, so what you've seen stays on the map
 * between lobbies (saved gzipped, ~1 MB raw, a few KB packed). No allocations to read or write.
 */
public final class GlaciteGrid {
	public static final int HALF = 512;
	public static final int SIZE = HALF * 2;
	private static final OreKind[] KINDS = OreKind.values();

	private final byte[] cells = new byte[SIZE * SIZE];
	private boolean dirty;
	private int version;

	public static boolean inside(int x, int z) {
		return x >= -HALF && x < HALF && z >= -HALF && z < HALF;
	}

	/** What was seen at column (x, z), or null. */
	public OreKind get(int x, int z) {
		if (!inside(x, z)) {
			return null;
		}
		int v = cells[(z + HALF) * SIZE + x + HALF];
		return v == 0 ? null : KINDS[v - 1];
	}

	/** Sets column (x, z) (null = nothing there any more). Outside the grid: ignored. */
	public void set(int x, int z, OreKind k) {
		if (!inside(x, z)) {
			return;
		}
		int i = (z + HALF) * SIZE + x + HALF;
		byte v = (byte) (k == null ? 0 : k.ordinal() + 1);
		if (cells[i] != v) {
			cells[i] = v;
			dirty = true;
			version++;
		}
	}

	/** Changes since start (the map picture is redrawn when it moves). */
	public int version() {
		return version;
	}

	/** True once after something changed (then saved). */
	public boolean takeDirty() {
		boolean d = dirty;
		dirty = false;
		return d;
	}

	public void clear() {
		java.util.Arrays.fill(cells, (byte) 0);
		dirty = true;
		version++;
	}

	/** How many columns hold something. */
	public int count() {
		int n = 0;
		for (byte b : cells) {
			if (b != 0) {
				n++;
			}
		}
		return n;
	}

	public byte[] toGzip() throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream(16 * 1024);
		try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
			gz.write(cells);
		}
		return out.toByteArray();
	}

	/** Loads a saved map; a file of the wrong size or with unknown ores is ignored (false). */
	public boolean fromGzip(byte[] data) throws IOException {
		byte[] in;
		try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(data))) {
			in = gz.readNBytes(SIZE * SIZE + 1);
		}
		if (in.length != SIZE * SIZE) {
			return false;
		}
		for (byte b : in) {
			if (b < 0 || b > KINDS.length) {
				return false;
			}
		}
		System.arraycopy(in, 0, cells, 0, cells.length);
		version++;
		return true;
	}
}
