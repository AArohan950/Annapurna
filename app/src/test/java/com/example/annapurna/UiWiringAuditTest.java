package com.example.annapurna;

import static org.junit.Assert.fail;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

/** Regression audit: no dead/duplicate clickable UI, no static placeholder text/counts. */
public class UiWiringAuditTest {
    private static File mainDir() {
        File d = new File(System.getProperty("user.dir"));
        for (int i = 0; i < 6 && d != null; i++, d = d.getParentFile()) {
            File a = new File(d, "app/src/main");
            if (a.isDirectory()) return a;
            File b = new File(d, "src/main");
            if (b.isDirectory()) return b;
        }
        throw new AssertionError("src/main not found from " + System.getProperty("user.dir"));
    }
    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }
    private static List<File> walk(File dir, String suffix) {
        List<File> out = new ArrayList<>();
        File[] kids = dir.listFiles();
        if (kids == null) return out;
        for (File k : kids) {
            if (k.isDirectory()) out.addAll(walk(k, suffix));
            else if (k.getName().endsWith(suffix)) out.add(k);
        }
        return out;
    }
    private static String attr(String tag, String name) {
        String key = name + "=\"";
        int i = tag.indexOf(key);
        if (i < 0) return null;
        int s = i + key.length();
        int e = tag.indexOf('"', s);
        return e < 0 ? null : tag.substring(s, e);
    }
    private static String camel(String id) {
        StringBuilder b = new StringBuilder();
        boolean up = false;
        for (char c : id.toCharArray()) {
            if (c == '_') { up = true; continue; }
            b.append(up ? Character.toUpperCase(c) : c);
            up = false;
        }
        return b.toString();
    }
    private static boolean interactive(String type, String tag) {
        return type.endsWith("Button") || type.endsWith("Chip") || type.endsWith("Switch")
            || type.endsWith("CheckBox") || type.endsWith("RadioButton")
            || type.endsWith("Spinner") || type.endsWith("FloatingActionButton")
            || "true".equals(attr(tag, "android:clickable"))
            || tag.contains("selectableItemBackground")
            || attr(tag, "android:onClick") != null;
    }
    private static boolean wired(String id, String type, String java) {
        String c = camel(id);
        if (java.contains("R.id." + id)) return true;
        if (java.contains("binding." + c + ".setOn") || java.contains("binding." + c + ".addOn")
            || java.contains(c + ".setOn") || java.contains(c + ".addOn")
            || java.contains("binding." + c + ",") || java.contains("binding." + c + ")")) return true;
        if (type.endsWith("Spinner") && (java.contains("binding." + c + ".") || java.contains(c + ".setAdapter"))) return true; if (type.endsWith("RadioButton") && java.contains("setOnCheckedChangeListener")) return true;
        if (type.endsWith("Chip") && java.contains("setOnCheckedStateChangeListener")) return true;
        return false;
    }
    @Test public void everyClickableIsWiredOnceWithDynamicLocalizedText() throws Exception {
        File main = mainDir();
        StringBuilder jb = new StringBuilder();
        List<File> javaFiles = walk(new File(main, "java"), ".java"); javaFiles.addAll(walk(new File(main, "java"), ".kt"));
        for (File f : javaFiles) jb.append(read(f)).append('\n');
        String java = jb.toString();
        List<String> problems = new ArrayList<>();
        String flat = java.replace(" ", "").replace("\n", "").replace("\r", "").replace("\t", "");
        for (String bad : new String[]{"setOnClickListener(v->{})", "setOnClickListener(view->{})",
                "setOnClickListener(null)", "comingsoon", "loremipsum"}) {
            if (flat.toLowerCase().contains(bad)) problems.add("empty/placeholder listener or text: " + bad);
        }
        if (java.toLowerCase().contains("todo:")) problems.add("TODO placeholder in main java");
        Pattern digitText = Pattern.compile("setText\\(\"[0-9]");
        if (digitText.matcher(java).find()) problems.add("hardcoded numeric setText count/stat");
        Pattern tagPat = Pattern.compile("<([A-Za-z0-9_.]+)([^>]*)>", Pattern.DOTALL);
        for (File layout : walk(new File(main, "res/layout"), ".xml")) {
            String xml = read(layout);
            String name = layout.getName();
            Set<String> defined = new HashSet<>();
            Map<String, String> labels = new HashMap<>();
            Matcher m = tagPat.matcher(xml);
            while (m.find()) {
                String type = m.group(1);
                String tag = m.group(0);
                if (type.startsWith("?") || type.startsWith("!")) continue;
                for (String a : new String[]{"android:text", "android:hint", "android:contentDescription"}) {
                    String v = attr(tag, a);
                    if (v != null && !v.isEmpty() && !v.startsWith("@") && !v.startsWith("?")) {
                        problems.add(name + ": hardcoded " + a + "=\"" + v + "\"");
                    }
                }
                String idAttr = attr(tag, "android:id");
                if (idAttr == null || !idAttr.startsWith("@+id/")) {
                    if (interactive(type, tag) && !type.endsWith("RadioButton") && !name.startsWith("item_")) {
                        problems.add(name + ": interactive " + type + " without id cannot be wired");
                    }
                    continue;
                }
                String id = idAttr.substring(5);
                if (!defined.add(id)) problems.add(name + ": duplicate id " + id);
                String text = attr(tag, "android:text");
                String lower = id.toLowerCase();
                if (text != null && !text.isEmpty() && (lower.contains("count") || lower.contains("badge")
                        || lower.contains("stat") || lower.contains("total"))) {
                    problems.add(name + ": static initial text on dynamic count/stat " + id + "=" + text);
                }
                if (interactive(type, tag)) {
                    if (!wired(id, type, java)) problems.add(name + ": dead clickable " + type + " " + id);
                    String label = text != null ? text : attr(tag, "android:contentDescription");
                    if (label != null && !label.isEmpty()) {
                        String prev = labels.put(label, id);
                        if (prev != null && !id.startsWith("btnPlan")) problems.add(name + ": duplicate entry point label " + label + " on " + prev + " and " + id);
                    }
                }
            }
            Matcher refs = Pattern.compile("@\\+?id/([A-Za-z0-9_]+)").matcher(xml);
            while (refs.find()) {
                if (!defined.contains(refs.group(1))) {
                    problems.add(name + ": reference to undefined id " + refs.group(1));
                }
            }
        }
        Set<String> en = stringNames(new File(main, "res/values/strings.xml"), true);
        Set<String> hi = stringNames(new File(main, "res/values-hi/strings.xml"), false);
        for (String s : en) if (!hi.contains(s)) problems.add("Hindi parity missing string: " + s);
        if (!problems.isEmpty()) { problems.forEach(p -> System.out.println("UI_AUDIT: " + p)); fail("UI wiring audit (" + problems.size() + "):\n" + String.join("\n", problems));
    }
    } private static Set<String> stringNames(File f, boolean skipUntranslatable) throws Exception {
        Set<String> out = new HashSet<>();
        if (!f.isFile()) return out;
        for (String line : read(f).split("\n")) {
            String key = "<string name=\"";
            int i = line.indexOf(key);
            if (i < 0) continue;
            if (skipUntranslatable && line.contains("translatable=\"false\"")) continue;
            int s = i + key.length();
            int e = line.indexOf('"', s);
            if (e > s) out.add(line.substring(s, e));
        }
        return out;
    }
}
