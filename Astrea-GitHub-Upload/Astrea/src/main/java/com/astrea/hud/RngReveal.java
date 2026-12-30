package com.astrea.hud;

import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Small, non-obscuring centre-screen reveal for genuine Slayer RNG drops. */
public final class RngReveal {
    private static final Map<String, String[]> DROPS = new LinkedHashMap<String, String[]>();
    private static ResourceLocation iconTexture;
    private static int iconTextureHeight = 16;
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
        iconTexture = iconFor(label);
        startedAt = System.currentTimeMillis();
        soundPlayed = false;
    }

    public static void render(RenderGameOverlayEvent.Post event, ScaledResolution screen) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || iconTexture == null) return;
        if (Features.rngRevealEnabled == null || !Features.rngRevealEnabled.value) {
            iconTexture = null;
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            iconTexture = null;
            return;
        }
        double duration = Features.rngRevealDuration == null ? 1.5 : Features.rngRevealDuration.get();
        double t = (System.currentTimeMillis() - startedAt) / (duration * 1000.0);
        if (t >= 1.0) {
            iconTexture = null;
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

        String style = Features.rngRevealStyle == null ? "Classic" : Features.rngRevealStyle.get();
        if (isStyleEnabled(style)) {
            if ("Star Flight".equals(style) || "Cosmic / Star Flight".equals(style)) drawStarFlight(cx, cy, angle, fade, (float) t, eased);
            else if ("Case Conveyor".equals(style)) drawCaseConveyor(cx, cy, angle, fade, eased);
            else if ("Luck Wheel".equals(style)) drawLuckWheel(cx, cy, angle, fade, eased);
            else if ("Slot Machine".equals(style)) drawSlotMachine(cx, cy, angle, fade, eased);
            else if ("Card Pack".equals(style)) drawCardPack(cx, cy, angle, fade, eased);
            else if ("Pachinko".equals(style)) drawPachinko(cx, cy, angle, fade, eased);
            else if (Features.rngRevealRings != null && Features.rngRevealRings.value) drawRings(cx, cy, angle, fade, eased);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, fade);
        mc.getTextureManager().bindTexture(iconTexture);
        Gui.drawModalRectWithCustomSizedTexture(-8, -8, 0.0F, 0.0F, 16, 16, 16.0F, (float) iconTextureHeight);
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

    private static boolean isStyleEnabled(String style) {
        if ("Case Conveyor".equals(style)) return Features.rngRevealCaseConveyor == null || Features.rngRevealCaseConveyor.value;
        if ("Luck Wheel".equals(style)) return Features.rngRevealLuckWheel == null || Features.rngRevealLuckWheel.value;
        if ("Star Flight".equals(style) || "Cosmic / Star Flight".equals(style)) return Features.rngRevealStarFlight == null || Features.rngRevealStarFlight.value;
        if ("Slot Machine".equals(style)) return Features.rngRevealSlotMachine == null || Features.rngRevealSlotMachine.value;
        if ("Card Pack".equals(style)) return Features.rngRevealCardPack == null || Features.rngRevealCardPack.value;
        if ("Pachinko".equals(style)) return Features.rngRevealPachinko == null || Features.rngRevealPachinko.value;
        return true;
    }
    private static void beginFx() {
        GlStateManager.pushMatrix(); GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0); GlStateManager.disableTexture2D();
    }
    private static void endFx() {
        GlStateManager.enableTexture2D(); GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F); GlStateManager.popMatrix();
    }
    private static void drawCaseConveyor(int cx, int cy, float angle, float alpha, float progress) {
        beginFx(); GL11.glLineWidth(2F);
        for (int i=0;i<5;i++) { float x=cx-62+i*31+(angle*0.12F%31F); float a=alpha*(0.35F+0.6F*(1F-Math.abs(i-2)*0.17F));
            GL11.glColor4f(0.55F,0.42F,1F,a); GL11.glBegin(GL11.GL_LINE_LOOP);
            GL11.glVertex2f(x,cy+18); GL11.glVertex2f(x+23,cy+18); GL11.glVertex2f(x+23,cy+42); GL11.glVertex2f(x,cy+42); GL11.glEnd(); }
        endFx();
    }
    private static void drawLuckWheel(int cx, int cy, float angle, float alpha, float progress) {
        beginFx(); GL11.glLineWidth(2F); GL11.glPushMatrix(); GL11.glTranslatef(cx,cy,0); GL11.glRotatef(angle*0.75F,0,0,1);
        GL11.glBegin(GL11.GL_LINES); for(int i=0;i<12;i++){ double a=i*Math.PI*2/12; GL11.glColor4f(0.95F,0.72F,0.32F,alpha*0.9F); GL11.glVertex2d(Math.cos(a)*12,Math.sin(a)*12); GL11.glVertex2d(Math.cos(a)*43,Math.sin(a)*43); } GL11.glEnd();
        GL11.glBegin(GL11.GL_LINE_LOOP); for(int i=0;i<64;i++){double a=i*Math.PI*2/64;GL11.glVertex2d(Math.cos(a)*46,Math.sin(a)*46);} GL11.glEnd(); GL11.glPopMatrix(); endFx();
    }
    private static void drawSlotMachine(int cx, int cy, float angle, float alpha, float progress) {
        beginFx(); GL11.glLineWidth(2.2F); GL11.glColor4f(0.95F,0.72F,0.30F,alpha); GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex2f(cx-58,cy-27); GL11.glVertex2f(cx+58,cy-27); GL11.glVertex2f(cx+58,cy+27); GL11.glVertex2f(cx-58,cy+27); GL11.glEnd();
        for(int i=0;i<3;i++){float x=cx-35+i*35;float pulse=(float)Math.abs(Math.sin(angle*0.035F+i));GL11.glColor4f(1F,0.83F,0.40F,alpha*(0.45F+pulse*0.5F));GL11.glBegin(GL11.GL_LINE_LOOP);GL11.glVertex2f(x-11,cy-17);GL11.glVertex2f(x+11,cy-17);GL11.glVertex2f(x+11,cy+17);GL11.glVertex2f(x-11,cy+17);GL11.glEnd();} endFx();
    }
    private static void drawCardPack(int cx, int cy, float angle, float alpha, float progress) {
        beginFx(); GL11.glLineWidth(2F); for(int i=0;i<3;i++){float spread=(i-1)*(9F+progress*9F);GL11.glPushMatrix();GL11.glTranslatef(cx+spread,cy,0);GL11.glRotatef((i-1)*9F,0,0,1);GL11.glColor4f(0.72F,0.62F,1F,alpha*(i==1?0.95F:0.55F));GL11.glBegin(GL11.GL_LINE_LOOP);GL11.glVertex2f(-17,-25);GL11.glVertex2f(17,-25);GL11.glVertex2f(17,25);GL11.glVertex2f(-17,25);GL11.glEnd();GL11.glPopMatrix();} endFx();
    }
    private static void drawPachinko(int cx, int cy, float angle, float alpha, float progress) {
        beginFx(); GL11.glPointSize(4F); GL11.glBegin(GL11.GL_POINTS); for(int row=0;row<4;row++){for(int col=0;col<7;col++){float x=cx-42+col*14+(row%2)*7;float y=cy-35+row*17;GL11.glColor4f(0.48F,0.85F,1F,alpha*0.8F);GL11.glVertex2f(x,y);}}
        GL11.glColor4f(1F,0.78F,0.32F,alpha); GL11.glVertex2f(cx+(float)Math.sin(angle*0.025F)*34F,cy-28+progress*58F); GL11.glEnd(); endFx();
    }
    private static ResourceLocation iconFor(String name) {
        String s = name.toLowerCase(Locale.ROOT);
        String id = null;

        // Individual Hypixel SkyBlock item art (bundled locally; no resource pack required).
        if (s.contains("overflux")) id = "overflux_capacitor";
        else if (s.contains("judgement core")) id = "judgement_core";
        else if (s.contains("warden heart")) id = "warden_heart";
        else if (s.contains("inferno apex")) id = "inferno_apex";
        else if (s.contains("inferno vertex")) id = "inferno_vertex";
        else if (s.contains("subzero inverter")) id = "subzero_inverter";
        else if (s.contains("atom splitter")) id = "atom_splitter";
        else if (s.contains("scythe blade")) id = "scythe_blade";
        else if (s.contains("beheaded horror")) id = "beheaded_horror";
        else if (s.contains("revenant catalyst")) id = "revenant_catalyst";
        else if (s.contains("couture")) id = "couture_rune";
        else if (s.contains("bite rune")) id = "bite_rune";
        else if (s.contains("rune")) id = "bite_rune";
        else if (s.contains("archfiend dice")) id = "archfiend_dice";
        else if (s.contains("sinful dice")) id = "sinful_dice";
        else if (s.contains("etherwarp")) id = "etherwarp_merger";
        else if (s.contains("digested mosquito") || s.contains("mosquito")) id = "digested_mosquito";
        else if (s.contains("fly swatter") || s.contains("swatter")) id = "fly_swatter";
        else if (s.contains("tarantula web") || s.contains("web")) id = "tarantula_web";
        else if (s.contains("red claw egg") || s.contains("egg")) id = "red_claw_egg";
        else if (s.contains("talisman")) id = "tarantula_talisman";
        else if (s.contains("grizzly bait")) id = "grizzly_bait";
        else if (s.contains("distillate")) id = "gabagool_distillate";
        else if (s.contains("smite")) id = "smite_vii";
        else if (s.contains("critical")) id = "critical_vi";
        else if (s.contains("ender slayer")) id = "ender_slayer_vii";
        if (id == null) return null;
        iconTextureHeight = textureHeightFor(id);
        return new ResourceLocation("astrea", "textures/gui/rng/" + id + ".png");
    }

    /** Height of the first 16x16 frame in each bundled animated/static PNG. */
    private static int textureHeightFor(String id) {
        if ("warden_heart".equals(id)) return 160;
        if ("overflux_capacitor".equals(id)) return 512;
        if ("judgement_core".equals(id)) return 128;
        if ("etherwarp_merger".equals(id)) return 288;
        if ("sinful_dice".equals(id)) return 256;
        if ("inferno_apex".equals(id) || "inferno_vertex".equals(id) || "subzero_inverter".equals(id)) return 64;
        if ("archfiend_dice".equals(id) || "smite_vii".equals(id) || "critical_vi".equals(id) || "ender_slayer_vii".equals(id)) return 128;
        return 16;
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
