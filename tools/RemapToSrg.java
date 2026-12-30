import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

/**
 * Builds a compile-only Minecraft 1.7.10 + Forge jar with SRG names (net/minecraft/... classes, func_/field_ members),
 * the same names mod jars use at runtime. Input: the Forge "binpatched" jar (notch names, Forge patches applied, Forge
 * classes included) and deobf.srg (deobfuscation_data-1.7.10.lzma from the Forge universal jar, unpacked).
 * Members are looked up through the class hierarchy, like FMLDeobfuscatingRemapper does at runtime.
 * Usage: RemapToSrg binpatched.jar deobf.srg out.jar
 */
public class RemapToSrg {

    static final Map<String, String> classes = new HashMap<>();
    static final Map<String, String> fields = new HashMap<>();   // owner/name -> name
    static final Map<String, String> methods = new HashMap<>();  // owner/name desc -> name
    static final Map<String, String[]> supers = new HashMap<>(); // notch class -> super + interfaces

    public static void main(String[] a) throws Exception {
        for (String line : Files.readAllLines(Paths.get(a[1]))) {
            String[] p = line.split(" ");
            switch (p[0]) {
                case "CL:": classes.put(p[1], p[2]); break;
                case "FD:": fields.put(p[1], p[2].substring(p[2].lastIndexOf('/') + 1)); break;
                case "MD:": methods.put(p[1] + " " + p[2], p[3].substring(p[3].lastIndexOf('/') + 1)); break;
                default:
            }
        }
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new FileInputStream(a[0]))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                entries.put(e.getName(), in.readAllBytes());
            }
        }
        for (Map.Entry<String, byte[]> e : entries.entrySet()) {
            if (!e.getKey().endsWith(".class")) continue;
            ClassReader cr = new ClassReader(e.getValue());
            String[] itf = cr.getInterfaces();
            String[] s = new String[itf.length + 1];
            s[0] = cr.getSuperName();
            System.arraycopy(itf, 0, s, 1, itf.length);
            supers.put(cr.getClassName(), s);
        }
        Remapper rm = new Remapper() {
            @Override public String map(String name) {
                String m = classes.get(name);
                if (m != null) return m;
                int i = name.indexOf('$');
                if (i > 0 && classes.containsKey(name.substring(0, i))) return classes.get(name.substring(0, i)) + name.substring(i);
                return name;
            }
            @Override public String mapMethodName(String owner, String name, String desc) {
                if (name.startsWith("<")) return name;
                String r = findMethod(owner, name, desc, new HashSet<>());
                return r != null ? r : name;
            }
            @Override public String mapFieldName(String owner, String name, String desc) {
                String r = findField(owner, name, new HashSet<>());
                return r != null ? r : name;
            }
        };
        int n = 0;
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(a[2]))) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                String name = e.getKey();
                byte[] data = e.getValue();
                if (name.endsWith(".class")) {
                    ClassReader cr = new ClassReader(data);
                    ClassWriter cw = new ClassWriter(0);
                    cr.accept(new ClassRemapper(cw, rm), 0);
                    data = cw.toByteArray();
                    name = rm.map(cr.getClassName()) + ".class";
                    n++;
                } else if (name.startsWith("META-INF/")) {
                    continue; // signatures no longer match
                }
                out.putNextEntry(new ZipEntry(name));
                out.write(data);
                out.closeEntry();
            }
        }
        System.out.println("remapped " + n + " classes");
    }

    static String findMethod(String owner, String name, String desc, Set<String> seen) {
        if (owner == null || !seen.add(owner)) return null;
        String r = methods.get(owner + "/" + name + " " + desc);
        if (r != null) return r;
        String[] s = supers.get(owner);
        if (s == null) return null;
        for (String p : s) {
            r = findMethod(p, name, desc, seen);
            if (r != null) return r;
        }
        return null;
    }

    static String findField(String owner, String name, Set<String> seen) {
        if (owner == null || !seen.add(owner)) return null;
        String r = fields.get(owner + "/" + name);
        if (r != null) return r;
        String[] s = supers.get(owner);
        if (s == null) return null;
        for (String p : s) {
            r = findField(p, name, seen);
            if (r != null) return r;
        }
        return null;
    }
}
