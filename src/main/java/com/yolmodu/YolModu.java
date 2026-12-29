package com.yolmodu;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

		LevelRenderEvents.COLLECT_SUBMITS.register(YolModu::hayaletCiz);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("yolmodu", "liste"), (g, delta) -> listeCiz(g));
		LevelRenderEvents.BEFORE_GIZMOS.register(context -> ciz());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Yol.temizle());
	}

	// Eksik bloklari kucuk, gercek dokulu modeller olarak cizer
	private static void hayaletCiz(LevelRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) return;
		BlockPos oyuncu = client.player.blockPosition();
		Vec3 kamera = context.levelState().cameraRenderState.pos;
		PoseStack poz = context.poseStack();
		int[] renkler = {-1, -1, -1, -1};

		for (var giris : Yol.hedefler().entrySet()) {
			BlockPos pos = giris.getKey();
			if (pos.distSqr(oyuncu) > 48 * 48 || !client.level.getBlockState(pos).canBeReplaced()) continue;
			BlockState hedef = giris.getValue().defaultBlockState();
			List<BlockStateModelPart> parcalar = new ArrayList<>();
			client.getModelManager().getBlockStateModelSet().get(hedef).collectParts(RandomSource.create(pos.asLong()), parcalar);

			poz.pushPose();
			poz.translate(pos.getX() - kamera.x + 0.2, pos.getY() - kamera.y + 0.2, pos.getZ() - kamera.z + 0.2);
			poz.scale(0.6f, 0.6f, 0.6f);
			context.submitNodeCollector().submitBlockModel(poz, layer -> RenderTypes.translucentMovingBlock(), true,
					parcalar, null, renkler, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			poz.popPose();
		}
	}

	// Sol ustte kalan blok sayilari: yesil = envanterde yeterli
	private static void listeCiz(GuiGraphicsExtractor g) {
		Minecraft client = Minecraft.getInstance();
		if (!Yol.listeAcik || client.level == null || client.player == null) return;
		Map<Block, Integer> kalan = new LinkedHashMap<>();
		Yol.hedefler().forEach((pos, blok) -> {
			if (!client.level.getBlockState(pos).is(blok)) kalan.merge(blok, 1, Integer::sum);
		});

		int y = 4;
		for (var giris : kalan.entrySet()) {
			var esya = giris.getKey().asItem();
			int elde = 0;
			var envanter = client.player.getInventory();
			for (int i = 0; i < envanter.getContainerSize(); i++) {
				if (envanter.getItem(i).is(esya)) elde += envanter.getItem(i).getCount();
			}
			g.item(new ItemStack(esya), 4, y);
			g.text(client.font, "x" + giris.getValue(), 24, y + 4, elde >= giris.getValue() ? 0xFF55FF55 : 0xFFFFFFFF, true);
			y += 18;
		}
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

			if (simdiki.canBeReplaced()) continue; // bos yerler dokulu cizilir
			Gizmos.cuboid(new AABB(pos).deflate(-0.005),
					GizmoStyle.strokeAndFill(0xFFFF3030, 2.0f, 0x50FF0000));
		}
	}
}
