package dev.senlxng.skyblockmod.render;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

/**
 * Turns a set of highlighted blocks into one outline per patch plus tinted faces, pure Java
 * (fastutil only). Touching blocks of the same colour form a patch: only the edges on the outside
 * of a patch get a line (not every block's 12 edges), and every face that touches air gets a
 * see-through tint. Built once per scan (about a second), then only drawn.
 *
 * <p>Faces: 0 down, 1 up, 2 north (-z), 3 south (+z), 4 west (-x), 5 east (+x). {@code airMask}
 * bit {@code f} = that side of the block touches air (it's the side you can see).
 */
public final class RegionMesh {
	private static final int[] DX = {0, 0, 0, 0, -1, 1};
	private static final int[] DY = {-1, 1, 0, 0, 0, 0};
	private static final int[] DZ = {0, 0, -1, 1, 0, 0};
	/** The four sides of each face (directions in its plane). */
	private static final int[][] SIDES = {
			{2, 3, 4, 5}, {2, 3, 4, 5}, {0, 1, 4, 5}, {0, 1, 4, 5}, {0, 1, 2, 3}, {0, 1, 2, 3}};

	// Input blocks
	private int n;
	private int[] bx = new int[256];
	private int[] by = new int[256];
	private int[] bz = new int[256];
	private int[] bColor = new int[256];
	private int[] bMask = new int[256];
	private final Long2IntOpenHashMap index = new Long2IntOpenHashMap();

	// Output: faces (block + side + colour) and edges (two corners + the face's side + colour)
	public int faces;
	public int[] fx = new int[256];
	public int[] fy = new int[256];
	public int[] fz = new int[256];
	public int[] fSide = new int[256];
	public int[] fColor = new int[256];
	public int edges;
	public int[] e = new int[256 * 6]; // x1 y1 z1 x2 y2 z2
	public int[] eSide = new int[256];
	public int[] eColor = new int[256];

	public RegionMesh() {
		index.defaultReturnValue(-1);
	}

	private static long key(int x, int y, int z) {
		return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
	}

	public void clear() {
		n = 0;
		index.clear();
		faces = 0;
		edges = 0;
	}

	public int blocks() {
		return n;
	}

	public void add(int x, int y, int z, int color, int airMask) {
		if (n == bx.length) {
			int c = n * 2;
			bx = java.util.Arrays.copyOf(bx, c);
			by = java.util.Arrays.copyOf(by, c);
			bz = java.util.Arrays.copyOf(bz, c);
			bColor = java.util.Arrays.copyOf(bColor, c);
			bMask = java.util.Arrays.copyOf(bMask, c);
		}
		bx[n] = x;
		by[n] = y;
		bz[n] = z;
		bColor[n] = color;
		bMask[n] = airMask;
		index.put(key(x, y, z), n);
		n++;
	}

	/** Works out the faces and outside edges of what was added. */
	public void build() {
		faces = 0;
		edges = 0;
		for (int i = 0; i < n; i++) {
			int mask = bMask[i];
			for (int f = 0; f < 6; f++) {
				if ((mask & (1 << f)) == 0) {
					continue;
				}
				addFace(bx[i], by[i], bz[i], f, bColor[i]);
				for (int d : SIDES[f]) {
					// No line where the same face carries on flat into a block of the same patch
					int j = index.get(key(bx[i] + DX[d], by[i] + DY[d], bz[i] + DZ[d]));
					if (j >= 0 && bColor[j] == bColor[i] && (bMask[j] & (1 << f)) != 0) {
						continue;
					}
					addEdge(i, f, d);
				}
			}
		}
	}

	private void addFace(int x, int y, int z, int side, int color) {
		if (faces == fx.length) {
			int c = faces * 2;
			fx = java.util.Arrays.copyOf(fx, c);
			fy = java.util.Arrays.copyOf(fy, c);
			fz = java.util.Arrays.copyOf(fz, c);
			fSide = java.util.Arrays.copyOf(fSide, c);
			fColor = java.util.Arrays.copyOf(fColor, c);
		}
		fx[faces] = x;
		fy[faces] = y;
		fz[faces] = z;
		fSide[faces] = side;
		fColor[faces] = color;
		faces++;
	}

	/** The edge of block i's face f on side d. */
	private void addEdge(int i, int f, int d) {
		if (edges == eSide.length) {
			int c = edges * 2;
			e = java.util.Arrays.copyOf(e, c * 6);
			eSide = java.util.Arrays.copyOf(eSide, c);
			eColor = java.util.Arrays.copyOf(eColor, c);
		}
		int lx = bx[i];
		int ly = by[i];
		int lz = bz[i];
		// Pin the face's axis and the side's axis (+1 on the positive sides); the third runs the block
		int af = axis(f);
		int ad = axis(d);
		if (af == 0 || ad == 0) {
			lx += af == 0 ? f & 1 : d & 1;
		}
		if (af == 1 || ad == 1) {
			ly += af == 1 ? f & 1 : d & 1;
		}
		if (af == 2 || ad == 2) {
			lz += af == 2 ? f & 1 : d & 1;
		}
		int t = 3 - af - ad;
		int hx = lx + (t == 0 ? 1 : 0);
		int hy = ly + (t == 1 ? 1 : 0);
		int hz = lz + (t == 2 ? 1 : 0);
		int o = edges * 6;
		e[o] = lx;
		e[o + 1] = ly;
		e[o + 2] = lz;
		e[o + 3] = hx;
		e[o + 4] = hy;
		e[o + 5] = hz;
		eSide[edges] = f;
		eColor[edges] = bColor[i];
		edges++;
	}

	/** 0 = x, 1 = y, 2 = z. */
	static int axis(int side) {
		return side < 2 ? 1 : side < 4 ? 2 : 0;
	}

	public static int dx(int side) {
		return DX[side];
	}

	public static int dy(int side) {
		return DY[side];
	}

	public static int dz(int side) {
		return DZ[side];
	}
}
