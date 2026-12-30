package com.astrea.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class SkyColorTransformer implements IClassTransformer {
    private static final String WORLD_PROVIDER = "net.minecraft.world.WorldProvider";
    private static final String ITEM_STACK = "net.minecraft.item.ItemStack";
    private static final String HANDLER = "com/astrea/coremod/SkyColorHandler";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || (!WORLD_PROVIDER.equals(transformedName)
                && !ITEM_STACK.equals(transformedName))) {
            return basicClass;
        }

        ClassNode node = new ClassNode();
        new ClassReader(basicClass).accept(node, 0);
        boolean changed = false;
        boolean itemStackClass = ITEM_STACK.equals(transformedName);

        for (MethodNode method : node.methods) {
            if (itemStackClass && ("getDisplayName".equals(method.name)
                    || "func_82833_r".equals(method.name))
                    && "()Ljava/lang/String;".equals(method.desc)) {
                for (AbstractInsnNode instruction = method.instructions.getFirst();
                     instruction != null; instruction = instruction.getNext()) {
                    if (instruction.getOpcode() == Opcodes.ARETURN) {
                        method.instructions.insertBefore(instruction, new org.objectweb.asm.tree.VarInsnNode(
                                Opcodes.ALOAD, 0));
                        method.instructions.insertBefore(instruction, new MethodInsnNode(
                                Opcodes.INVOKESTATIC, "com/astrea/feature/NameStudio", "overrideDisplayName",
                                "(Ljava/lang/String;Lnet/minecraft/item/ItemStack;)Ljava/lang/String;", false));
                        changed = true;
                    }
                }
                continue;
            }
            if (itemStackClass) continue;
            boolean skyMethod = ("getSkyColor".equals(method.name)
                    || "func_76562_b".equals(method.name) || "b".equals(method.name))
                    && method.desc.endsWith(")Lnet/minecraft/util/Vec3;");
            boolean starMethod = ("getStarBrightness".equals(method.name)
                    || "func_76563_a".equals(method.name) || "a".equals(method.name))
                    && "(F)F".equals(method.desc);
            if (!skyMethod && !starMethod) {
                continue;
            }

            for (AbstractInsnNode instruction = method.instructions.getFirst();
                 instruction != null; instruction = instruction.getNext()) {
                if (skyMethod && instruction.getOpcode() == Opcodes.ARETURN) {
                    method.instructions.insertBefore(instruction, new MethodInsnNode(
                            Opcodes.INVOKESTATIC, HANDLER, "override",
                            "(Lnet/minecraft/util/Vec3;)Lnet/minecraft/util/Vec3;", false));
                    changed = true;
                } else if (starMethod && instruction.getOpcode() == Opcodes.FRETURN) {
                    method.instructions.insertBefore(instruction, new MethodInsnNode(
                            Opcodes.INVOKESTATIC, HANDLER, "overrideStarBrightness", "(F)F", false));
                    changed = true;
                }
            }
        }

        if (!changed) {
            return basicClass;
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
