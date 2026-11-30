import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Renders the mod icon (128x128) from the pipe textures: an isometric T-junction of copper pipe, drawn texel by
 * texel like the game would, with Minecraft-style face shading. Run from the repo root after GenTextures:
 * java tools/GenIcon.java
 */
public class GenIcon {
	static final String TEX = "src/main/resources/assets/copperpipes/textures/block/";
	static final String OUT = "src/main/resources/assets/copperpipes/icon.png";
	static final int SIZE = 128;
	/** Empty border around the model, in pixels. */
	static final int MARGIN = 4;
	/** Screen pixels per model unit and offset; chosen in {@link #fit} so the model fills the icon. */
	static double scale = 1, offsetX, offsetY;


	/** How a face samples the frame texture. */
	enum Mode { SQUARE, STRIP_S, STRIP_T }

	/**
	 * A quad; corner 0 to 1 is the texture's s direction, corner 0 to 3 its t direction, ns/nt texels each way.
	 * SQUARE faces show the 8x8 centre (square frame, for junctions and pipe ends); STRIP faces repeat columns
	 * 6..9 along their length, so only the two bands along the pipe show, like arms and straight pipes in game.
	 */
	record Face(double[][] corners, BufferedImage tex, int ns, int nt, Mode mode, double light) {
		double depth() {
			double d = 0;
			for (double[] c : corners) d += c[0] + c[1] + c[2];
			return d / 4;
		}

		int texel(int i, int j) {
			return switch (this.mode) {
				case SQUARE -> this.tex.getRGB(4 + i, 4 + j);
				case STRIP_S -> this.tex.getRGB(6 + i % 4, 4 + j);
				case STRIP_T -> this.tex.getRGB(6 + j % 4, 4 + i);
			};
		}
	}

	public static void main(String[] args) throws Exception {
		BufferedImage frame = ImageIO.read(new File(TEX + "copper_pipe_frame.png"));
		BufferedImage glass = ImageIO.read(new File(TEX + "copper_pipe_glass.png"));
		List<Face> faces = new ArrayList<>();

		// A T-junction: a horizontal pipe along x with a junction block in the middle and an arm going up.
		// Sides: north, south, west, east, up, down.
		for (double inset : new double[] {0, 0.05}) {
			BufferedImage t = inset == 0 ? frame : glass;
			double a = 4 + inset, b = 12 - inset;
			box(faces, t, new double[] {-4, a, a}, new double[] {4, b, b}, 0, new boolean[] {true, true, true, false, true, true});
			box(faces, t, new double[] {4, a, a}, new double[] {12, b, b}, -1, new boolean[] {true, true, false, false, false, true});
			box(faces, t, new double[] {12, a, a}, new double[] {20, b, b}, 0, new boolean[] {true, true, false, true, true, true});
			box(faces, t, new double[] {a, 12, a}, new double[] {b, 20, b}, 1, new boolean[] {true, true, true, true, true, false});
		}

		BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		fit(faces);
		faces.sort(Comparator.comparingDouble(Face::depth));
		for (Face f : faces) {
			draw(g, f);
		}
		g.dispose();
		ImageIO.write(img, "png", new File(OUT));
		System.out.println("wrote " + OUT);
	}

	/** Adds a box's faces; {@code axis} is the pipe direction (0 = x, 1 = y, -1 = junction block, all square). */
	static void box(List<Face> faces, BufferedImage t, double[] lo, double[] hi, int axis, boolean[] sides) {
		double x0 = lo[0], y0 = lo[1], z0 = lo[2], x1 = hi[0], y1 = hi[1], z1 = hi[2];
		double[][][] quads = {
				{{x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}},
				{{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}},
				{{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}},
				{{x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}},
				{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}},
				{{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}}};
		double[] light = {0.8, 0.8, 0.6, 0.6, 1.0, 0.5};
		for (int k = 0; k < 6; k++) {
			if (!sides[k]) continue;
			double[][] c = quads[k];
			double[] s = sub(c[1], c[0]), tt = sub(c[3], c[0]);
			Mode mode = axis >= 0 && s[axis] != 0 ? Mode.STRIP_S : axis >= 0 && tt[axis] != 0 ? Mode.STRIP_T : Mode.SQUARE;
			faces.add(new Face(c, t, (int) Math.round(len(s)), (int) Math.round(len(tt)), mode, light[k]));
		}
	}

	static double[] sub(double[] a, double[] b) {
		return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	static double len(double[] v) {
		return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
	}

	/** Draws a face texel by texel: each texel is a small parallelogram filled with its (shaded) colour. */
	static void draw(Graphics2D g, Face f) {
		int ns = f.ns(), nt = f.nt();
		for (int j = 0; j < nt; j++) {
			for (int i = 0; i < ns; i++) {
				int argb = f.texel(Math.min(i, ns - 1), Math.min(j, nt - 1));
				int alpha = argb >>> 24;
				if (alpha == 0) continue;
				double s0 = (double) i / ns, s1 = (double) (i + 1) / ns, t0 = (double) j / nt, t1 = (double) (j + 1) / nt;
				Polygon p = new Polygon();
				for (double[] st : new double[][] {{s0, t0}, {s1, t0}, {s1, t1}, {s0, t1}}) {
					int[] sp = project(lerp(f.corners(), st[0], st[1]));
					p.addPoint(sp[0], sp[1]);
				}
				int r = (int) (((argb >> 16) & 255) * f.light()), gr = (int) (((argb >> 8) & 255) * f.light()), b = (int) ((argb & 255) * f.light());
				g.setColor(new Color(r, gr, b, alpha));
				g.fillPolygon(p);
			}
		}
	}


	/** Bilinear point on the face: s runs from corner 0 to 1, t from corner 0 to 3. */
	static double[] lerp(double[][] c, double s, double t) {
		double[] out = new double[3];
		for (int k = 0; k < 3; k++) {
			double top = c[0][k] + (c[1][k] - c[0][k]) * s;
			double bottom = c[3][k] + (c[2][k] - c[3][k]) * s;
			out[k] = top + (bottom - top) * t;
		}
		return out;
	}

	/** Isometric projection looking from +x, +y, +z, in model units (before scaling). */
	static double[] iso(double[] w) {
		return new double[] {(w[0] - w[2]) * Math.cos(Math.PI / 6), (w[0] + w[2]) * Math.sin(Math.PI / 6) - w[1]};
	}

	static int[] project(double[] w) {
		double[] p = iso(w);
		return new int[] {(int) Math.round(offsetX + p[0] * scale), (int) Math.round(offsetY + p[1] * scale)};
	}

	/** Picks the scale and offset that centre the model's outline in the icon with {@link #MARGIN} to spare. */
	static void fit(List<Face> faces) {
		double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
		for (Face f : faces) {
			for (double[] c : f.corners()) {
				double[] p = iso(c);
				minX = Math.min(minX, p[0]);
				maxX = Math.max(maxX, p[0]);
				minY = Math.min(minY, p[1]);
				maxY = Math.max(maxY, p[1]);
			}
		}
		scale = (SIZE - 2.0 * MARGIN) / Math.max(maxX - minX, maxY - minY);
		offsetX = SIZE / 2.0 - (minX + maxX) / 2 * scale;
		offsetY = SIZE / 2.0 - (minY + maxY) / 2 * scale;
	}
}
