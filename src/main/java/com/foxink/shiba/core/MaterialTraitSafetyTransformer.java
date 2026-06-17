package com.foxink.shiba.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;

import static org.objectweb.asm.Opcodes.*;

public class MaterialTraitSafetyTransformer implements IClassTransformer {

    private static final String TARGET = "slimeknights.tconstruct.library.TinkerRegistry";
    private static final String TARGET_INT = "slimeknights/tconstruct/library/TinkerRegistry";
    private static final String METHOD_DESC = "(Lslimeknights/tconstruct/library/materials/Material;Lslimeknights/tconstruct/library/traits/ITrait;Ljava/lang/String;)Z";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!transformedName.equals(TARGET) && !name.equals(TARGET_INT)) return basicClass;
        System.out.println("[Shiba] Transforming TinkerRegistry.checkMaterialTrait");

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        ClassVisitor cv = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exc) {
                MethodVisitor mv = super.visitMethod(access, name, desc, sig, exc);
                if (name.equals("checkMaterialTrait") && desc.equals(METHOD_DESC)) {
                    return new SafetyInject(mv);
                }
                return mv;
            }
        };
        reader.accept(cv, 0);
        return writer.toByteArray();
    }

    private static class SafetyInject extends MethodVisitor {
        public SafetyInject(MethodVisitor mv) { super(Opcodes.ASM5, mv); }

        @Override
        public void visitCode() {
            mv.visitVarInsn(ALOAD, 0);
            mv.visitVarInsn(ALOAD, 1);
            mv.visitMethodInsn(INVOKEINTERFACE,
                    "slimeknights/tconstruct/library/traits/ITrait",
                    "getIdentifier", "()Ljava/lang/String;", true);
            mv.visitVarInsn(ALOAD, 2);
            mv.visitMethodInsn(INVOKEVIRTUAL,
                    "slimeknights/tconstruct/library/materials/Material",
                    "hasTrait",
                    "(Ljava/lang/String;Ljava/lang/String;)Z", false);
            Label skip = new Label();
            mv.visitJumpInsn(IFEQ, skip);
            mv.visitInsn(ICONST_0);
            mv.visitInsn(IRETURN);
            mv.visitLabel(skip);
            super.visitCode();
        }
    }
}