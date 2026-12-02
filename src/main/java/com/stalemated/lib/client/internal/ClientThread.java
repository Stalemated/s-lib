package com.stalemated.lib.client.internal;

import net.minecraft.client.Minecraft;

public final class ClientThread {

    private ClientThread() {}

    public static void execute(Runnable task) {
        Minecraft.getInstance().execute(task);
    }
}
