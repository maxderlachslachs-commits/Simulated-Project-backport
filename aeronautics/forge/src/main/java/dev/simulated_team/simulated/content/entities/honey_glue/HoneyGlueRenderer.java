package dev.simulated_team.simulated.content.entities.honey_glue;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HoneyGlueRenderer extends EntityRenderer<HoneyGlueEntity> {

	public HoneyGlueRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(final HoneyGlueEntity entity) {
		return new ResourceLocation("minecraft", "missingno"); // 1.20.1: ResourceLocation.parse is 1.21+; never rendered (shouldRender=false)
	}

	@Override
	public boolean shouldRender(final HoneyGlueEntity entity, final Frustum frustum, final double x, final double y, final double z) {
		return false;
	}

}
