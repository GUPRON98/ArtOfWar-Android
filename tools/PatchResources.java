import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PatchResources {
    private static final ClassDesc RESOURCE_LOADER =
            ClassDesc.of("javax.microedition.lcdui.ResourceLoader");
    private static final ClassDesc INPUT_STREAM = ClassDesc.of("java.io.InputStream");
    private static final MethodTypeDesc ORIGINAL =
            MethodTypeDesc.of(INPUT_STREAM, ConstantDescs.CD_String);
    private static final MethodTypeDesc REPLACEMENT =
            MethodTypeDesc.of(INPUT_STREAM, ConstantDescs.CD_Class, ConstantDescs.CD_String);

    public static void main(String[] args) throws Exception {
        int[] replacements = {0};
        Path classes = Path.of(args[0]);
        ClassFile classFile = ClassFile.of();
        ClassTransform redirectResourceLookup = ClassTransform.transformingMethodBodies((code, element) -> {
            if (element instanceof InvokeInstruction call
                    && call.opcode() == Opcode.INVOKEVIRTUAL
                    && call.owner().asSymbol().equals(ConstantDescs.CD_Class)
                    && call.name().equalsString("getResourceAsStream")
                    && call.typeSymbol().equals(ORIGINAL)) {
                code.invokestatic(RESOURCE_LOADER, "open", REPLACEMENT);
                replacements[0]++;
            } else {
                code.with(element);
            }
        });
        for (String name : new String[]{"b.class", "f.class"}) {
            Path file = classes.resolve(name);
            Files.write(file, classFile.transformClass(classFile.parse(file), redirectResourceLookup));
        }
        if (replacements[0] == 0) {
            throw new IllegalStateException("Expected resource lookups, found 0");
        }
    }
}
