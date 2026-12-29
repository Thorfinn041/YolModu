package com.yolmodu;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TorchBlock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Koseler, ayarlar ve yol hesabi. */
public final class Yol {
	public static final List<Block> ORTA = liste("dirt_path", "coarse_dirt");
	public static final List<Block> KENAR = liste("cobblestone", "andesite", "stone_bricks");
	public static final List<Block> SUS = liste("oak_fence", "lantern");
	public static int genislik = 5;
	public static int aralik = 6;

	public static boolean kopru = true;
	public static boolean listeAcik = true;
	// Kopru karari sutun basina bir kez verilir; ayak yapinca degismesin
	private static final Map<Long, Boolean> BOSLUK = new HashMap<>();

	private static final List<BlockPos> KOSELER = new ArrayList<>();
	private static final Map<BlockPos, Block> HEDEF = new LinkedHashMap<>();

	private static List<Block> liste(String... adlar) {
		List<Block> sonuc = new ArrayList<>();
		for (String ad : adlar) sonuc.add(BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:" + ad)));
		return sonuc;
	}

	public static boolean koseEkle(BlockPos pos) {
		if (!KOSELER.isEmpty()) {
			BlockPos son = KOSELER.getLast();
			if (son.equals(pos) || son.distSqr(pos) > 256 * 256) return false;
		}
		KOSELER.add(pos);
		hesapla();
		return true;
	}

	public static void temizle() {
		KOSELER.clear();
		HEDEF.clear();
		BOSLUK.clear();
	}

	public static void stil(int no) {
		String[][][] stiller = {
				{{"dirt_path", "coarse_dirt"}, {"coarse_dirt", "cobblestone", "mossy_cobblestone"}, {"oak_fence", "lantern"}},
				{{"cobblestone", "gravel", "andesite"}, {"stone_bricks", "mossy_stone_bricks"}, {"cobblestone_wall", "lantern"}},
				{{"stone_bricks", "cracked_stone_bricks"}, {"polished_andesite"}, {"stone_brick_wall", "lantern"}}};
		List<List<Block>> hedefListeler = List.of(ORTA, KENAR, SUS);
		for (int i = 0; i < 3; i++) {
			hedefListeler.get(i).clear();
			hedefListeler.get(i).addAll(liste(stiller[no][i]));
		}
		hesapla();
	}

	private static boolean boslukta(int x, int y, int z) {
		long k = BlockPos.asLong(x, y, z);
		Boolean bilinen = BOSLUK.get(k);
		if (bilinen != null) return bilinen;
		var level = Minecraft.getInstance().level;
		BlockPos alt = new BlockPos(x, y - 1, z);
		if (level == null || !level.hasChunkAt(alt)) return false;
		boolean sonuc = level.getBlockState(alt).canBeReplaced();
		BOSLUK.put(k, sonuc);
		return sonuc;
	}

	public static void geriAl() {
		if (!KOSELER.isEmpty()) KOSELER.removeLast();
		hesapla();
	}

	public static int koseSayisi() {
		return KOSELER.size();
	}

	/** Konum -> oraya koyulacak blok. */
	public static Map<BlockPos, Block> hedefler() {
		return HEDEF;
	}

	public static void genislikDegistir(int fark) {
		genislik = Math.clamp(genislik + fark, 1, 15);
		hesapla();
	}

	public static void aralikDegistir(int fark) {
		aralik = Math.clamp(aralik + fark, 2, 20);
		hesapla();
	}

	private static long karistir(long a) {
		a = (a ^ (a >>> 30)) * 0xBF58476D1CE4E5B9L;
		a = (a ^ (a >>> 27)) * 0x94D049BB133111EBL;
		return a ^ (a >>> 31);
	}

	// Rastgele nokta nokta yerine kucuk dogal obekler olusturur
	private static Block sec(List<Block> bloklar, int x, int z) {
		int hx = Math.floorDiv(x, 3), hz = Math.floorDiv(z, 3);
		double enYakin = Double.MAX_VALUE;
		long secilen = 0;
		for (int i = hx - 1; i <= hx + 1; i++) {
			for (int j = hz - 1; j <= hz + 1; j++) {
				long h = karistir(i * 341873128712L + j * 132897987541L);
				double dx = i * 3 + Math.floorMod(h, 3L) - x;
				double dz = j * 3 + Math.floorMod(h >>> 8, 3L) - z;
				if (dx * dx + dz * dz < enYakin) {
					enYakin = dx * dx + dz * dz;
					secilen = h >>> 20;
				}
			}
		}
		return bloklar.get((int) Math.floorMod(secilen, (long) bloklar.size()));
	}

	// Koselerden gecen yumusak egri (Catmull-Rom)
	private static double egri(double a, double b, double c, double d, double t) {
		return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
	}

	private static void hesapla() {
		HEDEF.clear();
		int n = KOSELER.size();
		if (n < 2) return;

		List<double[]> noktalar = new ArrayList<>(); // x, y, z
		for (int i = 0; i < n - 1; i++) {
			BlockPos a = KOSELER.get(Math.max(i - 1, 0)), b = KOSELER.get(i);
			BlockPos c = KOSELER.get(i + 1), d = KOSELER.get(Math.min(i + 2, n - 1));
			int adim = (int) Math.ceil(Math.sqrt(b.distSqr(c)) * 4) + 1;
			for (int s = 0; s <= adim; s++) {
				double t = (double) s / adim;
				noktalar.add(new double[] {
						egri(a.getX(), b.getX(), c.getX(), d.getX(), t),
						b.getY() + (c.getY() - b.getY()) * t,
						egri(a.getZ(), b.getZ(), c.getZ(), d.getZ(), t)});
			}
		}

		// Her sutun icin en yakin egri noktasinin yuksekligi
		Map<Long, int[]> sutunlar = new LinkedHashMap<>();
		Map<Long, Double> mesafeler = new HashMap<>();
		double r = genislik / 2.0;
		for (double[] p : noktalar) {
			for (int x = (int) Math.floor(p[0] - r); x <= Math.ceil(p[0] + r); x++) {
				for (int z = (int) Math.floor(p[2] - r); z <= Math.ceil(p[2] + r); z++) {
					double m = Math.hypot(x - p[0], z - p[2]);
					long k = BlockPos.asLong(x, 0, z);
					if (m <= r && m < mesafeler.getOrDefault(k, Double.MAX_VALUE)) {
						mesafeler.put(k, m);
						sutunlar.put(k, new int[] {x, (int) Math.round(p[1]), z});
					}
				}
			}
		}

		for (int[] s : sutunlar.values()) {
			boolean kenarda = genislik > 2 && (!sutunlar.containsKey(BlockPos.asLong(s[0] + 1, 0, s[2]))
					|| !sutunlar.containsKey(BlockPos.asLong(s[0] - 1, 0, s[2]))
					|| !sutunlar.containsKey(BlockPos.asLong(s[0], 0, s[2] + 1))
					|| !sutunlar.containsKey(BlockPos.asLong(s[0], 0, s[2] - 1)));
			List<Block> palet = kenarda ? KENAR : ORTA;
			if (!palet.isEmpty()) HEDEF.put(new BlockPos(s[0], s[1], s[2]), sec(palet, s[0], s[2]));
			if (kopru && kenarda && boslukta(s[0], s[1], s[2])) {
				HEDEF.put(new BlockPos(s[0], s[1] + 1, s[2]), korkuluk());
				if (Math.floorMod(s[0] + s[2], 5) == 0 && !KENAR.isEmpty()) ayakKoy(s[0], s[1], s[2]);
			}
		}

		// Susler: iki kenara esit aralikla
		double yol = aralik;
		for (int i = 1; i < noktalar.size(); i++) {
			double[] o = noktalar.get(i - 1), p = noktalar.get(i);
			double dx = p[0] - o[0], dz = p[2] - o[2], uz = Math.hypot(dx, dz);
			yol += uz;
			if (yol < aralik || uz == 0) continue;
			yol = 0;
			for (int yon = -1; yon <= 1; yon += 2) {
				for (double u = r; u >= 0; u -= 0.25) {
					int x = (int) Math.round(p[0] - dz / uz * u * yon);
					int z = (int) Math.round(p[2] + dx / uz * u * yon);
					int[] s = sutunlar.get(BlockPos.asLong(x, 0, z));
					if (s != null) {
						susKoy(new BlockPos(s[0], s[1] + 1, s[2]));
						break;
					}
				}
			}
		}
	}

	private static Block korkuluk() {
		for (Block b : SUS) {
			if (!(b instanceof LanternBlock || b instanceof TorchBlock)) return b;
		}
		return liste("oak_fence").getFirst();
	}

	// Kopru ayagi: zemine kadar, en fazla 20 blok
	private static void ayakKoy(int x, int y, int z) {
		var level = Minecraft.getInstance().level;
		List<BlockPos> ayak = new ArrayList<>();
		for (int i = 1; i <= 20; i++) {
			BlockPos p = new BlockPos(x, y - i, z);
			if (!level.getBlockState(p).canBeReplaced() && !level.getBlockState(p).is(KENAR.getFirst())) break;
			ayak.add(p);
		}
		for (BlockPos p : ayak) HEDEF.put(p, KENAR.getFirst());
	}

	// Once direk (cit/duvar), ustune isik (fener/mesale)
	private static void susKoy(BlockPos pos) {
		Block direk = null, isik = null;
		for (Block b : SUS) {
			if (b instanceof LanternBlock || b instanceof TorchBlock) isik = b;
			else direk = b;
		}
		if (direk != null) {
			HEDEF.put(pos, direk);
			pos = pos.above();
		}
		if (isik != null) HEDEF.put(pos, isik);
	}
}
