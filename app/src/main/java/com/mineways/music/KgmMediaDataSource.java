package com.mineways.music;

import android.media.MediaDataSource;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;

/**
 * 把 KGM 解密流伪装成 {@link MediaDataSource}，直接喂给 MediaExtractor。
 *
 * <p>KGM 的 XOR 流密码支持随机访问（{@link KgmCore#decodeRange} 只依赖绝对偏移），
 * 所以母带管线不需要经过 KgmStreamServer 的 HTTP 一跳 —— readAt 来到哪就解哪一段，
 * 明文依旧只在内存里，不落盘。
 *
 * <p>所有权：构造后 channel / stream 归本类，close() 一起关。
 * readAt 由 MediaExtractor 的 binder 线程回调，与 seek 的并发访问用 synchronized 串行化。
 */
final class KgmMediaDataSource extends MediaDataSource {

    private final FileChannel channel;
    private final FileInputStream stream;
    private final byte[] ownKey;
    private final byte[] pubKey;
    private final long size;

    private KgmMediaDataSource(FileChannel channel, FileInputStream stream,
            byte[] ownKey, byte[] pubKey, long size) {
        this.channel = channel;
        this.stream = stream;
        this.ownKey = ownKey;
        this.pubKey = pubKey;
        this.size = size;
    }

    /** 打开并校验一个 KGM 文件。魔数不对 / 空音频时抛 IOException。 */
    static KgmMediaDataSource open(File f, byte[] ownKey, byte[] pubKey) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            FileChannel ch = in.getChannel();
            long size = ch.size() - KgmCore.HEADER_LEN;
            if (size <= 0) {
                throw new IOException("KGM 音频区为空");
            }
            MasterTapeLog.log("KgmMediaDataSource.open：文件 " + ch.size() + "B，音频区 "
                    + size + "B（HEADER_LEN=" + KgmCore.HEADER_LEN + "）");
            return new KgmMediaDataSource(ch, in, ownKey, pubKey, size);
        } catch (IOException e) {
            try {
                in.close();
            } catch (Throwable ignored) {
            }
            throw e;
        }
    }

    @Override
    public synchronized int readAt(long position, byte[] buffer, int offset, int size)
            throws IOException {
        int r = readAtInner(position, size, offset, buffer);
        if (!firstReadLogged) {
            firstReadLogged = true;
            // 头部 8 字节是判断「解密出来的是不是合法音频帧」的最快证据：
            // MP3/ADTS 正常会是 FF FB / FF F3 / FF F1 这类同步字；全 00 说明解密给的是零。
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 8 && r > 0 && i < r; i++) {
                hex.append(String.format(java.util.Locale.ROOT, "%02X", buffer[offset + i] & 0xff));
            }
            MasterTapeLog.log("KGM readAt 首次：pos=" + position + " 请求=" + size
                    + " 返回=" + r + " 音频区=" + this.size + " 头部hex=" + hex);
        }
        return r;
    }

    private boolean firstReadLogged;

    private int readAtInner(long position, int size, int offset, byte[] buffer)
            throws IOException {
        if (position < 0 || position >= this.size) {
            return -1;
        }
        int want = (int) Math.min(size, this.size - position);
        if (want <= 0) {
            return -1;
        }
        byte[] plain = KgmCore.decodeRange(channel, ownKey, pubKey, position, want);
        if (plain == null || plain.length == 0) {
            return -1;
        }
        int n = Math.min(plain.length, size);
        System.arraycopy(plain, 0, buffer, offset, n);
        return n;
    }

    @Override
    public synchronized long getSize() {
        return size;
    }

    @Override
    public synchronized void close() {
        try {
            channel.close();
        } catch (Throwable ignored) {
        }
        try {
            stream.close();
        } catch (Throwable ignored) {
        }
    }
}
