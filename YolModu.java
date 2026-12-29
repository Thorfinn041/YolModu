package com.yolmodu;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class YolModu implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("yolmodu", "genel"));
		KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.yolmodu.menu",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menu.consumeClick()) client.gui.setScreen(new YolEkrani());
			bakilanBloguYaz(client);
		});

		// Bos elle beyaz yune sag tik: kose ekle. Egilerek: hepsini sil.
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!level.isClientSide() || hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty())
				return InteractionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
			if (!id.equals("minecraft:white_wool")) return InteractionResult.PASS;
			if (player.isShiftKeyDown()) {
				Yol.temizle();
				player.sendOverlayMessage(Component.literal("Yol silindi"));
			} else if (Yol.koseEkle(pos.immutable())) {
				player.sendOverlayMessage(Component.literal("Köşe " + Yol.koseSayisi() + " seçildi"));
			} else {
				player.sendOverlayMessage(Component.literal("Köşe çok uzak veya zaten seçili"));
			}
			return InteractionResult.FAIL;
		});

		LevelRenderEvents.BEFORE_GIZMOS.register(context -> ciz());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Yol.temizle());
	}

	// Baktigin seffaf blogun adini ekranin altina yazar
	private static void bakilanBloguYaz(Minecraft client) {
		if (client.level == null || client.player == null || Yol.hedefler().isEmpty()) return;
		Vec3 goz = client.player.getEyePosition();
		Vec3 bakis = client.player.getViewVector(1.0F);

		for (double uzaklik = 0; uzaklik <= 6; uzaklik += 0.05) {
			BlockPos pos = BlockPos.containing(goz.add(bakis.scale(uzaklik)));
			BlockState simdiki = client.level.getBlockState(pos);
			if (Yol.hedefler().containsKey(pos) && !simdiki.is(Yol.hedefler().get(pos))) {
				client.player.sendOverlayMessage(Component.literal("Koyulacak blok: ").append(Yol.hedefler().get(pos).getName()));
				return;
			}
			if (!simdiki.canBeReplaced()) return; // arkasini gostermesin
		}
	}

	private static void ciz() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) return;
		BlockPos oyuncu = client.player.blockPosition();

		for (var giris : Yol.hedefler().entrySet()) {
			BlockPos pos = giris.getKey();
			if (pos.distSqr(oyuncu) > 48 * 48) continue;
			Block hedef = giris.getValue();
			BlockState simdiki = client.level.getBlockState(pos);
			if (simdiki.is(hedef)) continue; // dogru blok: hayalet kaybolur

			int renk = hedef.defaultMapColor().col;
			boolean yanlis = !simdiki.canBeReplaced();
			int cerceve = yanlis ? 0xFFFF3030 : 0xFF000000 | renk;
			int dolgu = yanlis ? 0x50FF0000 : 0x60000000 | renk;
			Gizmos.cuboid(new AABB(pos).deflate(yanlis ? -0.005 : 0.05),
					GizmoStyle.strokeAndFill(cerceve, 2.0f, dolgu));
		}
	}
}
