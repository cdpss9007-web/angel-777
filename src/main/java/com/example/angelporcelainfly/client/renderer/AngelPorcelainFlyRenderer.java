package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.client.model.AngelPorcelainFlyModel;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public class AngelPorcelainFlyRenderer extends MobRenderer<AngelPorcelainFlyEntity, AngelPorcelainFlyModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "textures/entity/angel_porcelain_fly.png");

    // 柔邊羽化光束貼圖（避免光影包下出現硬邊多邊形與陰影偽影）
    private static final ResourceLocation HALO_RAY_TEX =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "textures/entity/angel_halo_ray.png");

    private static final int RAY_COUNT = 64;

    public AngelPorcelainFlyRenderer(EntityRendererProvider.Context context) {
        super(context, new AngelPorcelainFlyModel(context.bakeLayer(AngelPorcelainFlyModel.LAYER_LOCATION)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(AngelPorcelainFlyEntity entity) {
        return TEXTURE;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(AngelPorcelainFlyEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = this.getTextureLocation(entity);
        if (translucent) {
            return RenderType.itemEntityTranslucentCull(texture);
        } else if (bodyVisible) {
            return RenderType.entityCutoutNoCull(texture);
        } else {
            return glowing ? RenderType.outline(texture) : null;
        }
    }

    @Override
    public void render(AngelPorcelainFlyEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        if (!entity.isInvisible() && !entity.isStatueMode()) {
            renderBackPlatinumGoldHalo(entity, partialTicks, poseStack, buffer);
        }
    }

    /**
     * 在天使背後（+Z 方向，位於雙翼後方）渲染 64 道細緻白金光輪。
     * 使用 entityTranslucentEmissive 搭配柔邊光束貼圖，確保在光影包（Iris/Oculus）下自然自發光且不吃陰影貼圖。
     */
    private void renderBackPlatinumGoldHalo(AngelPorcelainFlyEntity entity, float partialTicks,
                                            PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float tilt = entity.getFlightTilt(partialTicks);
        float time = entity.tickCount + partialTicks;

        // 與 MobRenderer 相同的朝向旋轉；此空間中 -Z 為前方、+Z 為背後
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));

        // 定位於上背部與雙翼後方（wing 根部在 Z=+0.13F，擺動最遠約 +0.34F，故設在 +0.42F 完全不穿模）
        float hoverOffset = Mth.sin(time * 0.14F) * 0.028F;
        poseStack.translate(0.0F, 0.96F - hoverOffset, 0.42F);

        // 隨身體前傾同步微傾（-tilt 使光輪頂部朝前方傾斜，與背部保持平行）
        poseStack.mulPose(Axis.XP.rotation(-tilt));

        float pulse = 0.90F + Mth.sin(time * 0.14F) * 0.10F;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_RAY_TEX));

        float stepDeg = 360.0F / RAY_COUNT; // 5.625 度/道

        for (int i = 0; i < RAY_COUNT; i++) {
            poseStack.pushPose();
            float rayAngle = i * stepDeg + time * 0.85F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(rayAngle));

            // 三層長短交錯韻律（主光束 / 次光束 / 細微光絲），讓 64 道光芒層次分明不糊成一團
            float baseLen;
            float tipWidth;
            int coreAlpha;
            if (i % 4 == 0) {
                baseLen = 0.96F;
                tipWidth = 0.044F;
                coreAlpha = 120;
            } else if (i % 2 == 0) {
                baseLen = 0.76F;
                tipWidth = 0.034F;
                coreAlpha = 95;
            } else {
                baseLen = 0.58F;
                tipWidth = 0.026F;
                coreAlpha = 72;
            }

            float length = baseLen * pulse;
            float baseWidth = tipWidth * 0.35F;
            // 奇偶道微幅前後錯開 0.002F 避免 Z-fighting 閃爍
            float zOffset = (i % 2 == 0) ? 0.0F : 0.002F;

            Matrix4f mat = poseStack.last().pose();
            addGlowVertex(vc, mat, -baseWidth, 0.04F, zOffset, 0.0F, 0.0F, 255, 252, 238, coreAlpha);
            addGlowVertex(vc, mat,  baseWidth, 0.04F, zOffset, 1.0F, 0.0F, 255, 252, 238, coreAlpha);
            addGlowVertex(vc, mat,  tipWidth,  length, zOffset + 0.02F, 1.0F, 1.0F, 246, 208, 112, 0);
            addGlowVertex(vc, mat, -tipWidth,  length, zOffset + 0.02F, 0.0F, 1.0F, 246, 208, 112, 0);

            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void addGlowVertex(VertexConsumer vc, Matrix4f mat,
                                      float x, float y, float z,
                                      float u, float v,
                                      int r, int g, int b, int a) {
        vc.addVertex(mat, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 0.0F, 1.0F);
    }
}
