package com.dawn.decoderapijni;

import android.graphics.SurfaceTexture;
import android.util.Log;
import android.view.SurfaceHolder;

public class ScanCamera extends Camera {

    private static final String TAG = ScanCamera.class.getCanonicalName();

    private static ScanCamera mInstance;
    private static android.hardware.Camera mCamera;

    private SurfaceHolder mSurfaceHolder;
    private SurfaceTexture mSurfaceTexture;

    public ScanCamera() {
    }

    public static ScanCamera getInstance() {

        Log.d(TAG, "Camera getInstance .... ");
        if (mInstance == null) {
            mInstance = new ScanCamera();
        }
        return mInstance;
    }


    protected int cameraCheckFacing(final int facing) {

        final int cameraCount = android.hardware.Camera.getNumberOfCameras();
        android.hardware.Camera.CameraInfo info = new android.hardware.Camera.CameraInfo();
        Log.d(TAG, "Camera num: " + cameraCount);
        for (int i = 0; i < cameraCount; i++) {
            android.hardware.Camera.getCameraInfo(i, info);
            if (facing == info.facing) {
                return 0;
            }
        }

        return -2;
    }

    public void cameraInit() {
        Log.i(TAG, " cameraInit ++++++++++++++");
    }

    public void cameraOpen(int port, int width, int height) {
        open(port, width, height);
    }

    public synchronized boolean open(int port, int width, int height) {
        if (mCamera != null) return false;

//        if(cameraCheckFacing(port) != 0){
//            Log.i(TAG,"检测摄像头失败 ++++++++++++++");
//            return;
//        }

        Log.i(TAG, "检测摄像头成功 初始化摄像头 ++++++++++++++");

        try {
            mCamera = android.hardware.Camera.open(port);// 打开后置摄像头  openLegacy 指定版本
            mCamera.setErrorCallback(new android.hardware.Camera.ErrorCallback() {
                @Override
                public void onError(int i, android.hardware.Camera camera) {
                    Log.e(TAG, "onError: "+i);
                    cameraClose();
                }
            });
            android.hardware.Camera.Parameters params = mCamera.getParameters();
            //params.setPreviewSize(width, height);// 设置外形尺寸
            mCamera.setParameters(params);
            mSurfaceTexture = new SurfaceTexture(10);
            mCamera.setPreviewTexture(mSurfaceTexture);
            mCamera.setPreviewCallback(new ScanPreviewCallback());
            return true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        cameraClose();
        return false;
    }

    public synchronized int cameraClose() {
        if (mCamera != null) {
            mCamera.stopPreview();
            mCamera.setPreviewCallback(null);
            mCamera.release();
            mCamera = null;
        }
        return 0;
    }

    public void cameraStart() {
        start();
    }

    public synchronized boolean start() {
        if (mCamera == null)
            return false;
        Log.i(TAG, "cameraStart ++++++++++++++");
        try {
            mCamera.startPreview();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        cameraClose();
        return false;
    }

    public void cameraStop() {
        stop();
    }

    public synchronized boolean stop() {
        if (mCamera == null) {
            return false;
        }
        Log.i(TAG, "cameraStop ++++++++++++++");
        try {
            mCamera.stopPreview();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        cameraClose();
        return false;
    }

    public void cameraSetSurfaceHolder(SurfaceHolder surfaceHolder) {
        mSurfaceHolder = surfaceHolder;
    }

    public class ScanPreviewCallback implements android.hardware.Camera.PreviewCallback {

        @Override
        public void onPreviewFrame(byte[] data, android.hardware.Camera camera) {

            android.hardware.Camera.Size size = camera.getParameters().getPreviewSize();
            Log.i(TAG, "++++++++++++++++onPreviewFrame++++++++++  " + size.height + "  " + size.width + "bufsize : " + data.length);
            // 不采用/dev/mem_nls传图，才能打开下面送图操作
            if (!imageShortcutIsEnable) {
                SoftEngine.getInstance().setDecodeImage(data);
            }
        }
    }

}
