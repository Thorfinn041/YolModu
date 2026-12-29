package com.yolmodu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;

import java.util.ArrayList;
import java.util.List;

public class YolEkrani extends Screen {
	private static final int SUTUN = 9, SATIR = 5, KARE = 22;
	private static int sayfa = 0;
	private final List<Block> tumBloklar = new ArrayList<>();

	public YolEkrani() {
		super(Component.literal("Yol Ayarları"));
		for (Block b : BuiltInRegistries.BLOCK) {
			if (b.asItem() == Items.AIR) continue;
			boolean tamBlok = b.defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (tamBlok || b instanceof SlabBlock || b == Blocks.DIRT_PATH) tumBloklar.add(b);
		}
	}

	private int solX() { return width / 2 - SUTUN * KARE / 2; }
	private int ustY() { return height / 2 - 50; }

	@Override
	protected void init() {
		int cx = width / 2, ust = ustY();
		dugme("-", cx - 70, ust - 34, 20, () -> Yol.genislikDegistir(-1));
		dugme("+", cx + 50, ust - 34, 20, () -> Yol.genislikDegistir(1));
		int alt = ust + SATIR * KARE + 6;
		dugme("<", solX(), alt, 20, () -> sayfaDegistir(-1));
		dugme(">", solX() + SUTUN * KARE - 20, alt, 20, () -> sayfaDegistir(1));
		dugme("Yolu sil", cx - 40, alt, 80, Yol::temizle);
	}

	private void dugme(String yazi, int x, int y, int w, Runnable is) {
		addRenderableWidget(Button.builder(Component.literal(yazi), d -> is.run()).bounds(x, y, w, 20).build());
	}

	private void sayfaDegistir(int fark) {
		int toplam = (tumBloklar.size() + SUTUN * SATIR - 1) / (SUTUN * SATIR);
		sayfa = Math.floorMod(sayfa + fark, toplam);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		int ust = ustY();
		g.centeredText(font, "Genişlik: " + Yol.genislik, width / 2, ust - 28, 0xFFFFFFFF);

		// Secili bloklar (ustte)
		int bas = width / 2 - Yol.BLOKLAR.size() * 18 / 2;
		for (int i = 0; i < Yol.BLOKLAR.size(); i++)
			g.item(new ItemStack(Yol.BLOKLAR.get(i).asItem()), bas + i * 18, ust - 56);

		for (int i = 0; i < SUTUN * SATIR; i++) {
			int no = sayfa * SUTUN * SATIR + i;
			if (no >= tumBloklar.size()) break;
			Block b = tumBloklar.get(no);
			int x = solX() + i % SUTUN * KARE, y = ust + i / SUTUN * KARE;
			boolean uzerinde = mouseX >= x && mouseX < x + KARE && mouseY >= y && mouseY < y + KARE;
			int arka = Yol.BLOKLAR.contains(b) ? 0xFF2ECC40 : uzerinde ? 0x80FFFFFF : 0x60000000;
			g.fill(x + 1, y + 1, x + KARE - 1, y + KARE - 1, arka);
			g.item(new ItemStack(b.asItem()), x + 3, y + 3);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double rx = event.x() - solX(), ry = event.y() - ustY();
		if (rx >= 0 && ry >= 0 && rx < SUTUN * KARE && ry < SATIR * KARE) {
			int no = sayfa * SUTUN * SATIR + (int) (ry / KARE) * SUTUN + (int) (rx / KARE);
			if (no < tumBloklar.size()) {
				Block b = tumBloklar.get(no);
				if (Yol.BLOKLAR.contains(b)) {
					if (Yol.BLOKLAR.size() > 1) Yol.BLOKLAR.remove(b);
				} else if (Yol.BLOKLAR.size() < 9) {
					Yol.BLOKLAR.add(b);
				}
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		sayfaDegistir(sy > 0 ? -1 : 1);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
