package dev.eriksonn.aeronautics.neoforge.content.fluids;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tterrag.registrate.builders.FluidBuilder;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
// 1.20.1: net.neoforged.neoforge.client.extensions.common / net.neoforged.neoforge.fluids
// -> net.minecraftforge equivalents.
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.function.Consumer;
import java.util.function.Supplier;

// 1.20.1: Forge FORBIDS the FluidType itself implementing IClientFluidTypeExtensions
// ("Don't extend IFluidTypeRenderProperties in your fluid type, use an anonymous class instead."
// thrown from FluidType#initClient) — the extensions are supplied as an anonymous delegate below.
public abstract class AeroFluidType extends FluidType {
	private Vector3f fogColor;
	private Supplier<Float> fogDistance;
	private final ResourceLocation stillTexture;
	private final ResourceLocation flowingTexture;

	public AeroFluidType(Properties properties, ResourceLocation stillTexture, ResourceLocation flowingTexture) {
		super(properties);
		this.stillTexture = stillTexture;
		this.flowingTexture = flowingTexture;
	}

	// 1.20.1: NeoForge's RegisterClientExtensionsEvent does not exist on Forge — the client
	// extensions are wired through FluidType#initializeClient with an anonymous delegate
	// (Forge rejects the FluidType instance itself being the extensions object).
	@Override
	public void initializeClient(final Consumer<IClientFluidTypeExtensions> consumer) {
		consumer.accept(new IClientFluidTypeExtensions() {
			@Override
			public @NotNull ResourceLocation getStillTexture() {
				return AeroFluidType.this.getStillTexture();
			}

			@Override
			public @NotNull ResourceLocation getFlowingTexture() {
				return AeroFluidType.this.getFlowingTexture();
			}

			@Override
			public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
				return AeroFluidType.this.modifyFogColor(camera, partialTick, level, renderDistance, darkenWorldAmount, fluidFogColor);
			}

			@Override
			public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {
				AeroFluidType.this.modifyFogRender(camera, mode, renderDistance, partialTick, nearDistance, farDistance, shape);
			}
		});
	}

	public static FluidBuilder.FluidTypeFactory create(int fogColor, Supplier<Float> fogDistance, Factory factory) {
		return (p, s, f) -> {
			AeroFluidType fluidType = factory.create(p, s, f);
			fluidType.fogColor = new Color(fogColor, false).asVectorF();
			fluidType.fogDistance = fogDistance;
			return fluidType;
		};
	}

	public interface Factory {
		AeroFluidType create(Properties properties, ResourceLocation stillTexture, ResourceLocation flowingTexture);
	}

	// 1.20.1: no longer @Override — these back the anonymous IClientFluidTypeExtensions above
	// (subclasses like LevititeBlendFluidType may still override them).
	public @NotNull ResourceLocation getStillTexture() {
		return this.stillTexture;
	}

	public @NotNull ResourceLocation getFlowingTexture() {
		return this.flowingTexture;
	}

	public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
		Vector3f customFogColor = this.getCustomFogColor();
		return customFogColor == null ? fluidFogColor : customFogColor;
	}

	public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {
		// (interface default was a no-op)
		float modifier = this.getFogDistanceModifier();
		float baseWaterFog = 96.0f;
		if(modifier != 1.0f) {
			RenderSystem.setShaderFogShape(FogShape.CYLINDER);
			RenderSystem.setShaderFogStart(-8);
			RenderSystem.setShaderFogEnd(baseWaterFog * modifier);
		}
	}

	public Vector3f getCustomFogColor() {
		return this.fogColor;
	}

	public float getFogDistanceModifier() {
		return this.fogDistance.get();
	}
}
