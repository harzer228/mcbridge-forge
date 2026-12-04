package ru.mcbridge;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Comparator;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Упаковка ранней службы в отдельный модуль без конфликтов ASM и Gson. */
public final class Упаковка {
    private static final Remapper БИБЛИОТЕКИ = new Remapper(Opcodes.ASM9) {
        @Override
        public String map(String имя) {
            if (имя.startsWith("net/fabricmc/") || имя.startsWith("org/objectweb/asm/")
                    || имя.startsWith("com/google/gson/")) {
                return "ru/mcbridge/internal/" + имя;
            }
            return имя;
        }
    };

    public static void main(String[] args) throws IOException {
        String модуль = "ru.mcbridge.forge";
        int первыйИсточник = 3;
        if (args.length > первыйИсточник && args[первыйИсточник].startsWith("--module=")) {
            модуль = args[первыйИсточник].substring("--module=".length());
            первыйИсточник++;
        }
        Path выход = Path.of(args[0]);
        Files.createDirectories(выход.getParent());
        var манифест = new Manifest();
        манифест.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        манифест.getMainAttributes().putValue("Automatic-Module-Name", модуль);
        try (var jar = new JarOutputStream(Files.newOutputStream(выход))) {
            Set<String> записи = new HashSet<>();
            var данныеМанифеста = new ByteArrayOutputStream();
            манифест.write(данныеМанифеста);
            добавить(jar, записи, "META-INF/MANIFEST.MF", данныеМанифеста.toByteArray());
            добавить(jar, записи, "mcbridge/mappings.tiny", Files.readAllBytes(Path.of(args[1])));
            добавить(jar, записи, "mcbridge/mcbridge-runtime.jar", Files.readAllBytes(Path.of(args[2])));
            for (int i = первыйИсточник; i < args.length; i++) {
                Path источник = Path.of(args[i]);
                if (Files.isDirectory(источник)) {
                    try (var файлы = Files.walk(источник)) {
                        for (var файл : файлы.filter(Files::isRegularFile).sorted().toList()) {
                            добавить(jar, записи, источник.relativize(файл).toString().replace('\\', '/'),
                                    Files.readAllBytes(файл));
                        }
                    }
                } else {
                    try (var библиотека = new ZipFile(источник.toFile())) {
                        for (var запись : библиотека.stream().filter(элемент -> !элемент.isDirectory())
                                .sorted(Comparator.comparing(ZipEntry::getName)).toList()) {
                            String имя = запись.getName();
                            if (имя.startsWith("net/fabricmc/") || имя.startsWith("com/google/gson/")
                                    || имя.startsWith("org/objectweb/asm/")) {
                                try (var поток = библиотека.getInputStream(запись)) {
                                    добавить(jar, записи, имя, поток.readAllBytes());
                                }
                            } else if (имя.contains("LICENSE") || имя.contains("NOTICE")) {
                                try (var поток = библиотека.getInputStream(запись)) {
                                    добавить(jar, записи, "META-INF/mcbridge-licenses/" + источник.getFileName()
                                            + "/" + имя, поток.readAllBytes());
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void добавить(JarOutputStream jar, Set<String> записи, String имя, byte[] содержимое)
            throws IOException {
        if (имя.endsWith(".class")) {
            var байткод = new ClassReader(содержимое);
            имя = БИБЛИОТЕКИ.map(байткод.getClassName()) + ".class";
            var выход = new ClassWriter(0);
            байткод.accept(new ClassRemapper(выход, БИБЛИОТЕКИ), 0);
            содержимое = выход.toByteArray();
        }
        if (записи.add(имя)) {
            var элемент = new ZipEntry(имя);
            элемент.setTime(0);
            jar.putNextEntry(элемент);
            jar.write(содержимое);
            jar.closeEntry();
        }
    }
}
