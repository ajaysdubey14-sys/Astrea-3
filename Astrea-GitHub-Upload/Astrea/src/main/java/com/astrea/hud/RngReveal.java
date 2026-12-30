package com.astrea.hud;

import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Small, non-obscuring centre-screen reveal for genuine Slayer RNG drops. */
public final class RngReveal {
    private static final Map<String, String[]> DROPS = new LinkedHashMap<String, String[]>();
    private static ItemStack stack;
    private static String label = "";
    private static long startedAt;
    private static boolean soundPlayed;

    static {
        DROPS.put("revenant", new String[]{"Scythe Blade", "Revenant Catalyst", "Beheaded Horror", "Smite VII", "Warden Heart"});
        DROPS.put("tarantula", new String[]{"Tarantula Talisman", "Fly Swatter", "Digested Mosquito", "Bite Rune", "Tarantula Web"});
        DROPS.put("sven", new String[]{"Overflux Capacitor", "Red Claw Egg", "Couture Rune", "Grizzly Bait", "Critical VI"});
        DROPS.put("voidgloom", new String[]{"Judgement Core", "Atom Splitter", "Ender Slayer VII", "Etherwarp Merger", "Sinful Dice"});
        DROPS.put("inferno", new String[]{"Inferno Apex", "Inferno Vertex", "Subzero Inverter", "High Class Archfiend Dice", "Gabagool Distillate"});
    }

    private RngReveal() {}

    public static void trigger(String message) {
        if (Features.rngRevealEnabled == null || !Features.rngRevealEnabled.value) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        label = EnumChatFormatting.getTextWithoutFormattingCodes(message);
        if (label == null) label = message;
        label = label.trim();
        if (label.length() > 64) label = label.substring(0, 64);
        stack = iconFor(label);
        startedAt = System.currentTimeMillis();
        soundPlayed = false;
    }

