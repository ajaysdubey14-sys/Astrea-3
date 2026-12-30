package com.astrea.coremod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IRenderHandler;
import org.lwjgl.opengl.GL11;

import java.awt.image.BufferedImage;
import java.util.Random;

/** Procedural spiral-galaxy sky. It draws only inside the sky-render pass. */
public final class GalaxySkyRenderer extends IRenderHandler {
    private static final int WIDTH = 1024;
    private static final int HEIGHT = 512;
    private ResourceLocation texture;

    @Override
    public void render(float partialTicks, WorldClient world, Minecraft mc) {
        if (texture == null) texture = createTexture(mc.getTextureManager());

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(texture);

        // Equirectangular texture mapped onto the inside of a sky sphere.
        final int slices = 96;
        final int stacks = 48;
        final double radius = 100.0D;
        for (int y = 0; y < stacks; y++) {
            double lat0 = -Math.PI / 2.0D + Math.PI * y / stacks;
            double lat1 = -Math.PI / 2.0D + Math.PI * (y + 1) / stacks;
            GL11.glBegin(GL11.GL_QUAD_STRIP);
            for (int x = 0; x <= slices; x++) {
                double lon = 2.0D * Math.PI * x / slices;
                vertex(lon, lat0, radius, (double) x / slices, 1.0D - (double) y / stacks);
                vertex(lon, lat1, radius, (double) x / slices, 1.0D - (double) (y + 1) / stacks);
            }
            GL11.glEnd();
        }

        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static void vertex(double lon, double lat, double radius, double u, double v) {
        double cosLat = Math.cos(lat);
        GL11.glTexCoord2d(u, v);
        GL11.glVertex3d(radius * cosLat * Math.cos(lon),
                radius * Math.sin(lat), radius * cosLat * Math.sin(lon));
    }

    private ResourceLocation createTexture(TextureManager manager) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(0xA57EA);
        double[][] arms = new double[3][2];
        for (int a = 0; a < arms.length; a++) {
            arms[a][0] = a * Math.PI * 2.0D / 3.0D;
            arms[a][1] = 0.0D;
        }

        for (int y = 0; y < HEIGHT; y++) {
            double ny = (y - HEIGHT * 0.27D) / (HEIGHT * 0.5D);
            for (int x = 0; x < WIDTH; x++) {
                double nx = (x - WIDTH * 0.5D) / (WIDTH * 0.5D);
                double r = Math.sqrt(nx * nx * 1.55D + ny * ny * 0.72D);
                double angle = Math.atan2(ny, nx);
                double glow = 0.0D;
                for (int a = 0; a < 3; a++) {
                    double spiral = arms[a][0] + 4.2D * Math.log(r + 0.08D);
                    double delta = Math.atan2(Math.sin(angle - spiral), Math.cos(angle - spiral));
                    double arm = Math.exp(-(delta * delta) / 0.055D) * Math.exp(-r * 0.9D);
                    glow += arm;
                }
                double core = Math.exp(-(r * r) / 0.035D);
                double nebula = Math.max(0.0D, Math.sin(nx * 19.0D + Math.sin(ny * 13.0D))
                        * Math.cos(ny * 17.0D - nx * 5.0D)) * Math.exp(-r * 0.8D);
                double noise = random.nextDouble();
                int red = clamp(3 + glow * 63 + core * 240 + nebula * 31 + noise * 5);
                int green = clamp(5 + glow * 35 + core * 178 + nebula * 19 + noise * 7);
                int blue = clamp(18 + glow * 115 + core * 255 + nebula * 75 + noise * 15);
                if (noise > 0.9975D) {
                    red = 180 + random.nextInt(76);
                    green = 180 + random.nextInt(76);
                    blue = 220 + random.nextInt(36);
                }
                image.setRGB(x, y, (red << 16) | (green << 8) | blue);
            }
        }
        DynamicTexture dynamic = new DynamicTexture(image);
        ResourceLocation location = manager.getDynamicTextureLocation("astrea_galaxy_night", dynamic);
        return location;
    }

    private static int clamp(double value) {
        return (int) Math.max(0.0D, Math.min(255.0D, value));
    }
}
