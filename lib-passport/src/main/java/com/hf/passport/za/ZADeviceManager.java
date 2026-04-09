package com.hf.passport.za;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;

import com.za.finger.MosaicAlgo;
import com.za.finger.ZAAPI;

import java.util.ArrayList;
import java.util.List;

/**
 * Author: rocks
 * Date: 3/26/2025
 */
public class ZADeviceManager {
    private ZAAPI za = new ZAAPI();

    private InputThread mInputThread;
    private boolean startInput;
    private final List<ImageCallback> mInputCallback;

    public interface ImageCallback {
        void onImageReceived(Bitmap bitmap);

        void onError(String message);
    }

    public interface InitCallback {
        void onSuccess();

        void onError(String message);
    }

    public ZADeviceManager() {
        mInputCallback = new ArrayList<>();
    }

    public void release() {
        closeDevice();
        stopInput();
        stopInputThread();
    }

    // 打开设备
    public void openDevice(Context context, InitCallback callback) {
        int ret = za.opendevice(context);
        if (ret == 1) {
            startInput();
            callback.onSuccess();
        } else {
            callback.onError("打开设备失败");
        }
    }

    // 关闭设备
    public void closeDevice() {
        try {
            za.closedevice();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void startInput() {
        if (null == mInputThread) {
            startInputThread();
        }
        startInput = true;
    }

    public void stopInput() {
        startInput = false;
    }

    public void addInputCallback(ImageCallback callback) {
        if (!mInputCallback.contains(callback)) {
            mInputCallback.add(callback);
        }
    }

    public void removeInputCallback(ImageCallback callback) {
        mInputCallback.remove(callback);
    }

    private void startInputThread() {
        mInputThread = new InputThread();
        mInputThread.start();
    }

    private void stopInputThread() {
        if (null != mInputThread && !mInputThread.isInterrupted()) {
            mInputThread.interrupt();
        }
    }

    private class InputThread extends Thread {
        private boolean isInterrupt;

        @Override
        public void run() {
            try {
                byte[] mrzimage = new byte[312 * 232 * 6];
                int[] mrz_w = new int[1];
                int[] mrz_h = new int[1];
                int mode = 0;
                byte[] ab_buffer = new byte[4 * 1024];
                int[] destWidth = new int[1];
                int[] destHeight = new int[1];
                byte[] dest_buffer = null;
                long currentTimeMillis;
                int count = 0;

                while (!isInterrupt) {
                    try {
                        int ret = 0;
                        if (mode == 0)
                            ret = za.readimage(0, mrzimage, mrz_w, mrz_h);
                        if (ret != 1) {
                            for (ImageCallback callback : mInputCallback) {
                                callback.onError("读取异常0");
                            }
                            break;
                        }

                        ret = za.readpara(ab_buffer);
                        if (ret != 1) {
                            for (ImageCallback callback : mInputCallback) {
                                callback.onError("读取异常1");
                            }
                            break;
                        }
                        ret = MosaicAlgo.InitDistortion(ab_buffer);
                        if (ret != 1) {
                            for (ImageCallback callback : mInputCallback) {
                                callback.onError("读取异常2");
                            }
                            continue;
                        }

                        //暂时拼接后的图像长宽是固定的,但为了更好的兼容,还是先读取一下
                        ret = MosaicAlgo.ImageMosaic(mrzimage, null, destWidth, destHeight);
                        if (ret != 1) {
                            for (ImageCallback callback : mInputCallback) {
                                callback.onError("读取异常3");
                            }
                            continue;
                        }

                        dest_buffer = new byte[destWidth[0] * destHeight[0]];
                        ret = MosaicAlgo.ImageMosaic(mrzimage, dest_buffer, destWidth, destHeight);
                        if (ret != 1) {
                            for (ImageCallback callback : mInputCallback) {
                                callback.onError("读取异常4");
                            }
                            continue;
                        }

                        if (!mInputCallback.isEmpty() && startInput) {
                            Bitmap bitmap = createBitmap(dest_buffer, destWidth[0], destHeight[0]);
                            if (bitmap != null) {
                                for (ImageCallback callback : mInputCallback) {
                                    callback.onImageReceived(bitmap);
                                }
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException ignore) {
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public void interrupt() {
            isInterrupt = true;
            super.interrupt();
        }
    }

    private Bitmap createBitmap(byte[] image, int width, int height) {
        try {
            if (width == 0) return null;
            if (height == 0) return null;
            int[] RGBbits = new int[width * height];

            for (int i = 0; i < width * height; i++) {
                int v;
                int red = 0;
                if (image != null) v = image[i] & 0xff;
                else v = 0;

                red = v;
                RGBbits[i] = Color.argb(255, red, v, v);
            }
            return Bitmap.createBitmap(RGBbits, width, height, Bitmap.Config.ARGB_8888);
        } catch (Exception ignore) {
            return null;
        }
    }
}
