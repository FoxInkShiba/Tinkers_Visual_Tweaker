package com.foxink.shiba.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;

import static org.objectweb.asm.Opcodes.*;

public class MaterialSectionTransformerFix implements IClassTransformer {

    private static final String TARGET_CLASS = "slimeknights.tconstruct.library.book.sectiontransformer.MaterialSectionTransformer";
    private static final String METHOD_NAME = "isValidMaterial";
    private static final String METHOD_DESC = "(Lslimeknights/tconstruct/library/materials/Material;)Z";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!transformedName.equals(TARGET_CLASS) && !name.equals(TARGET_CLASS.replace('.', '/'))) {
            return basicClass;
        }

        System.out.println("[Shiba] Fixing MaterialSectionTransformer.isValidMaterial");

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        ClassVisitor cv = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                if (name.equals(METHOD_NAME) && desc.equals(METHOD_DESC)) {
                    return new ValidMethodVisitor(mv);
                }
                return mv;
            }
        };
        reader.accept(cv, 0);
        return writer.toByteArray();
    }

    private static class ValidMethodVisitor extends MethodVisitor {

        public ValidMethodVisitor(MethodVisitor mv) {
            super(Opcodes.ASM5, mv);
        }

        @Override
        public void visitCode() {
            // 参数 material 在局部变量索引 1

            // material.hasStats("head")
            mv.visitVarInsn(ALOAD, 1);
            mv.visitLdcInsn("head");
            mv.visitMethodInsn(INVOKEVIRTUAL,
                    "slimeknights/tconstruct/library/materials/Material",
                    "hasStats",
                    "(Ljava/lang/String;)Z",
                    false);

            // material.hasStats("handle")
            mv.visitVarInsn(ALOAD, 1);
            mv.visitLdcInsn("handle");
            mv.visitMethodInsn(INVOKEVIRTUAL,
                    "slimeknights/tconstruct/library/materials/Material",
                    "hasStats",
                    "(Ljava/lang/String;)Z",
                    false);
            mv.visitInsn(IOR);

            // material.hasStats("extra")
            mv.visitVarInsn(ALOAD, 1);
            mv.visitLdcInsn("extra");
            mv.visitMethodInsn(INVOKEVIRTUAL,
                    "slimeknights/tconstruct/library/materials/Material",
                    "hasStats",
                    "(Ljava/lang/String;)Z",
                    false);
            mv.visitInsn(IOR);

            // 返回结果
            mv.visitInsn(IRETURN);

            mv.visitMaxs(2, 2);
            mv.visitEnd();
        }

        // 忽略原方法的所有原有指令
        @Override
        public void visitInsn(int opcode) {}
        @Override
        public void visitVarInsn(int opcode, int var) {}
        @Override
        public void visitFieldInsn(int opcode, String owner, String name, String desc) {}
        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean itf) {}
        @Override
        public void visitJumpInsn(int opcode, Label label) {}
        @Override
        public void visitLabel(Label label) {}
        @Override
        public void visitLdcInsn(Object value) {}
        @Override
        public void visitIincInsn(int var, int increment) {}
        @Override
        public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {}
        @Override
        public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {}
        @Override
        public void visitMultiANewArrayInsn(String desc, int dims) {}
        @Override
        public void visitTryCatchBlock(Label start, Label end, Label handler, String type) {}
        @Override
        public void visitLocalVariable(String name, String desc, String signature, Label start, Label end, int index) {}
        @Override
        public void visitLineNumber(int line, Label start) {}
        @Override
        public void visitMaxs(int maxStack, int maxLocals) {}
        @Override
        public void visitEnd() {}
    }
}