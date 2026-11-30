import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Generates the mod's 16x16 textures. Run from the repo root: java tools/GenTextures.java
 * (then java tools/GenIcon.java to re-render the mod icon from them).
 *
 * <p>Colour ramps use the same tones as the vanilla copper blocks of each oxidation stage, so pipes sit well
 * next to them. Pipe models sample the 8x8 centre of the frame texture (pixels 4..11): the frame is a 2-pixel
 * bevelled band on rows/columns 4-5 and 10-11, running across the whole texture because arm and item faces
 * sample longer strips of it.
 */
public class GenTextures {
	static final String BLOCK = "src/main/resources/assets/copperpipes/textures/block/";
	static final String ITEM = "src/main/resources/assets/copperpipes/textures/item/";

	/** Darkest to brightest: outline, dark, mid, light, highlight. */
	static final int[] COPPER = {0x904931, 0xA75A40, 0xC26B4C, 0xD67B5B, 0xEE9A7E};
	static final int[] EXPOSED = {0x796454, 0x947661, 0xA87762, 0xBA8277, 0xD8A196};
	static final int[] WEATHERED = {0x497164, 0x6C975C, 0x64A077, 0x7AB799, 0x9FD2B6};
	static final int[] OXIDIZED = {0x3B6655, 0x4C9484, 0x53A178, 0x6EC59F, 0x98DDBE};

	/** Arrow colours on connectors: orange = items leave the container, blue = items go in. */
	static final int[] OUT_ARROW = {0x8A4A12, 0xFFB43C, 0xFFE29A};
	static final int[] IN_ARROW = {0x1F5E73, 0x4FC3E0, 0xB4F0FF};

	public static void main(String[] args) throws Exception {
		new File(BLOCK).mkdirs();
		new File(ITEM).mkdirs();
		write(frame(COPPER), BLOCK, "copper_pipe_frame");
		write(frame(EXPOSED), BLOCK, "exposed_copper_pipe_frame");
		write(frame(WEATHERED), BLOCK, "weathered_copper_pipe_frame");
		write(frame(OXIDIZED), BLOCK, "oxidized_copper_pipe_frame");
		write(glass(), BLOCK, "copper_pipe_glass");

		// Connector body sides: frame band + arrow. Models map "left" in the _h texture and "up" in the _v texture
		// towards the attached container, so the inlet arrow points there and the outlet arrow points away.
		BufferedImage inlet = arrowLeft(IN_ARROW);
		BufferedImage outlet = mirror(arrowLeft(OUT_ARROW));
		write(inlet, BLOCK, "inlet_connector_arrow_h");
		write(transpose(inlet), BLOCK, "inlet_connector_arrow_v");
		write(outlet, BLOCK, "outlet_connector_arrow_h");
		write(transpose(outlet), BLOCK, "outlet_connector_arrow_v");

		write(sortingCard(), ITEM, "sorting_card");
		write(wrench(), ITEM, "pipe_wrench");
	}

	// ---------------------------------------------------------------- pipes

