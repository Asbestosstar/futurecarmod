package com.asbestosstar.futurecar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BoatFutureCarRenderer extends EntityRenderer<FutureCarEntity> {

    private static final Boat.Type DEFAULT_BOAT_TYPE = Boat.Type.OAK;
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/boat/" + DEFAULT_BOAT_TYPE.getName() + ".png");

    private final BoatModel model;

    public BoatFutureCarRenderer(Context context) {
        super(context);
        this.shadowRadius = 0.8F;

        // Load vanilla boat model for OAK (or your chosen type)
        var modelPart = context.bakeLayer(ModelLayers.createBoatModelName(DEFAULT_BOAT_TYPE));
        this.model = new BoatModel(modelPart);
    }

    @Override
    public void render(FutureCarEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        VertexConsumer vertexConsumer = bufferSource.getBuffer(this.model.renderType(TEXTURE));
        this.model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(FutureCarEntity entity) {
        return TEXTURE;
    }
}