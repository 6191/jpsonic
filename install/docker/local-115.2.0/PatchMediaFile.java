import java.lang.classfile.*;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.constant.*;
import java.nio.file.*;
import java.util.jar.*;
import java.util.concurrent.atomic.AtomicInteger;

public class PatchMediaFile {
    public static void main(String[] args) throws Exception {
        String entry =
            "com/tesshu/jpsonic/domain/model/MediaFile.class";

        ClassDesc owner = ClassDesc.of(
            "com.tesshu.jpsonic.domain.model.MediaFile");

        byte[] original;

        try (JarFile jar = new JarFile(args[0])) {
            original = jar.getInputStream(
                jar.getJarEntry(entry)).readAllBytes();
        }

        ClassFile cf = ClassFile.of();
        AtomicInteger count = new AtomicInteger();

        byte[] patched = cf.transformClass(
            cf.parse(original),
            ClassTransform.transformingMethodBodies(
                m -> m.methodName().stringValue().equals("a")
                  && m.methodType().stringValue().equals(
                    "(Ljava/lang/String;)Ljava/lang/String;"),
                (b, e) -> {
                    if (e instanceof ConstantInstruction i
                        && i.opcode() == Opcode.BIPUSH
                        && Integer.valueOf(46).equals(i.constantValue())) {

                        Label file = b.newLabel();

                        b.aload(0);
                        b.invokevirtual(
                            owner,
                            "isFile",
                            MethodTypeDesc.of(ConstantDescs.CD_boolean));

                        b.ifne(file);
                        b.areturn();
                        b.labelBinding(file);

                        count.incrementAndGet();
                    }

                    b.with(e);
                }
            )
        );

        if (count.get() != 1) {
            throw new IllegalStateException(
                "Unexpected patch count: " + count.get());
        }

        var errors = cf.verify(patched);
        if (!errors.isEmpty()) {
            throw new IllegalStateException(errors.toString());
        }

        Path output = Path.of(args[1], entry);
        Files.createDirectories(output.getParent());
        Files.write(output, patched);

        System.out.println("Patch count: " + count.get());
        System.out.println("Verification: OK");
        System.out.println("Written: " + output);
    }
}
