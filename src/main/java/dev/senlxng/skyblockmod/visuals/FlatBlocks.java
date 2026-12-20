package dev.senlxng.skyblockmod.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.senlxng.skyblockmod.QuietLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Mining Mode's painter: overwrites some block textures in the block atlas (on the GPU) with one
 * flat colour, every mip level, padding included. Chunks point into the atlas, so the change shows
 * at once: no resource reload, no chunk rebuild (works the same with Sodium). Turning it off writes
 * the real pixels back from the sprite's own images. After a resource reload (F3+T, a pack change)
 * the atlas is a new texture with the real pixels, and the next {@link #apply} paints it again.
 */
public final class FlatBlocks {
	private static final VarHandle BY_MIP = find();

	private static GpuTexture patchedTex;
	private static int patchedKey;
	private static final List<TextureAtlasSprite> patched = new ArrayList<>();

	/** Smoke test: how many textures are painted right now. */
	public static int painted;

	private FlatBlocks() {
	}

	private static VarHandle find() {
		try {
			return MethodHandles.privateLookupIn(SpriteContents.class, MethodHandles.lookup())
					.findVarHandle(SpriteContents.class, "byMipLevel", NativeImage[].class);
		} catch (ReflectiveOperationException | RuntimeException e) {
			QuietLog.warnOnce("flatblocks-field", "Mining Mode can't restore textures", e);
			return null;
		}
	}

	private static TextureAtlas atlas(Minecraft mc) {
		try {
			return mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** True when the atlas already shows what {@code key} stands for. Main thread, no allocation. */
	public static boolean upToDate(Minecraft mc, int key) {
		TextureAtlas a = atlas(mc);
		if (a == null || a.getTexture() == null) {
			return true;
		}
		return a.getTexture() == patchedTex && key == patchedKey;
	}

	/**
	 * Paints {@code colors} (sprite path -> ARGB) and restores everything painted before that isn't
	 * in it. An empty map = the real textures everywhere. Main thread, outside rendering.
	 */
	public static void apply(Minecraft mc, Map<String, Integer> colors, int key) {
		TextureAtlas a = atlas(mc);
		if (a == null || a.getTexture() == null) {
			return;
		}
		GpuTexture tex = a.getTexture();
		try {
			CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
			if (tex == patchedTex) {
				for (TextureAtlasSprite s : patched) {
					restore(enc, tex, s);
				}
			}
			// A different texture = a fresh atlas from a reload: the real pixels are already there
			patched.clear();
			TextureAtlasSprite missing = a.missingSprite();
			for (Map.Entry<String, Integer> e : colors.entrySet()) {
				TextureAtlasSprite s = a.getSprite(Identifier.withDefaultNamespace(e.getKey()));
				if (s == null || s == missing || s.isAnimated()) {
					continue;
				}
				fill(enc, tex, s, e.getValue());
				patched.add(s);
			}
		} catch (RuntimeException e) {
			QuietLog.warnOnce("flatblocks-apply", "Mining Mode couldn't paint the block textures", e);
		}
		painted = patched.size();
		patchedTex = tex;
		patchedKey = key;
	}

	/** Forget the atlas (the next apply starts over). */
	public static void reset() {
		patchedTex = null;
		patchedKey = 0;
		patched.clear();
		painted = 0;
	}

	/** The sprite's padding (getX/getY are the padded corner; the picture starts at x + padding). */
	private static int paddingOf(TextureAtlasSprite s) {
		return PADDING == null ? 0 : (int) PADDING.get(s);
	}

	private static final VarHandle PADDING = findPadding();

	private static VarHandle findPadding() {
		try {
			return MethodHandles.privateLookupIn(TextureAtlasSprite.class, MethodHandles.lookup())
					.findVarHandle(TextureAtlasSprite.class, "padding", int.class);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	private static void fill(CommandEncoder enc, GpuTexture tex, TextureAtlasSprite s, int argb) {
		int p = paddingOf(s);
		int w = s.contents().width() + 2 * p;
		int h = s.contents().height() + 2 * p;
		for (int m = 0; m < tex.getMipLevels(); m++) {
			int mw = w >> m;
			int mh = h >> m;
			if (mw < 1 || mh < 1) {
				break;
			}
			try (NativeImage img = new NativeImage(mw, mh, false)) {
				img.fillRect(0, 0, mw, mh, argb);
				enc.writeToTexture(tex, img, m, 0, s.getX() >> m, s.getY() >> m);
			}
		}
	}

	/** Writes the sprite's real pixels back, the padding filled from the nearest edge pixel. */
	private static void restore(CommandEncoder enc, GpuTexture tex, TextureAtlasSprite s) {
		if (BY_MIP == null) {
			return;
		}
		NativeImage[] mips = (NativeImage[]) BY_MIP.get(s.contents());
		if (mips == null) {
			return;
		}
		int p = paddingOf(s);
		int w = s.contents().width() + 2 * p;
		int h = s.contents().height() + 2 * p;
		for (int m = 0; m < tex.getMipLevels() && m < mips.length; m++) {
			NativeImage src = mips[m];
			int mw = w >> m;
			int mh = h >> m;
			if (src == null || mw < 1 || mh < 1) {
				break;
			}
			int pm = p >> m;
			int sw = src.getWidth();
			int sh = src.getHeight();
			try (NativeImage img = new NativeImage(mw, mh, false)) {
				for (int y = 0; y < mh; y++) {
					int sy = Math.max(0, Math.min(sh - 1, y - pm));
					for (int x = 0; x < mw; x++) {
						int sx = Math.max(0, Math.min(sw - 1, x - pm));
						img.setPixel(x, y, src.getPixel(sx, sy));
					}
				}
				enc.writeToTexture(tex, img, m, 0, s.getX() >> m, s.getY() >> m);
			}
		}
	}
}
