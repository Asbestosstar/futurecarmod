package com.asbestosstar.futurecar;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.StandaloneGeometryBakingContext;
import net.minecraftforge.client.model.obj.ObjLoader;
import net.minecraftforge.client.model.obj.ObjModel;
import net.minecraftforge.client.model.obj.ObjModel.ModelSettings;
import net.minecraftforge.client.model.renderable.CompositeRenderable;
import net.minecraftforge.client.model.renderable.CompositeRenderable.Transforms;

public class FutureCarRenderer extends EntityRenderer<FutureCarEntity> {

    public static ObjModel model=  ObjLoader.INSTANCE.loadModel(new ModelSettings(new ResourceLocation("futurecar:models/byg.obj"), true, false, true, true, null));
    public static CompositeRenderable renderable=   model.bakeRenderable(
    		StandaloneGeometryBakingContext.create(Map.of(
                    "#qr", new ResourceLocation("minecraft:block/quartz_block_top")
            ))
    		
    		
    		
    		);
  
	
	
	protected FutureCarRenderer(Context p_174008_) {
		super(p_174008_);
		// TODO Auto-generated constructor stub
	
        System.out.println(model.getRootComponentNames());
        
       
        
        
	
	}

	@Override
	public ResourceLocation getTextureLocation(FutureCarEntity p_115812_) {
		// TODO Auto-generated method stub

return new ResourceLocation("minecraft:block/quartz_block_top");
	
	}

	public void render(FutureCarEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
			MultiBufferSource buffer, int packedLight) {
//		   poseStack.pushPose();
//
//	        // Adjust scale/orientation
//	        poseStack.scale(0.5f, 0.5f, 0.5f);           // shrink if too big
//	        poseStack.mulPose(Axis.YP.rotationDegrees(180)); // face forward correctly

		
		
		
		poseStack.scale(100, 100, 100);

System.out.println("Rendering FutureCar*************************");	
		renderable.render(poseStack, buffer, RenderType::entitySolid, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, partialTick, Transforms.EMPTY);

        //poseStack.popPose();

		
		
	}


	
	
	
	
	
	
	
}