    public static void render(RenderGameOverlayEvent.Post event, ScaledResolution screen) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || stack == null) return;
        if (Features.rngRevealEnabled == null || !Features.rngRevealEnabled.value) {
            stack = null;
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            stack = null;
            return;
        }
        double duration = Features.rngRevealDuration == null ? 1.5 : Features.rngRevealDuration.get();
        double t = (System.currentTimeMillis() - startedAt) / (duration * 1000.0);
        if (t >= 1.0) {
            stack = null;
            return;
        }
        float fade = t < 0.78 ? 1.0F : (float) Math.max(0.0, (1.0 - t) / 0.22);
        double grow = Math.min(1.0, t / 0.68);
        float eased = (float) (1.0 - Math.pow(1.0 - grow, 3.0));
        float overshoot = (float) (1.0 + 0.12 * Math.sin(grow * Math.PI) * (1.0 - grow));
        float scale = (float) (0.08 + 0.92 * eased * overshoot)
                * (float) (Features.rngRevealSize == null ? 1.0 : Features.rngRevealSize.get());
        int cx = screen.getScaledWidth() / 2;
        int cy = screen.getScaledHeight() / 2;
        float angle = (float) ((System.currentTimeMillis() - startedAt) * 0.18);

        boolean cosmic = Features.rngRevealStyle != null && Features.rngRevealStyle.get().toLowerCase(Locale.ROOT).contains("cosmic");
        if (cosmic) {
            drawStarFlight(cx, cy, angle, fade, (float) t, eased);
        } else if (Features.rngRevealRings != null && Features.rngRevealRings.value) {
            drawRings(cx, cy, angle, fade, eased);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, fade);
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, -8, -8);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();

        String shown = label;
        int width = mc.fontRendererObj.getStringWidth(shown);
        int color = ((int) (fade * 255.0F) << 24) | 0xFFFFFF;
        mc.fontRendererObj.drawStringWithShadow(shown, cx - width / 2, cy + 25, color);

        if (!soundPlayed && t >= 0.68) {
            soundPlayed = true;
            if (Features.rngRevealSound != null && Features.rngRevealSound.value) {
                float volume = (float) (Features.rngRevealVolume == null ? 0.7 : Features.rngRevealVolume.get());
                if (volume > 0.0F) mc.thePlayer.playSound("random.orb", volume, 1.35F);
            }
        }
    }


    /** Meteor flight into a restrained supernova burst, inspired by SkyRoll's Star Flight scene. */
    private static void drawStarFlight(int cx, int cy, float angle, float alpha, float t, float progress) {
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();

        // A soft expanding supernova halo begins at the moment of impact.
        float impact = Math.max(0.0F, Math.min(1.0F, (t - 0.38F) / 0.30F));
        float radius = 8.0F + impact * 58.0F;
        GL11.glLineWidth(2.0F);
        for (int ring = 0; ring < 3; ring++) {
            float r = radius * (0.55F + ring * 0.28F);
            GL11.glBegin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2.0 / 48.0;
                float pulse = 0.75F + 0.25F * (float)Math.sin(angle * 0.03F + ring);
                GL11.glColor4f(0.48F + ring * 0.12F, 0.62F, 1.0F, alpha * impact * pulse * (0.65F - ring * 0.12F));
                GL11.glVertex2d(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
            }
            GL11.glEnd();
        }

        // The meteor travels diagonally into the centre before the impact bloom.
        float travel = Math.min(1.0F, t / 0.48F);
        float startX = cx + 92.0F;
        float startY = cy - 62.0F;
        float mx = startX + (cx - startX) * travel;
        float my = startY + (cy - startY) * travel;
        if (t < 0.56F) {
            GL11.glLineWidth(3.0F);
            GL11.glBegin(GL11.GL_LINES);
            GL11.glColor4f(0.45F, 0.72F, 1.0F, alpha * (1.0F - travel * 0.35F));
            GL11.glVertex2f(mx + 34.0F, my - 23.0F);
            GL11.glColor4f(0.85F, 0.90F, 1.0F, alpha);
            GL11.glVertex2f(mx, my);
            GL11.glEnd();
            GL11.glPointSize(6.0F);
            GL11.glBegin(GL11.GL_POINTS);
            GL11.glColor4f(0.95F, 0.98F, 1.0F, alpha);
            GL11.glVertex2f(mx, my);
            GL11.glEnd();
        }

        // Radial starburst rays.
        if (impact > 0.0F) {
            GL11.glLineWidth(1.4F);
            GL11.glBegin(GL11.GL_LINES);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI * 2.0 / 24.0 + angle * 0.002;
                float inner = 9.0F + impact * 7.0F;
                float outer = inner + 12.0F + (i % 3) * 5.0F;
                GL11.glColor4f(0.62F, 0.78F, 1.0F, alpha * impact * 0.7F);
                GL11.glVertex2d(cx + Math.cos(a) * inner, cy + Math.sin(a) * inner);
                GL11.glVertex2d(cx + Math.cos(a) * outer, cy + Math.sin(a) * outer);
            }
            GL11.glEnd();
        }

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private static void drawRings(int cx, int cy, float angle, float alpha, float progress) {
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GL11.glLineWidth(1.35F);

        // Three clean segmented orbits instead of overlapping full ellipses.
        for (int ring = 0; ring < 3; ring++) {
            float radius = 20.0F + ring * 7.0F + progress * 3.0F;
            float rotation = angle * (ring == 1 ? -0.62F : 1.0F) + ring * 47.0F;
            GL11.glPushMatrix();
            GL11.glTranslatef(cx, cy, 0.0F);
            GL11.glRotatef(rotation, 0.0F, 0.0F, 1.0F);
            GL11.glBegin(GL11.GL_LINES);
            for (int segment = 0; segment < 8; segment++) {
                double a0 = segment * Math.PI * 2.0 / 8.0 + 0.10;
                double a1 = a0 + Math.PI * 2.0 / 8.0 * 0.58;
                float pulse = 0.72F + 0.28F * (float)Math.sin(angle * 0.025F + segment);
                GL11.glColor4f(0.72F * pulse, 0.52F * pulse, 1.0F, alpha * (0.42F + ring * 0.12F));
                GL11.glVertex2d(Math.cos(a0) * radius, Math.sin(a0) * radius);
                GL11.glVertex2d(Math.cos(a1) * radius, Math.sin(a1) * radius);
            }
            GL11.glEnd();
            GL11.glPopMatrix();
        }

        // Small orbiting sparks give the reveal motion without obscuring the item.
        GL11.glPointSize(2.2F);
        GL11.glBegin(GL11.GL_POINTS);
        for (int i = 0; i < 12; i++) {
            double a = angle * 0.012 + i * Math.PI * 2.0 / 12.0;
            double r = 34.0 + 3.0 * Math.sin(a * 2.0);
            float sparkle = 0.55F + 0.45F * (float)Math.sin(a * 3.0 + angle * 0.03);
            GL11.glColor4f(0.78F, 0.62F * sparkle, 1.0F, alpha * 0.85F);
            GL11.glVertex2d(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
        }
        GL11.glEnd();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private static ItemStack iconFor(String name) {
        String s = name.toLowerCase(Locale.ROOT);
        // Use distinct, intentional vanilla stand-ins; never show an emerald for Overflux.
        if (s.contains("overflux")) return new ItemStack(Items.redstone_block);
        if (s.contains("judgement core") || s.contains("warden heart") || s.contains("inferno apex"))
            return new ItemStack(Items.nether_star);
        if (s.contains("capacitor") || s.contains("vertex") || s.contains("inverter"))
            return new ItemStack(Items.redstone);
        if (s.contains("atom splitter") || s.contains("scythe blade"))
            return new ItemStack(Items.diamond_sword);
        if (s.contains("rune")) return new ItemStack(Items.enchanted_book);
        if (s.contains("dice")) return new ItemStack(Items.spawn_egg);
        if (s.contains("etherwarp")) return new ItemStack(Items.ender_eye);
        if (s.contains("web") || s.contains("mosquito") || s.contains("swatter"))
            return new ItemStack(Items.string);
        if (s.contains("egg")) return new ItemStack(Items.ghast_tear);
        if (s.contains("talisman")) return new ItemStack(Items.golden_apple);
        if (s.contains("distillate") || s.contains("potion")) return new ItemStack(Items.potionitem);
        if (s.contains("catalyst") || s.contains("smite")) return new ItemStack(Items.diamond);
        if (s.contains("horror")) return new ItemStack(Items.skull, 1, 2);
        return new ItemStack(Items.diamond);
    }

    public static String availableDrops() {
        StringBuilder out = new StringBuilder("Preview drops (representative):");
        for (Map.Entry<String, String[]> entry : DROPS.entrySet()) {
            out.append("\n").append(entry.getKey()).append(": ");
            for (int i = 0; i < entry.getValue().length; i++) {
                if (i > 0) out.append(", ");
                out.append(entry.getValue()[i]);
            }
        }
        return out.toString();
    }

    public static String test(String slayer, String drop) {
        if (Features.rngRevealEnabled == null || !Features.rngRevealEnabled.value) return "Enable RNG reveal animation in Slayer > RNG Reveal before testing.";
        String[] options = DROPS.get(slayer);
        if (options == null) return "Unknown Slayer. Use revenant, tarantula, sven, voidgloom or inferno.";
        for (String option : options) {
            if (option.equalsIgnoreCase(drop.trim())) {
                trigger("RNG TEST: " + option);
                return "Previewing " + option + " (test only; counters unchanged).";
            }
        }
        return "Unknown drop for " + slayer + ". Available: " + join(options);
    }

    private static String join(String[] values) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) out.append(", ");
            out.append(values[i]);
        }
        return out.toString();
    }
}
