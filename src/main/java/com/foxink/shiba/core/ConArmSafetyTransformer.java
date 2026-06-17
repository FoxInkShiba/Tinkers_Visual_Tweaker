package com.foxink.shiba.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;

import static org.objectweb.asm.Opcodes.*;

public class ConArmSafetyTransformer implements IClassTransformer {

    private static final String TARGET_CLASS = "c4.conarm.lib.materials.ArmorMaterials";
    private static final String METHOD_NAME = "addArmorTrait";
    private static final String METHOD_DESC = "(Lslimeknights/tconstruct/library/materials/Material;Lslimeknights/tconstruct/library/traits/ITrait;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!transformedName.equals(TARGET_CLASS)) {
            return basicClass;
        }
        System.out.println("[Shiba] Transforming " + transformedName + " to safe addArmorTrait");
        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                if (name.equals(METHOD_NAME) && desc.equals(METHOD_DESC)) {
                    return new SafeAddArmorTraitMethodVisitor(mv);
                }
                return mv;
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }

    private static class SafeAddArmorTraitMethodVisitor extends MethodVisitor {

        public SafeAddArmorTraitMethodVisitor(MethodVisitor mv) {
            super(Opcodes.ASM5, mv);
        }

        @Override
        public void visitCode() {
            // 注入代码：
            // if (TinkerRegistry.getTrait(trait.getIdentifier()) != null) return;
            // 需要加载两个参数：Material material (局部变量1?), ITrait trait (局部变量2?)
            // 注意：静态方法参数索引：0: Material, 1: ITrait
            mv.visitVarInsn(ALOAD, 1);  // 加载 ITrait trait
            mv.visitMethodInsn(INVOKEINTERFACE, "slimeknights/tconstruct/library/traits/ITrait", "getIdentifier", "()Ljava/lang/String;", true);
            mv.visitMethodInsn(INVOKESTATIC, "slimeknights/tconstruct/library/TinkerRegistry", "getTrait", "(Ljava/lang/String;)Lslimeknights/tconstruct/library/traits/ITrait;", false);
            Label labelContinue = new Label();
            mv.visitJumpInsn(IFNULL, labelContinue);  // 如果为 null 则继续执行原方法
            mv.visitInsn(RETURN);                    // 否则直接返回
            mv.visitLabel(labelContinue);
            super.visitCode();
        }
    }
}