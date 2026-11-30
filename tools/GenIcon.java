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

	record Face(double[][] corners, BufferedImage tex, double u0, double v0, double u1, double v1, double light) {
		double depth() {
			double d = 0;
			for (double[] c : corners) d += c[0] + c[1] + c[2];
			return d / 4;
		}
	}

	public static void main(String[] args) throws Exception {
		BufferedImage frame = ImageIO.read(new File(TEX + "copper_pipe_frame.png"));
		BufferedImage glass = ImageIO.read(new File(TEX + "copper_pipe_glass.png"));
		List<Face> faces = new ArrayList<>();

		// Horizontal pipe along x (two blocks long), with a gap in its top where the vertical arm joins.
		for (double inset : new double[] {0, 0.05}) {
			BufferedImage t = inset == 0 ? frame : glass;
			double a = 4 + inset, b = 12 - inset;
			box(faces, t, -4, a, a, 20, b, b, inset, new boolean[] {true, true, true, true, false, true}, 4, 28);
			// Top of the horizontal pipe, minus the junction square.
			faces.add(face(t, new double[][] {{-4, b, a}, {4, b, a}, {4, b, b}, {-4, b, b}}, 4, 4, 12, 12, 1.0));
			faces.add(face(t, new double[][] {{12, b, a}, {20, b, a}, {20, b, b}, {12, b, b}}, 4, 4, 12, 12, 1.0));
			// Vertical arm going up, open at the top (end face) and joined at the bottom.
			box(faces, t, a, 12, a, b, 20, b, inset, new boolean[] {true, true, true, true, true, false}, 4, 12);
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

	/**
	 * Adds the faces of a box. {@code sides} = north, south, west, east, up, down. Side faces along the box's long
	 * axis sample u in [u0, u1]; end faces sample the 8x8 centre.
	 */
	static void box(List<Face> faces, BufferedImage t, double x0, double y0, double z0, double x1, double y1, double z1,
			double inset, boolean[] sides, double u0, double u1) {
		boolean alongX = x1 - x0 > y1 - y0;
		double lo = 4 + inset, hi = 12 - inset;
		if (sides[0]) faces.add(face(t, new double[][] {{x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}}, alongX ? u0 : 4, alongX ? 4 : u0, alongX ? u1 : 12, alongX ? 12 : u1, 0.8));
		if (sides[1]) faces.add(face(t, new double[][] {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}}, alongX ? u0 : 4, alongX ? 4 : u0, alongX ? u1 : 12, alongX ? 12 : u1, 0.8));
		if (sides[2]) faces.add(face(t, new double[][] {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}}, 4, alongX ? 4 : u0, 12, alongX ? 12 : u1, 0.6));
		if (sides[3]) faces.add(face(t, new double[][] {{x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}}, 4, alongX ? 4 : u0, 12, alongX ? 12 : u1, 0.6));
		if (sides[4]) faces.add(face(t, new double[][] {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}, alongX ? u0 : 4, 4, alongX ? u1 : 12, 12, 1.0));
		if (sides[5]) faces.add(face(t, new double[][] {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}}, alongX ? u0 : 4, 4, alongX ? u1 : 12, 12, 0.5));
	}

	/** Corners go top-left, top-right, bottom-right, bottom-left in texture space. */
	static Face face(BufferedImage t, double[][] c, double u0, double v0, double u1, double v1, double light) {
		return new Face(c, t, u0, v0, u1, v1, light);
	}

	/** Draws a face texel by texel: each texel is a small parallelogram filled with its (shaded) colour. */
	static void draw(Graphics2D g, Face f) {
		int nu = (int) Math.round(f.u1 - f.u0), nv = (int) Math.round(f.v1 - f.v0);
		for (int j = 0; j < nv; j++) {
			for (int i = 0; i < nu; i++) {
				int tx = Math.floorMod((int) f.u0 + i, 16), ty = Math.floorMod((int) f.v0 + j, 16);
				int argb = f.tex.getRGB(tx, ty);
				int alpha = argb >>> 24;
				if (alpha == 0) continue;
				double s0 = (double) i / nu, s1 = (double) (i + 1) / nu, t0 = (double) j / nv, t1 = (double) (j + 1) / nv;
				Polygon p = new Polygon();
				for (double[] st : new double[][] {{s0, t0}, {s1, t0}, {s1, t1}, {s0, t1}}) {
					double[] w = lerp(f.corners, st[0], st[1]);
					int[] sp = project(w);
					p.addPoint(sp[0], sp[1]);
				}
				int r = (int) (((argb >> 16) & 255) * f.light), gr = (int) (((argb >> 8) & 255) * f.light), b = (int) ((argb & 255) * f.light);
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
