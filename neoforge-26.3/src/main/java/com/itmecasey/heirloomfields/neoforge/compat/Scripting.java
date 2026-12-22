package com.itmecasey.heirloomfields.neoforge.compat;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloomfields.neoforge.FieldsEvents;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ModJS and KubeJS, both optional and reached without compiling against either. ModJS scripts get the {@code HeirloomFields}
 * global; with KubeJS installed a startup script puts the same API in {@code global.HeirloomFields}, and a server script
 * drops the listeners of the last load so that a reload does not stack them.
 */
public final class Scripting {
    private static final String KUBEJS = "kubejs";
    public static final FieldsApi API = new FieldsApi(KUBEJS);

    private Scripting() {
    }

    public static void install() {
        modJs();
        if (BarelyCoreMods.isLoaded("kubejs")) {
            writeKubeHelper(BarelyCoreMods.gameDir());
        }
    }

    /** Returns whether ModJS was there to take the global. */
    public static boolean modJs() {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider");
            Class<?> extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
            Class<?> context = Class.forName("org.mozilla.javascript.Context");
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable");
            Method javaToJs = context.getMethod("javaToJS", Object.class, scriptable);
            Method put = Class.forName("org.mozilla.javascript.ScriptableObject")
                    .getMethod("putProperty", scriptable, String.class, Object.class);
            InvocationHandler handler = (proxy, method, args) -> {
                switch (method.getName()) {
                    case "install" -> {
                        String type = String.valueOf(args[0]);
                        // the fields run on the server; client scripts get nothing to call
                        if (!type.equals("CLIENT")) {
                            FieldsEvents.clear(type);
                            put.invoke(null, args[2], "HeirloomFields", javaToJs.invoke(null, new FieldsApi(type), args[2]));
                        }
                        return null;
                    }
                    case "toString" -> {
                        return "Heirloom Fields binding";
                    }
                    case "hashCode" -> {
                        return System.identityHashCode(proxy);
                    }
                    case "equals" -> {
                        return proxy == args[0];
                    }
                    default -> {
                        return null;
                    }
                }
            };
            Object binding = Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, handler);
            extra.getMethod("register", provider).invoke(null, binding);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            System.out.println("Heirloom Fields: could not add the HeirloomFields global to ModJS: " + e);
            return false;
        }
    }

    /** Called by the KubeJS startup helper. */
    public static void startupScriptsLoading() {
        FieldsEvents.startupScriptsLoading(KUBEJS);
    }

    /** Called by the KubeJS server helper, ahead of every other server script. */
    public static void serverScriptsLoading() {
        FieldsEvents.serverScriptsLoading(KUBEJS);
    }

    /** Never overwrites a file that is already there. */
    public static void writeKubeHelper(Path gameDir) {
        String scripting = "Java.loadClass('" + Scripting.class.getName() + "')";
        write(gameDir, "startup_scripts", scripting + ".startupScriptsLoading()\n"
                + "global.HeirloomFields = " + scripting + ".API\n");
        // the high priority runs it before the scripts that register listeners
        write(gameDir, "server_scripts", scripting + ".serverScriptsLoading()\n");
    }

    private static void write(Path gameDir, String folder, String script) {
        Path file = gameDir.resolve("kubejs").resolve(folder).resolve("heirloomfields.js");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "// priority: 1000000\n// Written by Heirloom Fields; never overwritten.\n" + script,
                        StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            System.out.println("Heirloom Fields: could not write the KubeJS helper script: " + e);
        }
    }
}