	/**
	 * Bevelled frame: the top/left band is lit (highlight then light), the bottom/right band is shaded (dark then
	 * outline). Where bands cross there is a rivet. A little deterministic noise breaks up the flat bands.
	 */
	static BufferedImage frame(int[] c) {
		BufferedImage img = image();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int tx = band(x), ty = band(y);
				if (tx < 0 && ty < 0) {
					continue; // window: the glass shows here
				}
				int tone;
				if (tx >= 0 && ty >= 0) {
					tone = rivet(x, y, c);
				} else {
					tone = tx >= 0 ? tx : ty;
					// Noise only on the inner two tones, so the outline and highlight stay clean lines.
					if ((tone == 2 || tone == 3) && hash(x, y) % 5 == 0) {
						tone += hash(y, x) % 2 == 0 ? 1 : -1;
					}
					tone = c[tone];
				}
				img.setRGB(x, y, 0xFF000000 | tone);
			}
		}
		return img;
	}

	/** Tone index for a row/column inside a band, or -1 outside: 4 → highlight, 5 → mid, 10 → dark, 11 → outline. */
	static int band(int i) {
		return switch (i) {
			case 4 -> 4;
			case 5 -> 2;
			case 10 -> 1;
			case 11 -> 0;
			default -> -1;
		};
	}

	/** 2x2 rivet where two bands cross: bright top-left pixel, dark bottom-right, like a domed head. */
	static int rivet(int x, int y, int[] c) {
		boolean left = x == 4 || x == 10;
		boolean top = y == 4 || y == 10;
		if (left && top) return c[4];
		if (!left && !top) return c[0];
		return c[2];
	}

	/** Very faint cyan glass with a diagonal glint across the 4x4 window (pixels 6..9); mostly see-through. */
	static BufferedImage glass() {
		BufferedImage img = image();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int argb = 0x1CD0EAE9;
				int wx = x - 6, wy = y - 6;
				if (wy >= 0 && wy <= 3 && wx >= 0 && wx <= 3) {
					if (wx + wy == 2) argb = 0x88FFFFFF;
					else if (wx + wy == 3) argb = 0x44FFFFFF;
				}
				img.setRGB(x, y, argb);
			}
		}
		return img;
	}

	/** Copper band on rows 4-5 and 10-11, with an arrow pointing left between them (rows 6-9). */
	static BufferedImage arrowLeft(int[] a) {
		BufferedImage img = image();
		for (int x = 0; x < 16; x++) {
			for (int y : new int[] {4, 5, 10, 11}) {
				img.setRGB(x, y, 0xFF000000 | COPPER[band(y)]);
			}
		}
		// Rows 6-9 lie between the bands; the arrow head also covers the inner band rows 5 and 10, so it can be a
		// real triangle: tip at column 3, head 6 rows tall, shaft on rows 7-8 up to column 11.
		String[] fit = {
				"...o......",
				"..oh......",
				".ohhhhhhhh",
				".mmmmmmmmo",
				"..om......",
				"...o......"};
		for (int r = 0; r < fit.length; r++) {
			for (int col = 0; col < fit[r].length(); col++) {
				int rgb = switch (fit[r].charAt(col)) {
					case 'o' -> a[0];
					case 'm' -> a[1];
					case 'h' -> a[2];
					default -> -1;
				};
				if (rgb >= 0) {
					img.setRGB(col + 2, r + 5, 0xFF000000 | rgb); // the model shows columns 3..12
				}
			}
		}
		return img;
	}

	// ---------------------------------------------------------------- items

	/** Paper card with an outline, a copper header strip and two filter "rule" lines with copper bullets. */
	static BufferedImage sortingCard() {
		String[] art = {
				"................",
				"................",
				"................",
				"..oooooooooooo..",
				"..ohhhhhhhhhho..",
				"..ommmmmmmmmdo..",
				"..oppppppppppo..",
				"..opcplllllpso..",
				"..oppppppppppo..",
				"..opcpllllppso..",
				"..oppppppppppo..",
				"..osssssssssso..",
				"..oooooooooooo..",
				"................",
				"................",
				"................"};
		return paint(art, 'o', 0x5A4636, 'h', COPPER[4], 'm', COPPER[2], 'd', COPPER[1], 'p', 0xF2ECDD,
				's', 0xD6CCB6, 'l', 0x8A7F6B, 'c', COPPER[2]);
	}

	/** Copper open-end wrench, head top right with the jaw opening diagonally, handle to the bottom left. */
	static BufferedImage wrench() {
		boolean[][] solid = new boolean[16][16];
		double cx = 11, cy = 4.5; // head centre
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double dx = x - cx, dy = y - cy;
				double dist = Math.hypot(dx, dy);
				// Jaw: a slot 2 px wide running from the centre towards the top right.
				boolean slot = dx - dy > 0 && Math.abs(dx + dy) < 1.6;
				boolean head = dist <= 3.3 && !(dist < 1.5 || slot);
				// Handle: 2 px wide diagonal from the head down to the bottom left.
				boolean handle = x + y >= 14 && x + y <= 15 && x >= 2 && x <= 9;
				solid[y][x] = head || handle;
			}
		}
		return shade(solid, 0x6E3622, COPPER);
	}

	/**
	 * Turns a silhouette into a lit sprite: outline around it, highlight where the top-left neighbour is empty,
	 * dark where the bottom-right one is, mid elsewhere.
	 */
	static BufferedImage shade(boolean[][] solid, int outline, int[] c) {
		BufferedImage img = image();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (solid[y][x]) {
					boolean litEdge = !at(solid, x - 1, y) || !at(solid, x, y - 1);
					boolean darkEdge = !at(solid, x + 1, y) || !at(solid, x, y + 1);
					int tone = litEdge && !darkEdge ? c[4] : darkEdge && !litEdge ? c[1] : c[2];
					img.setRGB(x, y, 0xFF000000 | tone);
				} else if (at(solid, x - 1, y) || at(solid, x + 1, y) || at(solid, x, y - 1) || at(solid, x, y + 1)) {
					img.setRGB(x, y, 0xFF000000 | outline);
				}
			}
		}
		return img;
	}

	static boolean at(boolean[][] solid, int x, int y) {
		return x >= 0 && y >= 0 && x < 16 && y < 16 && solid[y][x];
	}

	// ---------------------------------------------------------------- helpers

	static BufferedImage paint(String[] art, Object... palette) {
		BufferedImage img = image();
		for (int y = 0; y < art.length; y++) {
			for (int x = 0; x < art[y].length(); x++) {
				char ch = art[y].charAt(x);
				for (int i = 0; i < palette.length; i += 2) {
					if ((Character) palette[i] == ch) {
						img.setRGB(x, y, 0xFF000000 | (Integer) palette[i + 1]);
					}
				}
			}
		}
		return img;
	}

	static int hash(int x, int y) {
		int h = x * 73856093 ^ y * 19349663;
		h ^= h >>> 13;
		return (h * 0x5bd1e995 >>> 16) & 0xFFFF;
	}

	static BufferedImage image() {
		return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
	}

	static BufferedImage mirror(BufferedImage src) {
		BufferedImage img = image();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(15 - x, y, src.getRGB(x, y));
			}
		}
		return img;
	}

	static BufferedImage transpose(BufferedImage src) {
		BufferedImage img = image();
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				img.setRGB(y, x, src.getRGB(x, y));
			}
		}
		return img;
	}

	static void write(BufferedImage img, String dir, String name) throws Exception {
		ImageIO.write(img, "png", new File(dir + name + ".png"));
		System.out.println("wrote " + name + ".png");
	}
}
