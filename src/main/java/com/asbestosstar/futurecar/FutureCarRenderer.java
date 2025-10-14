package com.asbestosstar.futurecar;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class FutureCarRenderer extends EntityRenderer<FutureCarEntity> {

	FutureCarModel model;

	protected FutureCarRenderer(Context p_174008_) {
		super(p_174008_);

		model = new FutureCarModel(FutureCarModel.createBodyLayer().bakeRoot());

		// TODO Auto-generated constructor stub
	}

	@Override
	public ResourceLocation getTextureLocation(FutureCarEntity p_115812_) {
		// TODO Auto-generated method stub

		return new ResourceLocation("futurecar:textures/entity/fut.png");

	}

	@Nullable
	protected RenderType getRenderType(FutureCarEntity p_115322_) {
		ResourceLocation resourcelocation = this.getTextureLocation(p_115322_);
		return this.model.renderType(resourcelocation);
	}

	@Override
	public void render(FutureCarEntity p_115308_, float p_115309_, float p_115310_, PoseStack p_115311_,
			MultiBufferSource p_115312_, int p_115313_) {
		this.model.prepareMobModel(p_115308_, 0, 0, p_115310_);
		// this.model.setupAnim(p_115308_, f5, f8, f7, f2, f6);
		Minecraft minecraft = Minecraft.getInstance();
		RenderType rendertype = this.getRenderType(p_115308_);
		if (rendertype != null) {
			VertexConsumer vertexconsumer = p_115312_.getBuffer(rendertype);
			this.model.renderToBuffer(p_115311_, vertexconsumer, p_115313_, 0, 1.0F, 1.0F, 1.0F, true ? 0.15F : 1.0F);
		}

	}

}
