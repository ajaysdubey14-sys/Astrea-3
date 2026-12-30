package com.astrea.capes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/** Local-only ASTREA cape rendering. Selection is intentionally client-side. */
public final class CapeRenderer {
    private static int selectedCape;
    private static ResourceLocation marin;
    private static ResourceLocation reze;
    private static final Set<RenderPlayer> INSTALLED = new HashSet<RenderPlayer>();

    private CapeRenderer() {}

    public static void install() {
        Minecraft mc = Minecraft.getMinecraft();
        marin = mc.getTextureManager().getDynamicTextureLocation("astrea_marin_cape",
                new DynamicTexture(createCape(false)));
        reze = mc.getTextureManager().getDynamicTextureLocation("astrea_reze_cape",
                new DynamicTexture(createCape(true)));
        for (RenderPlayer renderer : mc.getRenderManager().getSkinMap().values()) addLayer(renderer);
        MinecraftForge.EVENT_BUS.register(new CapeRenderer());
    }

    public static void setSelectedCape(int cape) {
        selectedCape = cape == 1 || cape == 2 ? cape : 0;
    }

    @SubscribeEvent
    public void onPlayerRender(RenderPlayerEvent.Pre event) {
        addLayer((RenderPlayer) event.renderer);
    }

    private static void addLayer(RenderPlayer renderer) {
        if (renderer == null || INSTALLED.contains(renderer)) return;
        try {
            Class<?> type = renderer.getClass();
            Method method = null;
            while (type != null && method == null) {
                try { method = type.getDeclaredMethod("addLayer", LayerRenderer.class); }
                catch (NoSuchMethodException ignored) { type = type.getSuperclass(); }
            }
            if (method == null) return;
            method.setAccessible(true);
            method.invoke(renderer, new AstreaCapeLayer(renderer));
            INSTALLED.add(renderer);
        } catch (Exception ignored) {
            // Do not interrupt vanilla player rendering if another renderer differs.
        }
    }

    private static BufferedImage createCape(boolean isReze) {
        BufferedImage image = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        int main = isReze ? 0xFF171522 : 0xFFF2A7C8;
        int shade = isReze ? 0xFF30263D : 0xFFD96D9B;
        int trim = isReze ? 0xFFB9A4D0 : 0xFFFFE6F0;
        int accent = isReze ? 0xFF6D9A80 : 0xFFFFD66E;
        fill(image, 1, 1, 10, 16, main);
        fill(image, 12, 1, 10, 16, main);
        fill(image, 1, 1, 1, 16, shade);
        fill(image, 10, 1, 1, 16, shade);
        fill(image, 12, 1, 1, 16, shade);
        fill(image, 21, 1, 1, 16, shade);
        fill(image, 2, 2, 8, 1, trim);
        fill(image, 13, 2, 8, 1, trim);
        fill(image, 2, 15, 8, 1, shade);
        fill(image, 13, 15, 8, 1, shade);
        if (isReze) {
            fill(image, 4, 3, 4, 2, 0xFFF4EFF4);
            fill(image, 5, 5, 2, 3, accent);
            fill(image, 3, 9, 6, 1, shade);
            fill(image, 5, 10, 2, 3, trim);
            fill(image, 15, 3, 4, 2, 0xFFF4EFF4);
            fill(image, 16, 5, 2, 3, accent);
            fill(image, 14, 9, 6, 1, shade);
            fill(image, 16, 10, 2, 3, trim);
        } else {
            fill(image, 3, 4, 3, 2, trim);
            fill(image, 6, 4, 3, 2, trim);
            fill(image, 5, 5, 2, 3, accent);
            fill(image, 3, 9, 2, 2, 0xFFFFDCE8);
            fill(image, 7, 9, 2, 2, 0xFFFFDCE8);
            fill(image, 5, 11, 2, 2, accent);
            fill(image, 14, 4, 3, 2, trim);
            fill(image, 17, 4, 3, 2, trim);
            fill(image, 16, 5, 2, 3, accent);
            fill(image, 14, 9, 2, 2, 0xFFFFDCE8);
            fill(image, 18, 9, 2, 2, 0xFFFFDCE8);
            fill(image, 16, 11, 2, 2, accent);
        }
        return image;
    }

    private static void fill(BufferedImage image, int x, int y, int w, int h, int color) {
        for (int px = x; px < x + w; px++)
            for (int py = y; py < y + h; py++) image.setRGB(px, py, color);
    }

    private static final class AstreaCapeLayer implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer renderer;
        private AstreaCapeLayer(RenderPlayer renderer) { this.renderer = renderer; }

        @Override
        public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                                  float partialTicks, float ageInTicks, float netHeadYaw,
                                  float headPitch, float scale) {
            Minecraft mc = Minecraft.getMinecraft();
            if (selectedCape == 0 || player != mc.thePlayer || player.isInvisible()) return;
            ResourceLocation texture = selectedCape == 1 ? marin : reze;
            if (texture == null) return;
            GlStateManager.color(1F, 1F, 1F, 1F);
            renderer.bindTexture(texture);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0F, 0F, 0.125F);
            float yaw = player.prevRenderYawOffset
                    + (player.renderYawOffset - player.prevRenderYawOffset) * partialTicks;
            double sin = MathHelper.sin(yaw * 0.017453292F);
            double cos = -MathHelper.cos(yaw * 0.017453292F);
            float swing = MathHelper.clamp_float((float)player.motionY * 10F, -6F, 32F);
            float forward = (float)(player.motionX * sin + player.motionZ * cos) * 100F;
            float sideways = (float)(player.motionX * -MathHelper.cos(yaw * 0.017453292F)
                    - player.motionZ * MathHelper.sin(yaw * 0.017453292F)) * 100F;
            swing += MathHelper.sin((player.ticksExisted + partialTicks) * 0.06F) * 1.5F;
            if (forward < 0F) forward = 0F;
            forward = Math.min(150F, forward);
            if (player.isSneaking()) swing += 25F;
            GlStateManager.rotate(6F + forward / 2F + swing, 1F, 0F, 0F);
            GlStateManager.rotate(sideways / 2F, 0F, 0F, 1F);
            GlStateManager.rotate(-sideways / 2F, 0F, 1F, 0F);
            GlStateManager.rotate(180F, 0F, 1F, 0F);
            ((ModelPlayer)renderer.getMainModel()).renderCape(0.0625F);
            GlStateManager.popMatrix();
            GlStateManager.color(1F, 1F, 1F, 1F);
        }

        @Override
        public boolean shouldCombineTextures() { return false; }
    }
}
