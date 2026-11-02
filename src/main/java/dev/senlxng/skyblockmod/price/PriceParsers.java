package dev.senlxng.skyblockmod.price;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Reads the price lists with a streaming JSON reader, keeping only the numbers we use.
 * The bazaar response is ~3.5 MB (mostly order books), so building a full JSON tree would
 * waste memory; streaming skips everything else. Pure Java (Gson only).
 */
public final class PriceParsers {
	private PriceParsers() {
	}

	/** Bazaar prices: what you pay to buy instantly, and what you get selling instantly. */
	public record Bazaar(Map<String, Double> buy, Map<String, Double> sell) {
	}

	/**
	 * Hypixel {@code /v2/skyblock/bazaar}:
	 * {@code {"success":true,"products":{"ID":{"quick_status":{"buyPrice":..,"sellPrice":..}, ...}}}}
	 */
	public static Bazaar bazaar(Reader in) throws IOException {
		Map<String, Double> buy = new HashMap<>(4096);
		Map<String, Double> sell = new HashMap<>(4096);
		boolean success = false;
		try (JsonReader r = new JsonReader(in)) {
			r.beginObject();
			while (r.hasNext()) {
				String name = r.nextName();
				if (name.equals("success")) {
					success = r.nextBoolean();
				} else if (name.equals("products")) {
					r.beginObject();
					while (r.hasNext()) {
						readProduct(r, r.nextName(), buy, sell);
					}
					r.endObject();
				} else {
					r.skipValue();
				}
			}
			r.endObject();
		}
		if (!success) {
			throw new IOException("Bazaar API answered success=false");
		}
		return new Bazaar(buy, sell);
	}

	private static void readProduct(JsonReader r, String id, Map<String, Double> buy, Map<String, Double> sell)
			throws IOException {
		r.beginObject();
		while (r.hasNext()) {
			if (!r.nextName().equals("quick_status")) {
				r.skipValue(); // order books etc.
				continue;
			}
			r.beginObject();
			while (r.hasNext()) {
				String field = r.nextName();
				if (field.equals("buyPrice")) {
					putPositive(buy, id, r.nextDouble());
				} else if (field.equals("sellPrice")) {
					putPositive(sell, id, r.nextDouble());
				} else {
					r.skipValue();
				}
			}
			r.endObject();
		}
		r.endObject();
	}

	/** A flat {@code {"ID": price, ...}} object (lowest BIN, averages, and our own cache files). */
	public static Map<String, Double> flat(Reader in) throws IOException {
		Map<String, Double> out = new HashMap<>(8192);
		try (JsonReader r = new JsonReader(in)) {
			r.beginObject();
			while (r.hasNext()) {
				String id = r.nextName();
				if (r.peek() == JsonToken.NUMBER) {
					putPositive(out, id, r.nextDouble());
				} else {
					r.skipValue(); // null or anything odd
				}
			}
			r.endObject();
		}
		return out;
	}

	private static void putPositive(Map<String, Double> map, String id, double v) {
		if (v > 0 && !Double.isInfinite(v)) {
			map.put(id, v);
		}
	}
}
