package com.mineways.plugin;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** 原生插件调用客户端：绑定 :plugin 进程的 {@link PluginProcessService}，单次调用超时 300 秒。 */
public final class PluginNative {

    private static final ExecutorService POOL = Executors.newCachedThreadPool();

    private PluginNative() {
    }

    public static String call(Context ctx, String pluginId, String method, String args) {
        final Context app = ctx.getApplicationContext();
        final CountDownLatch latch = new CountDownLatch(1);
        final IPluginHost[] holder = new IPluginHost[1];
        ServiceConnection conn = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                holder[0] = IPluginHost.Stub.asInterface(service);
                latch.countDown();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
            }
        };
        try {
            Intent i = new Intent(app, PluginProcessService.class);
            i.putExtra(PluginProcessService.EXTRA_ID, pluginId);
            boolean ok = app.bindService(i, conn, Context.BIND_AUTO_CREATE);
            if (!ok) return "ERROR: bind failed";
            if (!latch.await(30, TimeUnit.SECONDS) || holder[0] == null) {
                try { app.unbindService(conn); } catch (Throwable ignored) {}
                return "ERROR: timeout connecting :plugin";
            }
            Future<String> f = POOL.submit(() -> {
                try {
                    return holder[0].invoke(method, args);
                } catch (Throwable t) {
                    return "ERROR: " + t.getClass().getSimpleName() + ": " + t.getMessage();
                }
            });
            String r = f.get(300, TimeUnit.SECONDS);
            return r == null ? "" : r;
        } catch (Throwable t) {
            return "ERROR: " + t.getMessage();
        } finally {
            try { app.unbindService(conn); } catch (Throwable ignored) {}
        }
    }
}
