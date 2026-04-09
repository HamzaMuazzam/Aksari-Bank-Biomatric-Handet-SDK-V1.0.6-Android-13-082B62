package com.dawn.decoderapijni;

import android.annotation.SuppressLint;
import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import androidx.annotation.NonNull;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

public class ScanCamera2 extends Camera {

    private static final String TAG = "ScanJni/ScanCamera2";
    // 系统摄像头管理器对象
    private final CameraManager mCameraManager;

    private static class DeviceWrap {
        public CameraDevice device = null;
        // 照相机预览数据帧的接收者
        public ImageReader reader = null;
    }

    // 当前打开的摄像头对象
    private final DeviceWrap mCameraDevice = new DeviceWrap();

    private static class SessionWrap {
        public CameraCaptureSession session = null;
    }

    // 摄像头会话，用于向摄像头发送预览和拍照请求
    private final SessionWrap mCameraCaptureSession = new SessionWrap();

    // 摄像头预览请求
    private CaptureRequest mPreviewRequest = null;

    // 后台工作线程
    HandlerThread mBackgroundThread;

    // 可以用于向后台线程和主线程发送消息的 Handler
    private final Handler mBackgroundHandler;

    public int mPreviewFormat;

    // startpreview后是否保留session反复使用
    private boolean sessionIsKeeped;

    public ScanCamera2(Context context, int previewFormat) {
        Log.d(TAG, "New instance ....");
        mCameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        mPreviewFormat = previewFormat;
        // 创建后台工作线程，初始化可以用于向后台线程发送消息的 Handler
        mBackgroundThread = new HandlerThread("ScanCamera2");
        mBackgroundThread.start();
        mBackgroundHandler = new Handler(mBackgroundThread.getLooper());
        sessionIsKeeped = true;
        Log.d(TAG, "ScanCamera2 sessionIsKeeped " + sessionIsKeeped);
    }

    private final ImageReader.OnImageAvailableListener onImage = new ImageReader.OnImageAvailableListener() {
        @Override
        public void onImageAvailable(ImageReader reader) {
            // 无论是否从这里取图，都要保留这里获取图片的操作。否则，预览操作会出现异常。
            Image image = reader.acquireLatestImage();
            if (image == null) {
                return;
            }

            // 不采用/dev/mem_nls传图，才能打开下面送图操作
            if (!imageShortcutIsEnable) {
                ByteBuffer yBuffer = image.getPlanes()[0].getBuffer();     // Y 通道，对应 planes[0]，size = width * height，pixelStride = 1
                byte[] buf = new byte[yBuffer.remaining()];
                yBuffer.get(buf);
                Log.i(TAG,"++++++++++++++++ onPreviewFrame ++++++++++  bufsize : "+ buf.length);
                SoftEngine.getInstance().setDecodeImage(buf);
            }
            image.close();
        }
    };

    CameraDevice.StateCallback cameraStateCallback = new CameraDevice.StateCallback() {
        @Override
        public void onOpened(CameraDevice camera) {
            Log.i(TAG,"CameraStateCallback: Camera Open Success");
            synchronized (mCameraDevice) {
                // 保存当前打开的摄像头对象
                mCameraDevice.device = camera;
                mCameraDevice.notify();
            }
        }

        @Override
        public void onDisconnected(CameraDevice camera) {
            Log.i(TAG,"CameraStateCallback: Camera disconnect");
            synchronized (mCameraCaptureSession) {
                mCameraCaptureSession.session = null;
            }
        }

        @Override
        public void onError(CameraDevice camera, int error) {
            Log.e(TAG,"CameraStateCallback: Camera state error: " + error);
        }

        @Override
        public void onClosed(@NonNull CameraDevice camera) {
            Log.i(TAG,"CameraStateCallback: onClosed");
            synchronized (mCameraDevice) {
                mCameraDevice.notify();
            }
        }
    };

    public void cameraOpen(int cameraId, int width, int height) {
        open(cameraId, width, height);
    }

