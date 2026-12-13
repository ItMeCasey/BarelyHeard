package com.itmecasey.barelyheard.script;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * Gives ModJS scripts a global {@code BarelyHeard}. ModJS is optional, so everything here goes through reflection; without it
 * nothing is loaded and nothing fails.
 */
public final class ModJsBridge {
    private static final Logger LOG = Logger.getLogger("barelyheard");

    private ModJsBridge() {
    }

    /** {@code api} makes the object for one script type. Returns whether ModJS was there to take it. */
    public static boolean install(Function<String, Object> api) {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider");
            Class<?> extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable");
            Method javaToJs = Class.forName("org.mozilla.javascript.Context")
                    .getMethod("javaToJS", Object.class, scriptable);
            Method put = Class.forName("org.mozilla.javascript.ScriptableObject")
                    .getMethod("putProperty", scriptable, String.class, Object.class);
            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getName().equals("install") && args != null && args.length == 3) {
                    String type = String.valueOf(args[0]);
                    // a reload builds a new scope; what the old one added goes with it
                    ScriptEvents.clear(type);
                    put.invoke(null, args[2], "BarelyHeard", javaToJs.invoke(null, api.apply(type), args[2]));
                    return null;
                }
                return switch (method.getName()) {
                    case "toString" -> "BarelyHeard binding";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            };
            Object binding = Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, handler);
            extra.getMethod("register", provider).invoke(null, binding);
            LOG.info("Barely Heard: ModJS scripts can use the BarelyHeard global");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warning("Barely Heard: could not add the BarelyHeard global to ModJS: " + e);
            return false;
        }
    }
}
