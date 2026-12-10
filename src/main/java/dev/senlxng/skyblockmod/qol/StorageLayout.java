package dev.senlxng.skyblockmod.qol;

/**
 * Where the storage pages go when they're shown side by side (0.5.17): pages in rows of
 * {@link #cols}, reading order (Ender Chest 1, 2, 3 ... then backpacks), with the number of
 * columns chosen so everything is as big as possible while it all fits the box. Sizes are
 * "virtual" (an 18 px slot); {@link #scale} shrinks them to fit. Pure Java.
 */
public final class StorageLayout {
	public static final int CELL = 18;
	public static final int COLS = 9;
	public static final int TITLE = 11;
	public static final int GAP = 6;
	public static final int PAGE_W = COLS * CELL;

	public final int cols;
	public final float scale;
	/** Top-left corner of each page (virtual units). */
	public final int[] x;
	public final int[] y;
	/** Size of everything together (virtual units). */
	public final int width;
	public final int height;

	private StorageLayout(int cols, float scale, int[] x, int[] y, int width, int height) {
		this.cols = cols;
		this.scale = scale;
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	public static int pageHeight(int rows) {
		return TITLE + Math.max(1, rows) * CELL;
	}

	/**
	 * Best layout for pages with {@code rows[i]} rows in a box. The scale is at most
	 * {@code maxScale}; if even the best one is below {@code minScale} that is used and the
	 * height is bigger than the box (the caller scrolls).
	 */
	public static StorageLayout fit(int[] rows, int boxW, int boxH, float minScale, float maxScale) {
		int n = rows.length;
		if (n == 0) {
			return new StorageLayout(1, maxScale, new int[0], new int[0], 0, 0);
		}
		int bestCols = 1;
		float best = -1;
		for (int c = 1; c <= n; c++) {
			int w = c * PAGE_W + (c - 1) * GAP;
			int h = gridHeight(rows, c);
			float s = Math.min(maxScale, Math.min(boxW / (float) w, boxH / (float) h));
			if (s > best + 1e-4f) {
				best = s;
				bestCols = c;
			}
		}
		float scale = Math.max(minScale, best);
		// At the smallest scale, use as many columns as fit the width (less scrolling)
		if (best < minScale) {
			bestCols = Math.max(1, Math.min(n, (int) ((boxW / minScale + GAP) / (PAGE_W + GAP))));
		}
		int[] x = new int[n];
		int[] y = new int[n];
		int top = 0;
		for (int start = 0; start < n; start += bestCols) {
			int rowH = 0;
			for (int i = start; i < Math.min(n, start + bestCols); i++) {
				x[i] = (i - start) * (PAGE_W + GAP);
				y[i] = top;
				rowH = Math.max(rowH, pageHeight(rows[i]));
			}
			top += rowH + GAP;
		}
		int width = Math.min(n, bestCols) * (PAGE_W + GAP) - GAP;
		return new StorageLayout(bestCols, scale, x, y, width, top - GAP);
	}

	private static int gridHeight(int[] rows, int cols) {
		int h = 0;
		for (int start = 0; start < rows.length; start += cols) {
			int rowH = 0;
			for (int i = start; i < Math.min(rows.length, start + cols); i++) {
				rowH = Math.max(rowH, pageHeight(rows[i]));
			}
			h += rowH + GAP;
		}
		return h - GAP;
	}

	/**
	 * Masonry for the big storage view (0.5.21): each page (in order) goes into the column that is
	 * shortest so far (leftmost on a tie). Returns {@code {col0, y0, col1, y1, ..., totalHeight}}.
	 */
	public static int[] masonry(int[] heights, int cols, int gap) {
		int c = Math.max(1, cols);
		int[] colH = new int[c];
		int[] out = new int[heights.length * 2 + 1];
		for (int i = 0; i < heights.length; i++) {
			int best = 0;
			for (int k = 1; k < c; k++) {
				if (colH[k] < colH[best]) {
					best = k;
				}
			}
			out[2 * i] = best;
			out[2 * i + 1] = colH[best];
			colH[best] += heights[i] + gap;
		}
		int total = 0;
		for (int h : colH) {
			total = Math.max(total, h);
		}
		out[out.length - 1] = Math.max(0, total - gap);
		return out;
	}
}
