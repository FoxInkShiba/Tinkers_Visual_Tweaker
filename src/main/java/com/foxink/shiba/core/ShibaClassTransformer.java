package com.foxink.shiba.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;

import static org.objectweb.asm.Opcodes.*;

public class ShibaClassTransformer implements IClassTransformer {

    private static final String TARGET_CLASS = "slimeknights.tconstruct.tools.modifiers.ModFortify";
    private static final String METHOD_NAME = "applyEffect";
    private static final String METHOD_DESC = "(Lnet/minecraft/nbt/NBTTagCompound;Lnet/minecraft/nbt/NBTTagCompound;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!transformedName.equals(TARGET_CLASS)) {
            return basicClass;
        }
        System.out.println("[Shiba] Transforming " + transformedName);
        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                if (name.equals(METHOD_NAME) && desc.equals(METHOD_DESC)) {
                    return new ModFortifyMethodVisitor(mv);
                }
                return mv;
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }

    private static class ModFortifyMethodVisitor extends MethodVisitor {

        private Label labelContinue = new Label();

        public ModFortifyMethodVisitor(MethodVisitor mv) {
            super(Opcodes.ASM5, mv);
        }

        @Override
        public void visitCode() {
            // if (this.material.getStats("head") == null) return;

            // 加载 this
            mv.visitVarInsn(ALOAD, 0);
            // 获取字段 material
            mv.visitFieldInsn(GETFIELD, "slimeknights/tconstruct/tools/modifiers/ModFortify", "material", "Lslimeknights/tconstruct/library/materials/Material;");
            // 加载常量字符串 "head"
            mv.visitLdcInsn("head");
            // 调用 material.getStats(String)
            mv.visitMethodInsn(INVOKEVIRTUAL, "slimeknights/tconstruct/library/materials/Material", "getStats", "(Ljava/lang/String;)Lslimeknights/tconstruct/library/materials/IMaterialStats;", false);
            // 判断是否为 null
            mv.visitJumpInsn(IFNONNULL, labelContinue);
            // 为 null 则 return
            mv.visitInsn(RETURN);
            mv.visitLabel(labelContinue);

            super.visitCode();
        }
    }
}