package com.foxink.shiba.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;

import static org.objectweb.asm.Opcodes.*;

public class TinkersArmorTraitInjector implements IClassTransformer {

    private static final String TARGET = "c4.conarm.lib.tinkering.TinkersArmor";
    private static final String TARGET_INT = "c4/conarm/lib/tinkering/TinkersArmor";
    private static final String METHOD_NAME = "addMaterialTraits";
    private static final String METHOD_DESC = "(Lnet/minecraft/nbt/NBTTagCompound;Ljava/util/List;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!transformedName.equals(TARGET) && !name.equals(TARGET_INT)) return basicClass;
        System.out.println("[Shiba] Transforming TinkersArmor.addMaterialTraits");

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        ClassVisitor cv = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exc) {
                MethodVisitor mv = super.visitMethod(access, name, desc, sig, exc);
                if (name.equals(METHOD_NAME) && desc.equals(METHOD_DESC))
                    return new TailInjector(mv);
                return mv;
            }
        };
        reader.accept(cv, 0);
        return writer.toByteArray();
    }

    private static class TailInjector extends MethodVisitor {
        public TailInjector(MethodVisitor mv) { super(Opcodes.ASM5, mv); }

        @Override
        public void visitInsn(int opcode) {
            if (opcode == RETURN) {
                System.out.println("[Shiba] Injecting TraitEffectApplier.process(root, materials)");
                mv.visitVarInsn(ALOAD, 1);
                mv.visitVarInsn(ALOAD, 2);
                mv.visitMethodInsn(INVOKESTATIC,
                        "com/foxink/shiba/core/TraitEffectApplier",
                        "process",
                        "(Lnet/minecraft/nbt/NBTTagCompound;Ljava/util/List;)V", false);
            }
            super.visitInsn(opcode);
        }
    }
}