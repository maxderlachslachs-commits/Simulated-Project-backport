package dev.simulated_team.simulated.registrate.simulated_tab;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.simulated_team.simulated.client.sections.SimulatedSection;
import dev.simulated_team.simulated.index.SimResourceManagers;
import dev.simulated_team.simulated.mixin.accessor.CreativeModeInventoryScreenAccessor;
import dev.simulated_team.simulated.registrate.SimulatedRegistrate;
import foundry.veil.api.client.color.Color;
import foundry.veil.api.client.color.Colorc;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class SimulatedCreativeTab {
	public static int CURRENT_ROW = 0;
	public static final Object2IntOpenHashMap<ResourceLocation> SECTION_Y_VALUES = new Object2IntOpenHashMap<>();

	public static void renderBanners(final CreativeModeInventoryScreen screen, final GuiGraphics graphics, int mouseX, int mouseY) {
		final PoseStack ps = graphics.pose();
		ps.pushPose();

		RenderSystem.enableDepthTest();
		RenderSystem.setShaderColor(1, 1, 1, 1);
		int left = ((CreativeModeInventoryScreenAccessor) screen).getLeftPos() + 8;
		int top = ((CreativeModeInventoryScreenAccessor) screen).getTopPos() + 17;
		ps.translate(left, top, 0);

		final List<SimulatedSection> sections = SimResourceManagers.SIMULATED_SECTION.sortedEntries();

		for (final SimulatedSection section : sections) {
			ResourceLocation id = SimResourceManagers.SIMULATED_SECTION.getId(section);
			int yValue = SECTION_Y_VALUES.getInt(id);
			final int sectionRow = (yValue - CURRENT_ROW);
			if(sectionRow < 0 || sectionRow > 4) continue;

			Font font = Minecraft.getInstance().font;
			int x = 0;
			int y = sectionRow * 18;
			int w = 162;
			int h = 18;

			ResourceLocation bannerTexture = section.sprite();

			final boolean isHovering =
					mouseX >= left + x &&
					mouseX <= left + x + w &&
					mouseY >= top + y &&
					mouseY <= top + y + h;

			// 1.20.1: no gui-sprite atlas (blitSprite is 1.20.2+); resolve the sprite id to its
			// standalone texture path and blit the current animation frame with the REAL texture
			// dimensions — the old blit passed 162x18 as the full size, squashing the whole
			// animation strip into one row (the corrupted-banner bug).
			final ResourceLocation bannerLocation = bannerTexture.withPath("textures/gui/sprites/" + bannerTexture.getPath() + ".png");
			final BannerAnim anim = bannerAnim(bannerLocation);
			final int frames = Math.max(1, anim.texHeight() / anim.frameHeight());
			final boolean playing = !section.animateOnHover() || isHovering;
			final int frame = frames > 1 ? advanceFrame(bannerLocation, frames, anim.frameTime(), playing) : 0;
			graphics.blit(bannerLocation, x, y, 0.0f, frame * anim.frameHeight(), w, h, anim.texWidth(), anim.texHeight());

			Component text = section.title().text();
			int textWidth = font.width(text);

			Colorc background = section.title().background();
			graphics.fill(x + 2, y + 2, x + textWidth + 8, y + h - 2, background.argb());

			Colorc light = section.title().color();
			Colorc dark = section.title().secondaryColor()
					.orElse(light.darken(0.2f, new Color()));
			drawAuraText(graphics, text, dark.argb(), light.argb(), x + 5, y + 5);
		}
		ps.popPose();
		RenderSystem.disableDepthTest();
	}

	public static void drawAuraText(GuiGraphics graphics, Component text, int color1, int color2, int x, int y) {
		Font font = Minecraft.getInstance().font;
		Window window = Minecraft.getInstance().getWindow();
		float scale = (float) window.getGuiScale();

		graphics.drawString(font, text, x, y, color1, true);

		PoseStack ps = graphics.pose();
		ps.pushPose();
		ps.translate(0, 0, 1);
		Matrix4f pose = new Matrix4f(ps.last().pose()); // 1.20.1: PoseStack.Pose has no copy()
		Vector3f position = pose.transformPosition(new Vector3f(x, y, 0));
		Vector3f corner = pose.transformPosition(new Vector3f(x + font.width(text), y + font.lineHeight / 1.8f, 0));

		position.mul(scale);
		corner.mul(scale);
		int height = (int) (corner.y - position.y);
		int width = (int) (corner.x - position.x);
		RenderSystem.enableScissor(
                (int) position.x,
				window.getHeight() - (int) position.y - height,
				width,
				height
		);

		graphics.drawString(font, text, x, y, color2, false);

		RenderSystem.disableScissor();

		ps.popPose();

	}

	public static void processItems(final Consumer<ItemStack> displayItems, final Consumer<ItemStack> searchItems) {
		final Map<SimulatedSection, List<ItemStack>> sectionMap = new HashMap<>();

		for (final Supplier<Item> entry : SimulatedRegistrate.TAB_ITEMS) {
			final Item item = entry.get();
			final ItemStack stack = item.getDefaultInstance();

			final ResourceLocation sectionId = SimulatedRegistrate.sectionOf(item);
			if(sectionId == null)
				continue;

			final SimulatedSection section = SimResourceManagers.SIMULATED_SECTION.get(sectionId);
			sectionMap.computeIfAbsent(section, (s) -> new LinkedList<>()).add(stack);
		}

		for (int i = 0; i < 9; i++) {
			displayItems.accept(ItemStack.EMPTY);
		}

		int y = 0;
		final List<SimulatedSection> sectionKeys = sectionMap.keySet().stream().sorted().toList();
		for (final SimulatedSection key : sectionKeys) {

			int itemCount = 0;
			final List<ItemStack> sectionItems = sectionMap.get(key);
			for (ItemStack item : sectionItems) {
				item = CreativeTabItemTransforms.applyTransform(item);

				if(CreativeTabItemTransforms.VisibilityType.SEARCH_ONLY.has(item.getItem())) {
					searchItems.accept(item);
				} else if(!CreativeTabItemTransforms.VisibilityType.INVISIBLE.has(item.getItem())) {
					displayItems.accept(item);
					searchItems.accept(item);
					itemCount++;
				}
			}

			ResourceLocation id = SimResourceManagers.SIMULATED_SECTION.getId(key);
			SECTION_Y_VALUES.put(id, y);
			final int rowCount = (int) Math.ceil(itemCount / 9.0f);
			y += rowCount + 1;

			if(key != null && key.equals(sectionKeys.get(sectionKeys.size() - 1))) {
				break;
			}

			int padding = 9 - itemCount % 9;
			if(padding < 9) {
				padding += 9;
			}
			for (int i = 0; i < padding; i++) {
				displayItems.accept(ItemStack.EMPTY);
			}
		}
	}

	// 1.20.1: there is no gui-sprite atlas (Minecraft#getGuiSprites / SpriteContents.Ticker lookup
	// is 1.20.2+), so the banner animation strips are driven manually: texture size + frame height
	// + frametime come from the PNG and its .mcmeta, and the frame index advances on wall-clock
	// ticks (50 ms) only while "playing" (mirrors upstream's ticker freeze on animate-on-hover).
	private record BannerAnim(int texWidth, int texHeight, int frameHeight, int frameTime) {}

	private static final Map<ResourceLocation, BannerAnim> BANNER_ANIM_INFO = new HashMap<>();
	private static final Object2IntOpenHashMap<ResourceLocation> BANNER_FRAME = new Object2IntOpenHashMap<>();
	private static final Map<ResourceLocation, Long> BANNER_LAST_ADVANCE_MS = new HashMap<>();

	private static BannerAnim bannerAnim(final ResourceLocation textureLocation) {
		return BANNER_ANIM_INFO.computeIfAbsent(textureLocation, loc -> {
			int texWidth = 162;
			int texHeight = 18;
			int frameHeight = 18;
			int frameTime = 6;
			try {
				final Resource resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(loc);
				try (final NativeImage image = NativeImage.read(resource.open())) {
					texWidth = image.getWidth();
					texHeight = image.getHeight();
				}
				frameHeight = texHeight;
				final AnimationMetadataSection meta = resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).orElse(null);
				if (meta != null) {
					frameHeight = meta.calculateFrameSize(texWidth, texHeight).height(); // 1.20.1: no getFrameHeight(int)
					frameTime = meta.getDefaultFrameTime();
				}
			} catch (final Exception e) {
				dev.simulated_team.simulated.Simulated.LOGGER.warn("[SECTIONS] Failed to read banner texture {}: {}", loc, e.toString());
			}
			return new BannerAnim(texWidth, texHeight, Math.max(1, frameHeight), Math.max(1, frameTime));
		});
	}

	private static int advanceFrame(final ResourceLocation loc, final int frames, final int frameTime, final boolean playing) {
		final long now = Util.getMillis();
		final Long last = BANNER_LAST_ADVANCE_MS.get(loc);
		int frame = BANNER_FRAME.getInt(loc);
		if (last == null || !playing) {
			BANNER_LAST_ADVANCE_MS.put(loc, now);
			return frame;
		}
		final long frameDurationMs = frameTime * 50L;
		final long elapsed = now - last;
		if (elapsed >= frameDurationMs) {
			frame = (int) ((frame + elapsed / frameDurationMs) % frames);
			BANNER_FRAME.put(loc, frame);
			BANNER_LAST_ADVANCE_MS.put(loc, now);
		}
		return frame;
	}

}
