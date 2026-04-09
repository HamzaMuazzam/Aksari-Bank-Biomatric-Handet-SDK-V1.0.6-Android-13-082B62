package com.dawn.decoderapijni;

import android.graphics.SurfaceTexture;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.util.Log;

import androidx.annotation.NonNull;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class Api1PreviewByOpenCamera extends Camera {

    private static final String TAG = "ScanJni_" + Api1PreviewByOpenCamera.class.getCanonicalName();

    private static android.hardware.Camera mCamera;

    private static class CameraReadyWatcher {
        public boolean ready = false;
    }

    private static class OpenApiWatcher {
        public android.hardware.Camera camera = null;
    }

    private final CameraReadyWatcher mReadyWatcher = new CameraReadyWatcher();
    private final OpenApiWatcher mOpenApiWatcher = new OpenApiWatcher();

    private final HandlerThread frameThread = new HandlerThread("Frame Thread");
    private Handler frameThreadHandler;
    private final static int MSG_OPEN = 0X1612;

    public Api1PreviewByOpenCamera() {
        // 由于依附于长期存在的Api1PreviewByOpenCamera对象，frameThread线程目前并不需要显式销毁。
        frameThread.start();
        frameThreadHandler = new Handler(frameThread.getLooper(), new Handler.Callback() {
            @Override
            public boolean handleMessage(@NonNull Message message) {
                if (message.what == MSG_OPEN) {
                    Log.i(TAG, "MSG_OPEN");
                    try {
                        synchronized (mOpenApiWatcher) {
                            Method openMethod = Class.forName("android.hardware.Camera").getMethod("openLegacy", int.class, int.class);
                            // 通过反射接口，配置使用HAL1
                            mOpenApiWatcher.camera = (android.hardware.Camera) openMethod.invoke(null, message.arg1, 0X100);
                            mOpenApiWatcher.notify();
                        }
                    } catch (ClassNotFoundException | InvocationTargetException | NoSuchMethodException | IllegalAccessException e) {
                        e.printStackTrace();
                    }
                    return true;
                }
                return false;
            }
        });
    }

    public void cameraInit() {
        Log.i(TAG, "cameraInit");
    }

    public void cameraOpen(int port, int width, int height) {
        open(port, width, height);
    }

    public synchronized boolean open(int port, int width, int height) {
        if (mCamera != null) return true;

        Log.i(TAG, "open");

        /**
         * 帧回调会在调用Camera.open接口的线程中被调用，详见Camera.open的官网文档。由于不能卡住后续帧回调的notify，
         * 同时为了减轻主线程的压力，这里特别开了一个工作线程来调用Camera.open，让所有camera回调可以跑到这个工作线程中。
         */
        Message.obtain(frameThreadHandler, MSG_OPEN, port, 0).sendToTarget();
        try {
            synchronized (mOpenApiWatcher) {
                mOpenApiWatcher.wait(1000);
                if (mOpenApiWatcher.camera != null) {
                    mCamera = mOpenApiWatcher.camera;
                }
            }
            if (mCamera != null) {
                mCamera.setErrorCallback(new android.hardware.Camera.ErrorCallback() {
                    @Override
                    public void onError(int i, android.hardware.Camera camera) {
                        Log.e(TAG, "onError: " + i);
                        // 发现有的平台会误报错误，这里暂时先不关闭camera。
//                    cameraClose();
                    }
                });
                android.hardware.Camera.Parameters params = mCamera.getParameters();
                params.setPreviewSize(width, height);// 设置外形尺寸
                params.set("rdi-mode", "enable");
                mCamera.setParameters(params);
                SurfaceTexture surfaceTexture = new SurfaceTexture(10);
                mCamera.setPreviewTexture(surfaceTexture);
                mCamera.setPreviewCallback(new ScanPreviewCallback());
                if (_start()) {
                    synchronized (mReadyWatcher) {
                        mReadyWatcher.ready = false;
                        mReadyWatcher.wait(2000);
                        return mReadyWatcher.ready;
                    }
                } else {
                    Log.e(TAG, "Failed to start!");
                }
            } else {
                Log.e(TAG, "Failed to open!");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        cameraClose();
        return false;
    }

    public synchronized int cameraClose() {
        Log.i(TAG, "cameraClose");
        if (mCamera != null) {
            mCamera.stopPreview();
            mCamera.setPreviewCallback(null);
            mCamera.release();
            mCamera = null;
            synchronized (mOpenApiWatcher) {
                mOpenApiWatcher.camera = null;
            }
        }
        return 0;
    }

    public void cameraStart() {
        start();
    }

    public synchronized boolean start() {
        return true;
    }

    private boolean _start() {
        if (mCamera == null) {
            return false;
        }
        Log.i(TAG, "_start");
        mCamera.startPreview();
        return true;
    }

    public void cameraStop() {
        stop();
    }

    public synchronized boolean stop() {
        return true;
    }

    private boolean _stop() {
        if (mCamera == null) {
            return false;
        }
        Log.i(TAG, "_stop");
        mCamera.stopPreview();
        return true;
    }

    public class ScanPreviewCallback implements android.hardware.Camera.PreviewCallback {

        @Override
        public void onPreviewFrame(byte[] data, android.hardware.Camera camera) {
            synchronized (mReadyWatcher) {
                if (!mReadyWatcher.ready) {
                    mReadyWatcher.ready = true;
                    mReadyWatcher.notify();
                }
            }
            android.hardware.Camera.Size size = camera.getParameters().getPreviewSize();
            Log.i(TAG, "[onPreviewFrame]" + size.width + "*" + size.height + ", bufsize: " + data.length);
            // 不采用/dev/mem_nls传图，才能打开下面送图操作
            if (!imageShortcutIsEnable) {
                SoftEngine.getInstance().setDecodeImage(data);
            }
        }
    }

}
