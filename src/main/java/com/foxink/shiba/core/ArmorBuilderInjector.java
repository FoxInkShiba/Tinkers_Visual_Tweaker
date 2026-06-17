package com.foxink.shiba.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;

import static org.objectweb.asm.Opcodes.*;

public class ArmorBuilderInjector implements IClassTransformer {

    private static final String TARGET = "c4.conarm.lib.tinkering.ArmorBuilder";
    private static final String TARGET_INT = "c4/conarm/lib/tinkering/ArmorBuilder";
    private static final String METHOD_NAME = "tryReplaceArmorParts";
    private static final String METHOD_DESC = "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/NonNullList;Z)Lnet/minecraft/item/ItemStack;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!transformedName.equals(TARGET) && !name.equals(TARGET_INT)) return basicClass;
        System.out.println("[Shiba] Transforming ArmorBuilder.tryReplaceArmorParts");

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        ClassVisitor cv = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exc) {
                MethodVisitor mv = super.visitMethod(access, name, desc, sig, exc);
                if (name.equals(METHOD_NAME) && desc.equals(METHOD_DESC))
                    return new DualInjector(mv);
                return mv;
            }
        };
        reader.accept(cv, 0);
        return writer.toByteArray();
    }

    private static class DualInjector extends MethodVisitor {
        boolean injectedBuild = false;
        boolean injectedFilter = false;

        public DualInjector(MethodVisitor mv) { super(Opcodes.ASM5, mv); }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean itf) {
            super.visitMethodInsn(opcode, owner, name, desc, itf);

            if (!injectedBuild && name.equals("buildItem") && owner.endsWith("TinkersArmor")) {
                injectedBuild = true;
                System.out.println("[Shiba] Injecting saveCopyToCheck after buildItem");
                mv.visitInsn(DUP);
                mv.visitMethodInsn(INVOKESTATIC,
                        "com/foxink/shiba/core/TraitEffectApplier",
                        "saveCopyToCheck", "(Lnet/minecraft/item/ItemStack;)V", false);
            }

            if (!injectedFilter && name.equals("getBaseModifiersTagList")
                    && owner.equals("slimeknights/tconstruct/library/utils/TagUtil")) {
                injectedFilter = true;
                System.out.println("[Shiba] Injecting filterTraitModifiers");
                mv.visitInsn(DUP);
                mv.visitVarInsn(ASTORE, 10);
                mv.visitVarInsn(ALOAD, 0);
                mv.visitVarInsn(ALOAD, 10);
                mv.visitMethodInsn(INVOKESTATIC,
                        "com/foxink/shiba/core/TraitEffectApplier",
                        "filterTraitModifiers",
                        "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/nbt/NBTTagList;)V", false);
                mv.visitVarInsn(ALOAD, 10);
            }
        }
    }
}