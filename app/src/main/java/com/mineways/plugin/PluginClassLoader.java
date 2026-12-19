package com.mineways.plugin;

/** 运行时拦截：拒绝加载宿主包（即使静态扫描漏了，插件也加载不到宿主类）。 */
public final class PluginClassLoader extends dalvik.system.DexClassLoader {

    public PluginClassLoader(String dexPath, String optimizedDirectory, String librarySearchPath, ClassLoader parent) {
        super(dexPath, optimizedDirectory, librarySearchPath, parent);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (name != null && (name.startsWith("com.mineways.") || name.startsWith("com.mineways/"))) {
            throw new ClassNotFoundException("blocked by plugin classloader: " + name);
        }
        return super.loadClass(name, resolve);
    }
}