    @SuppressLint("MissingPermission")
    public boolean open(int cameraId, int width, int height) {
        Log.i(TAG, "cameraOpen " + cameraId + ", Resolution = " + width + " * " + height + ", mPreviewFormat: " + mPreviewFormat);
        try {
            // 打开指定摄像头。第一个参数表示要打开摄像机ID，第二个参数传入相机状态变化的回调接口，第三个参数用来确定相机状态变化的回调接口是在哪个线程执行，为 null 的话就在当前线程执行。
            mCameraManager.openCamera(""+cameraId, cameraStateCallback, mBackgroundHandler);
            CaptureRequest.Builder builder = null;
            synchronized (mCameraDevice) {
                // 等待 Camera 预览准备完毕
                Log.i(TAG, "Camera wait ready");
                if (mCameraDevice.device == null) {
                    mCameraDevice.wait(1000);
                }
                if (mCameraDevice.device != null) {
                    builder = mCameraDevice.device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                    mCameraDevice.reader = ImageReader.newInstance(width, height, mPreviewFormat, 4);
                    // 注册 ImageReade r的监听事件，当有图像流数据可用时会回调 onImageAvailable 方法，它的参数就是预览帧数据，可以对这帧数据进行处理。第二个参数指定回调的执行线程，我们通过后台线程执行回调
                    mCameraDevice.reader.setOnImageAvailableListener(onImage, mBackgroundHandler);
                    // 添加输出到 ImageReader 的 surface。然后我们就可以从 ImageReader 中获取预览数据流了。
                    builder.addTarget(mCameraDevice.reader.getSurface());
                }
            }
            if (builder!=null) {
                builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
                builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_CANCEL);
                builder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_OFF);
                builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
                builder.set(CaptureRequest.STATISTICS_FACE_DETECT_MODE, CaptureRequest.STATISTICS_FACE_DETECT_MODE_OFF);
                builder.set(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF);
                builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
                builder.set(CaptureRequest.CONTROL_EFFECT_MODE, CaptureRequest.CONTROL_EFFECT_MODE_OFF);
                mPreviewRequest = builder.build();
                return true;
            }
        } catch (CameraAccessException | InterruptedException e) {
            e.printStackTrace();
        }
        return false;
    }

    public int cameraClose() {
        Log.i(TAG,"cameraClose ....");
        synchronized (mCameraDevice) {
            if (mCameraDevice.device!=null) {
                Log.i(TAG,"Close camera");
                mCameraDevice.device.close();
                try {
                    mCameraDevice.wait(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                mCameraDevice.device = null;
            }
            if (mCameraDevice.reader != null) {
                Log.i(TAG, "Close ImageReader");
                mCameraDevice.reader.close();
                mCameraDevice.reader = null;
            }
        }
        // 调用CameraDevice.close后再调用CameraCaptureSession.close，避免mtk平台CameraCaptureSession.close后hal层自动重开预览流。
        synchronized (mCameraCaptureSession) {
            if (mCameraCaptureSession.session != null) {
                Log.i(TAG, "About to close camera session");
                // 也可以只用close来停止预览，效果与stopRepeating相同，会等待已开始流程的帧跑完。
                mCameraCaptureSession.session.close();
                try {
                /*
                  阻塞到session完成close，或者超时。开始休眠前已经锁定了mCameraCaptureSession，session回调中的
                  notify一定会在wait开始后才被调用，不会造成不必要的等待。
                 */
                    mCameraCaptureSession.wait(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
        return 0;
    }

    private final AtomicBoolean previewIsStart = new AtomicBoolean(false);
    private final Object stopPreviewLock = new Object();

    private final CameraCaptureSession.StateCallback sessionStateCallback
            = new CameraCaptureSession.StateCallback() {
        @Override
        public void onConfigured(CameraCaptureSession cameraCaptureSession) {
            // 当会话配置好时，开始发送预览请求
            Log.i(TAG, "SessionStateCallback: Configured Success");
            synchronized (mCameraCaptureSession) {
                mCameraCaptureSession.session = cameraCaptureSession;
                mCameraCaptureSession.notify();
            }
        }

        @Override
        public void onConfigureFailed(CameraCaptureSession cameraCaptureSession) {
            Log.e(TAG,"SessionStateCallback: Configure Failed");
            cameraCaptureSession.close();
        }

        @Override
        public void onClosed(@NonNull CameraCaptureSession session) {
            super.onClosed(session);
            Log.i(TAG, "SessionStateCallback: onClosed");
            synchronized (mCameraCaptureSession) {
                mCameraCaptureSession.session = null;
            }
        }

        @Override
        public void onReady(@NonNull CameraCaptureSession session) {
            super.onReady(session);
            Log.i(TAG, "SessionStateCallback: onReady");
            previewIsStart.set(false);
            synchronized (stopPreviewLock) {
                stopPreviewLock.notify();
            }
        }

        @Override
        public void onActive(@NonNull CameraCaptureSession session) {
            super.onActive(session);
            Log.i(TAG, "SessionStateCallback: onActive");
            previewIsStart.set(true);
        }
    };

    public void cameraStart() {
        start();
    }

    public boolean start() {
        boolean needCreateSession = true;
        synchronized (mCameraCaptureSession) {
            if (sessionIsKeeped && mCameraCaptureSession.session != null) {
                needCreateSession = false;
            } else {
                mCameraCaptureSession.session = null;
            }
        }
        if (needCreateSession) {
            synchronized (mCameraDevice) {
                if (mCameraDevice.device == null) {
                    Log.e(TAG, "cameraStart: camera open is not success");
                    return false;
                }
                Log.i(TAG, "cameraStart: createCaptureSession");
                try {
                    mCameraDevice.device.createCaptureSession(
                            Collections.singletonList(mCameraDevice.reader.getSurface()), sessionStateCallback,
                            mBackgroundHandler);
                } catch (CameraAccessException e) {
                    e.printStackTrace();
                    cameraClose();
                    return false;
                }
            }
        }
        synchronized (mCameraCaptureSession) {
            // 上面的create操作可能已经完成。需要先检查一下是否已赋值，避免不必要的等待。
            if (mCameraCaptureSession.session == null) {
                try {
                    mCameraCaptureSession.wait(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
            if (mCameraCaptureSession.session != null) {
                Log.i(TAG, "cameraStart: setRepeatingRequest");
                try {
                    mCameraCaptureSession.session.setRepeatingRequest(mPreviewRequest,
                            null, mBackgroundHandler);
                    return true;
                } catch (CameraAccessException e) {
                    e.printStackTrace();
                }
            }
        }
        return false;
    }

    public void cameraStop() {
        synchronized (mCameraCaptureSession) {
            if (mCameraCaptureSession.session==null) {
                Log.e(TAG, "Session is close!");
                return;
            }
            try {
                Log.i(TAG, "cameraStop: stopRepeating");
                mCameraCaptureSession.session.stopRepeating();
                // 测试有几率出现关闭 camera 会卡住五六秒的现象，添加 mCameraCaptureSession.abortCaptures() 解决该问题
                Log.i(TAG, "cameraStop: abortCaptures");
                mCameraCaptureSession.session.abortCaptures();
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (!sessionIsKeeped) {
                Log.i(TAG, "About to close camera session");
                // 也可以只用close来停止预览，效果与stopRepeating相同，会等待已开始流程的帧跑完。
                mCameraCaptureSession.session.close();
                try {
                /*
                  阻塞到session完成close，或者超时。开始休眠前已经锁定了mCameraCaptureSession，session回调中的
                  notify一定会在wait开始后才被调用，不会造成不必要的等待。
                 */
                    mCameraCaptureSession.wait(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
        // 等待SessionStateCallback.onReady被回调，以保证此方法退出后，模组可以安全地停止预览流。
        if (sessionIsKeeped) {
            synchronized (stopPreviewLock) {
                if (previewIsStart.get()) {
                    try {
                        stopPreviewLock.wait(1000);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}
