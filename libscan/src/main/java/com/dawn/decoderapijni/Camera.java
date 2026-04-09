package com.dawn.decoderapijni;

import android.util.Log;

import java.io.File;

public abstract class Camera {
    public abstract void cameraOpen(int cameraId, int width, int height);
    public abstract int cameraClose();
    public abstract void cameraStart();
    public abstract void cameraStop();

    protected boolean imageShortcutIsEnable = false;

    Camera() {
        imageShortcutIsEnable = new File("/dev/mem_nls").exists();
        Log.i("ScanJni/Camera", "Image shortcut: "+(imageShortcutIsEnable?"enable":"disable"));
    }
}
