package com.astrea.coremod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IRenderHandler;
import org.lwjgl.opengl.GL11;

import java.awt.image.BufferedImage;

/**
 * Seamless, softly blended procedural galaxy dome.
 * Image generation happens on a daemon worker; the OpenGL texture is uploaded on the render thread.
 */
public final class GalaxySkyRenderer extends IRenderHandler {
    private static final int WIDTH = 512;
    private static final int HEIGHT = 256;
    private volatile BufferedImage generatedImage;
    private ResourceLocation texture;

    public GalaxySkyRenderer() {
        Thread generator = new Thread(new Runnable() {
            @Override
            public void run() {
                generatedImage = createGalaxyImage();
            }
        }, "ASTREA-Galaxy-Generator");
        generator.setDaemon(true);
        generator.start();
    }

    @Override
    public void render(float partialTicks, WorldClient world, Minecraft mc) {
        if (texture == null) {
            BufferedImage image = generatedImage;
            if (image == null) return;
            texture = mc.getTextureManager().getDynamicTextureLocation(
                    "astrea_galaxy_night", new DynamicTexture(image));
            generatedImage = null;
        }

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

        final int slices = 128;
        final int stacks = 64;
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

    private static BufferedImage createGalaxyImage() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        final double centreLon = Math.PI;
        final double centreLat = 0.22D;
        final double twoPi = Math.PI * 2.0D;

        for (int y = 0; y < HEIGHT; y++) {
            double lat = Math.PI * ((double) y / (HEIGHT - 1) - 0.5D);
            for (int x = 0; x < WIDTH - 1; x++) {
                double lon = twoPi * x / (WIDTH - 1);
                double dx = lon - centreLon;
                while (dx > Math.PI) dx -= twoPi;
                while (dx < -Math.PI) dx += twoPi;
                dx *= Math.cos(centreLat);
                double dy = lat - centreLat;

                double radius = Math.sqrt(dx * dx * 1.15D + dy * dy * 2.15D);
                double angle = Math.atan2(dy * 1.45D, dx);
                double armGlow = 0.0D;
                if (radius > 0.012D && radius < 0.95D) {
                    for (int armIndex = 0; armIndex < 3; armIndex++) {
                        double spiral = armIndex * twoPi / 3.0D + 3.15D * Math.log(radius + 0.035D);
                        double delta = Math.atan2(Math.sin(angle - spiral), Math.cos(angle - spiral));
                        double width = 0.075D + radius * 0.035D;
                        double arm = Math.exp(-(delta * delta) / (width * width));
                        armGlow += arm * Math.exp(-radius * 1.75D);
                    }
                }

                double core = Math.exp(-(radius * radius) / 0.012D);
                double dust = Math.max(0.0D, Math.sin(dx * 31.0D + Math.sin(dy * 19.0D))
                        * Math.cos(dy * 37.0D - dx * 9.0D));
                double envelope = Math.exp(-(radius * radius) / 0.30D);
                double haze = dust * envelope * 0.22D;
                double starHash = hash(x, y);
                double star = starHash > 0.99905D ? 1.0D : 0.0D;

                double red = 2.0D + armGlow * 25.0D + core * 180.0D + haze * 35.0D;
                double green = 3.0D + armGlow * 13.0D + core * 100.0D + haze * 23.0D;
                double blue = 12.0D + armGlow * 62.0D + core * 210.0D + haze * 75.0D;
                red += star * 220.0D;
                green += star * 225.0D;
                blue += star * 240.0D;

                image.setRGB(x, y, (clamp(red) << 16) | (clamp(green) << 8) | clamp(blue));
            }
        }

        // Duplicate the first longitude column exactly so the sphere has no visible join.
        for (int y = 0; y < HEIGHT; y++) image.setRGB(WIDTH - 1, y, image.getRGB(0, y));
        return image;
    }

    private static double hash(int x, int y) {
        long n = (long) x * 374761393L + (long) y * 668265263L + 0x5A17EAL;
        n = (n ^ (n >>> 13)) * 1274126177L;
        n ^= n >>> 16;
        return (n & 0x7fffffffL) / 2147483647.0D;
    }

    private static int clamp(double value) {
        return (int) Math.max(0.0D, Math.min(255.0D, value));
    }
}
