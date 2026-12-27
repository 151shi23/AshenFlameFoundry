package com.mineways.plugin;

/**
 * 原生 UI 插件的 dex 类加载器（运行在主进程，仅用于构建接管页面 View 树）。
 *
 * <p>规则：
 * <ul>
 *   <li>{@code aff.api.*} 强制由宿主父加载器加载 —— 保证插件实现的 {@code NativePage} 与宿主是同一个 Class。</li>
 *   <li>禁止插件直接引用 {@code com.mineways.*} 宿主内部类（与 {@link PluginClassLoader} 一致）；
 *       宿主能力统一通过 {@code aff.api.NativeBridge} 受权限复核地调用。</li>
 *   <li>其余类先 parent 后自身 dex（系统 android.* / androidx.* / org.json.* 等与宿主共用同一运行时类）。</li>
 * </ul>
 */
public final class NativePageClassLoader extends dalvik.system.DexClassLoader {

    public NativePageClassLoader(String dexPath, String optimizedDirectory, String librarySearchPath,
                                 ClassLoader parent) {
        super(dexPath, optimizedDirectory, librarySearchPath, parent);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (name != null) {
            if (name.startsWith("aff.api.")) {
                return super.loadClass(name, resolve);
            }
            if (name.startsWith("com.mineways.")) {
                throw new ClassNotFoundException("blocked by native page classloader: " + name);
            }
        }
        return super.loadClass(name, resolve);
    }
}
