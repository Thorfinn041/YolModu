package com.yolmodu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Secilen koseler, genislik, blok turleri ve yol hesabi. */
public final class Yol {
	private static final List<BlockPos> KOSELER = new ArrayList<>();
	public static final List<Block> BLOKLAR = new ArrayList<>(List.of(Blocks.COBBLESTONE));
	private static final Set<BlockPos> HUCRELER = new LinkedHashSet<>();
	public static int genislik = 3;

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
		HUCRELER.clear();
	}

	public static int koseSayisi() {
		return KOSELER.size();
	}

	public static Set<BlockPos> hucreler() {
		return HUCRELER;
	}

	public static void genislikDegistir(int fark) {
		genislik = Math.clamp(genislik + fark, 1, 15);
		hesapla();
	}

	/** Ayni konum hep ayni blogu alir, boylece karisik desen titremez. */
	public static Block blokSec(BlockPos pos) {
		long h = pos.asLong() * 0x9E3779B97F4A7C15L;
		return BLOKLAR.get((int) Math.floorMod(h >>> 32, (long) BLOKLAR.size()));
	}

	private static void hesapla() {
		HUCRELER.clear();
		for (int i = 1; i < KOSELER.size(); i++) {
			BlockPos a = KOSELER.get(i - 1), b = KOSELER.get(i);
			int dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
			int adim = Math.max(Math.abs(dx), Math.abs(dz));
			boolean xAna = Math.abs(dx) >= Math.abs(dz);
			for (int s = 0; s <= adim; s++) {
				double t = adim == 0 ? 0 : (double) s / adim;
				int x = (int) Math.round(a.getX() + dx * t);
				int y = (int) Math.round(a.getY() + (b.getY() - a.getY()) * t);
				int z = (int) Math.round(a.getZ() + dz * t);
				for (int k = -(genislik - 1) / 2; k <= genislik / 2; k++) {
					HUCRELER.add(new BlockPos(xAna ? x : x + k, y, xAna ? z + k : z));
				}
			}
		}
		// Donus noktalarindaki bosluklari kapat
		for (int i = 1; i < KOSELER.size() - 1; i++) {
			BlockPos c = KOSELER.get(i);
			for (int x = -(genislik - 1) / 2; x <= genislik / 2; x++)
				for (int z = -(genislik - 1) / 2; z <= genislik / 2; z++)
					HUCRELER.add(c.offset(x, 0, z));
		}
	}
}
