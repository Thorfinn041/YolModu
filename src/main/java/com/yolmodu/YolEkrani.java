package com.yolmodu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.*;

import java.util.ArrayList;
import java.util.List;

public class YolEkrani extends Screen {
	private static final int SUTUN = 9, SATIR = 4, KARE = 22;
	private static final String[] SEKMELER = {"Orta", "Kenar", "Süs"};
	private static int sekme = 0, sayfa = 0;
	private final List<Block> tumBloklar = new ArrayList<>();

	public YolEkrani() {
		super(Component.literal("Yol Ayarları"));
	}

	private int solX() { return width / 2 - SUTUN * KARE / 2; }
	private int ustY() { return height / 2 - 10; }
	private List<Block> secili() { return sekme == 0 ? Yol.ORTA : sekme == 1 ? Yol.KENAR : Yol.SUS; }

	@Override
	protected void init() {
		tumBloklar.clear();
		for (Block b : BuiltInRegistries.BLOCK) {
			if (b.asItem() == Items.AIR) continue;
			boolean uygun = sekme == 2
					? b instanceof FenceBlock || b instanceof WallBlock || b instanceof LanternBlock || b instanceof TorchBlock
					: b.defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
							|| b instanceof SlabBlock || b instanceof DirtPathBlock;
			if (uygun) tumBloklar.add(b);
		}

		int cx = width / 2, ust = ustY();
		for (int i = 0; i < 3; i++) {
			int no = i;
			dugme((sekme == i ? "> " : "") + SEKMELER[i], cx - 96 + i * 65, ust - 46, 62, () -> {
				sekme = no;
				sayfa = 0;
				rebuildWidgets();
			});
		}
		String[] stiller = {"Köy", "Orta Çağ", "Taş"};
		for (int i = 0; i < 3; i++) {
			int no = i;
			dugme(stiller[i], cx - 96 + i * 65, ust - 68, 62, () -> Yol.stil(no));
		}
		int sag = solX() + SUTUN * KARE + 4;
		dugme("Köprü", sag, ust, 54, () -> {
			Yol.kopru = !Yol.kopru;
			Yol.genislikDegistir(0);
		});
		dugme("Liste", sag, ust + 22, 54, () -> Yol.listeAcik = !Yol.listeAcik);
		dugme("-", cx - 100, ust - 24, 20, () -> Yol.genislikDegistir(-2));
		dugme("+", cx - 20, ust - 24, 20, () -> Yol.genislikDegistir(2));
		dugme("-", cx + 4, ust - 24, 20, () -> Yol.aralikDegistir(-1));
		dugme("+", cx + 84, ust - 24, 20, () -> Yol.aralikDegistir(1));
		int alt = ust + SATIR * KARE + 4;
		dugme("<", solX(), alt, 20, () -> sayfaDegistir(-1));
		dugme(">", solX() + SUTUN * KARE - 20, alt, 20, () -> sayfaDegistir(1));
		dugme("Geri al", cx - 72, alt, 70, Yol::geriAl);
		dugme("Yolu sil", cx + 2, alt, 70, Yol::temizle);
	}

	private void dugme(String yazi, int x, int y, int w, Runnable is) {
		addRenderableWidget(Button.builder(Component.literal(yazi), d -> is.run()).bounds(x, y, w, 20).build());
	}

	private void sayfaDegistir(int fark) {
		int toplam = Math.max(1, (tumBloklar.size() + SUTUN * SATIR - 1) / (SUTUN * SATIR));
		sayfa = Math.floorMod(sayfa + fark, toplam);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		int ust = ustY(), cx = width / 2;
		g.text(font, "Köprü: " + (Yol.kopru ? "açık" : "kapalı"), solX() + SUTUN * KARE + 4, ust + 48, 0xFFFFFFFF, true);
		g.centeredText(font, "En: " + Yol.genislik, cx - 50, ust - 18, 0xFFFFFFFF);
		g.centeredText(font, "Ara: " + Yol.aralik, cx + 54, ust - 18, 0xFFFFFFFF);

		List<Block> secilenler = secili();
		int bas = cx - secilenler.size() * 18 / 2;
		for (int i = 0; i < secilenler.size(); i++)
			g.item(new ItemStack(secilenler.get(i).asItem()), bas + i * 18, ust - 86);

		for (int i = 0; i < SUTUN * SATIR; i++) {
			int no = sayfa * SUTUN * SATIR + i;
			if (no >= tumBloklar.size()) break;
			Block b = tumBloklar.get(no);
			int x = solX() + i % SUTUN * KARE, y = ust + i / SUTUN * KARE;
			boolean uzerinde = mouseX >= x && mouseX < x + KARE && mouseY >= y && mouseY < y + KARE;
			int arka = secilenler.contains(b) ? 0xFF2ECC40 : uzerinde ? 0x80FFFFFF : 0x60000000;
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
				List<Block> secilenler = secili();
				if (!secilenler.remove(b) && secilenler.size() < 9) secilenler.add(b);
				Yol.genislikDegistir(0); // yolu yeniden hesapla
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
