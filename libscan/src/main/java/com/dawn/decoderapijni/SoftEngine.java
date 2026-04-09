package com.dawn.decoderapijni;

import android.content.Context;
import android.graphics.ImageFormat;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * SoftEngine 解码引擎类
 * <p>
 * 主要包括解码库相关的初始化、开始扫码、停止扫码、码制设置等功能。此类的代码建议保持原样，不要修改。
 * Include the initialization/StartScan/StopScan/CodeSetting and other functions related to
 * the decoding library. We do NOT recommend you modify this file.
 */
public class SoftEngine {

    public static final int SCN_EVENT_NONE = 0;  // 无扫码
    public static final int SCN_EVENT_DEC_SUCC = 1; // 解码成功
    public static final int SCN_EVENT_DEC_CANCEL = 2;  // 取消解码
    public static final int SCN_EVENT_NO_IMAGE = 3; // 解码无图片
    public static final int SCN_EVENT_DEC_TIMEOUT = 4; // 解码超时
    public static final int SCN_EVENT_ERROR = 5; // 解码异常
    public static final int SCN_EVENT_SCANNER_OVERHEAT = 6;  // 扫码头过热
    public static final int SCN_EVENT_IMGDECODE_FAIL = 8;  // 图片解码失败
    private static ScanningCallback mScanningCallback;
    private static UpgradeProgressCallback mUpgradeProgressCallback;
    private static InterfaceCodeAttrProp mInterfaceCodeAttrProp;
    private final static String TAG = "ScanJni SoftEngine";

    public final static int START_MODE_NORMAL = 0;   // 单次扫码
    public final static int START_MODE_BATCH = 1;  // 批量扫码
    public final static int START_MODE_IMGDECODE = 2;  // 图片解码
    public final static int JNI_IOCTRL_SET_DECODE_IMG = 0x02ef; // 设置 图片
    public final static int JNI_IOCTRL_SET_CONTEXT = 0x02f2; // 设置 上下文
    public final static int JNI_IOCTRL_SET_SCAN_TIMEOUT = 0x02F9;  // 设置扫码超时
    public final static int JNI_IOCTRL_SET_SCAN_ILLUMINATION_ON_OFF = 0x02FA;  // 设置扫描时是否开启补光灯
    public final static int JNI_IOCTRL_RESET_ALL_CODE_SETTINGS = 0x02FB;  // 重置所有码制配置
    public final static int JNI_SOFTENGINE_IOCTRL_SET_CAMERA_ID = 0x02fe;   // 设置cameraID
    public final static int JNI_IOCTRL_SET_MULTICODE_SEPARATOR = 0x02C0; // // 设置同图多码解码分隔符

    public final static int JNI_IOCTRL_GET_SCANNER_VERSION = 0x02D4; // 获取 当前引擎 固件版本号
    public final static int JNI_IOCTRL_GET_SDK_VERSION = 0x02D5; // 获取 算法库 版本号
    public final static int JNI_IOCTRL_GET_DECODE_VERSION = 0x02D6; // 获取 解码库 版本号
    public final static int JNI_IOCTRL_GET_SCANNER_TEMP = 0x02D7;   // 获取扫描头当前温度
    public final static int JNI_IOCTRL_GET_REGS = 0x02D8;    // 获取模组寄存器值
    public final static int JNI_IOCTRL_SET_REGS = 0x02D9;    // 设置模组寄存器值

    public final static int JNI_IOCTRL_SET_NLSCAN_DATA_DIR = 0x03F3;   // 设置客户自定义的配置、资源文件存储路径
    public final static int JNI_IOCTRL_SETTING_SYSTEM_LANGUAGE = 0x03F2;    // 设置系统语言
    public final static int JNI_IOCTRL_SET_FOCUS_DECODE_ENABLE = 0x02FC;   // 中心区域解码设置
    public final static int JNI_IOCTRL_SET_FOCUS_DECODE_CALIBRATION = 0x02FD;   // 中心区域校准

    public final static int JNI_IOCTRL_GET_FOCUS_DECODE_ENABLE = 0x02FF;        // 获取中心区域解码使能
    public final static int JNI_IOCTRL_GET_HIGHLIGHT_SUPPORT = 0x02C6;  // 获取是否支持高爆
    public final static int JNI_IOCTRL_GET_SCAN_ILLUMINATION_ON_OFF = 0x02C7;  // 获取是否开启补光灯
    public final static int JNI_IOCTRL_SET_HIGHLIGHT_SUPPORT = 0x02C8;  // 设置是否支持高爆
    public final static int JNI_IOCTRL_SET_HIGHLIGHT_FRAMES = 0x02C9;   // 设置高爆帧数
    public final static int JNI_IOCTRL_GET_HIGHLIGHT_FRAMES = 0x02CA;    // 获取高爆帧数
    public final static int JNI_IOCTRL_SETUP_EXPOSURE = 0x02CB;   // 设置曝光值
    public final static int JNI_IOCTRL_SETUP_GAIN = 0x02CC;   // 设置增益值
    public final static int JNI_IOCTRL_SETUP_BRIGHTNESS = 0x02CD;  // 设置期望亮度
    public final static int JNI_IOCTRL_SETUP_LIGHTTIME = 0x02CE;  // 设置补光灯时间
    public final static int JNI_IOCTRL_SET_DECODEDELAYTIME = 0x02CF;  // 设置解码延迟时间
    public final static int JNI_IOCTRL_SET_AIMINGMODE_ENABLE = 0x02D0; // 设置瞄准模式使能

    public final static int JNI_IOCTRL_GET_PROP_PREPROC = 0x02AE;
    public final static int JNI_IOCTRL_SET_PROP_PREPROC = 0x02AF;

    public final static int JNI_IOCTRL_SET_BATCH_SCAN_TIMEOUT = 0x02E0;  // 设置批量扫码超时时间
    public final static int JNI_IOCTRL_SET_BATCH_SCAN_MODE = 0x02E1;    // 设置批量扫码模式
    public final static int JNI_IOCTRL_SET_GS_AIPARAM = 0x02E3; // 设置GS码制AI解析配置
    public final static int JNI_IOCTRL_GET_BARCODE_NAME = 0x02E5; // 获取解码码制格式
    public final static int JNI_IOCTRL_SET_ROIPERCENTAGE  = 0x02E6; // 设置ROI区域百分比
    public final static int JNI_IOCTRL_SET_IMG_FILE_PTAGH = 0x02E7; // 设置 图片文件路径
    public final static int JNI_IOCTRL_SET_ITF25_EXTENDENABLE  = 0x02E8; // 设置ITF25巴西长码扩展使能
    public final static int JNI_IOCTRL_MANUAL_AUTH = 0x05F1;  // 启动授权
    public final static int JNI_IOCTRL_CLOSE_AUTH = 0x05F2;  // 关闭授权
    public final static int JNI_IOCTRL_GETSTATUS_AUTH = 0x05F3; // 授权状态

    public final static int ENG_REG_LK_MODE = 0x00;
    public final static int ENG_REG_CM_ID1 = 0xf0; // 标识寄存器
    public final static int ENG_REG_CM_ID2 = 0xf1; // 硬件信息寄存器
    public final static int ENG_REG_CM_ID4 = 0xf3; // 固件版本寄存器
    public final static int ENG_REG_AIMER_MODE = 0xf4; //对焦寄存器
    private final static int ENG_REG_WORK_MODE = 0xC5; //工作模式寄存器

    public final static int BATCH_SCAN_MODE_REALTIME = 0; //批量解码实时上报
    public final static int BATCH_SCAN_MODE_PACK = 1; //批量解码 固定时间上报

    private int FLAG_STATE = 0x00; // SoftEngine状态
    private final int SIGN_INIT = 0x01;  // 初始化完成
    private final int SIGN_OPEN = 0x10;  // 开启

    private final String MEMNLS_PATH = "/dev/mem_nls";

    private final int MEMNLS_DATALEN = 1280 * 800;//根据实际修改

    private volatile boolean startMemnlsThread = true;

    private static SoftEngine mInstance = new SoftEngine();

    private Camera mCamera = null;

    private final Lock mApiLock = new ReentrantLock();

    private SoftEngine() {
        Log.d(TAG, "new SoftEngine()");
    }

    public static SoftEngine getInstance(Context context) {
        return mInstance;
    }

    public static SoftEngine getInstance() {
        return mInstance;
    }

    static {
        try {
            // 载入本地库
            System.loadLibrary("NlscanHostDecodeJni");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean initSoftEngine(Context context, String nlscanDataPath) {
        if (setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_NLSCAN_DATA_DIR, 0, nlscanDataPath)!=0) {
            return false;
        }
        return initSoftEngine(context);
    }

    /**
     * 探寻模组并初始化SDK。建议只在APP初始化时做一次即可。
     * Probe scanner and initialize SDK. We recommend invoking this function once for all during your
     * application initialization.
     *
     * @return true - 成功Success; false - 失败Fail
     */
    public boolean initSoftEngine(Context context) {
        mApiLock.lock();
        try {
            Log.d(TAG, "initSoftEngine() start");
            if (mCamera==null) {
                //mCamera = new ScanCamera2(context, ImageFormat.YUV_420_888);
                //mCamera = new ScanCamera2(context, ImageFormat.RAW_PRIVATE);
				//mCamera = new ScanCamera2(context, ImageFormat.RAW10);
                //mCamera = new PreviewByOpenCamera(context, ImageFormat.RAW10);
                mCamera = new ScanCamera();
            }
            if (quickJniInit()) {
                JniScnIOCtrlEx(JNI_IOCTRL_SET_CONTEXT, 0, mCamera);
    //            int camId = android.hardware.Camera.getNumberOfCameras()-1;
    //            if (camId>=0) {
    //                JniScnIOCtrlEx(JNI_SOFTENGINE_IOCTRL_SET_CAMERA_ID, camId, null);
    //            }
                Log.d(TAG, "initSoftEngine() return true");
                return true;
            }
            Log.d(TAG, "initSoftEngine() return false");
            return false;
        } finally {
            mApiLock.unlock();
        }
    }


    /**
     * IOCtrl设置，包含多种设置命令
     * Control SDK and scanner, including multiple setting commands
     *
     * @param cmd    命令标识 command
     * @param param1 int型数据项 data (int)
     * @param obj    Object型数据项 data (object)
     * @return 0 - 成功Success; <0 - 失败Fail
     */
    public int setSoftEngineIOCtrlEx(int cmd, int param1, Object obj) {
        mApiLock.lock();
        try {
            return JniScnIOCtrlEx(cmd, param1, obj);
        } finally {
            mApiLock.unlock();
        }
    }


    /**
     * 开始扫码
     * Start Scan
     *
     * @return true - 成功Success; false - 失败Fail
     */
    public boolean StartDecode(int mode) {
        mApiLock.lock();
        try {
            Log.d(TAG, "App StartDecode()");
            return quickJniStartDecode("sendScanningResultFromNative", mode);
        } finally {
            mApiLock.unlock();
        }
    }

    public boolean StartDecode() {
        return StartDecode(START_MODE_NORMAL);
    }

    /**
     * 停止扫码
     * Stop scan
     *
     * @return true - 成功Success; false - 失败Fail
     */
    public boolean StopDecode() {
        mApiLock.lock();
        try {
            Log.d(TAG, "App StopDecode() ");
            return quickJniStopDecode(0);
        } finally {
            mApiLock.unlock();
        }
    }


    /**
     * 模组上电。建议在initSoftEngine初始化完成后，调用此接口，保持模组上电，为扫描做好准备。通常，在您的设备唤醒时，
     * 也需要调用此接口重新上电。
     * Power up the scanner, make SDK ready for scanning. We recommend invoking this function
     * after initSoftEngine, keep scanner and SDK ready. Also, this function should be invoked
     * after your device wake up.
     *
     * @return true - 成功Success; false - 失败Fail
     */
    public boolean Open() {
        mApiLock.lock();
        try {
            Log.d(TAG, "SoftEngine Open() ");
            return quickJniOpen();
        } finally {
            mApiLock.unlock();
        }
    }


    /**
     * 模组下电。通常，在您的设备休眠时，需要调用此接口，控制模组下电。
     * Power down the scanner. Usually, this function should be invoked before your device sleep.
     *
     * @return true - 成功Success; false - 失败Fail
     */
    public boolean Close() {
        mApiLock.lock();
        try {
            Log.d(TAG, "SoftEngine Close() ");
            return quickJniClose();
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 设置扫码回调函数
     * Set callback of Scanning
     *
     * @param scanningCallback 回调接口
     */
    public void setScanningCallback(ScanningCallback scanningCallback) {
        mApiLock.lock();
        try {
            this.mScanningCallback = scanningCallback;
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 扫码完成后会调用该接口，返回扫描结果
     * This function will be called after scanning, return decoding result
     *
     * @param event_code 回调结果标识符;对于扫码完成后的回调，该值为1
     *                   The identifier of the callback result.If the decoding is successful,
     *                   the value is 1.
     * @param msgType    (reserve)
     * @param bMsg1      扫码结果数据 Code data.
     * @param bMsg2      (reserve)
     * @param length     The length of code data.
     * @return 1
     */
    public static int sendScanningResultFromNative(int event_code, int msgType, byte[] bMsg1,
                                                   byte[] bMsg2, int length) {
        Log.d(TAG, "sendScanningResultFromNative");
        // 后续，返回值会影响SDK库的一些工作行为。如果不需要，默认先返回1
        return mScanningCallback.onScanningCallback(event_code, msgType, bMsg1, length);
    }


    /**
     * 扫码结果回调接口
     * Scanning result callback interface
     */
    public interface ScanningCallback {
        /**
         * 扫码结果回调函数
         *
         * @param eventCode 回调结果标识符;对于扫码完成后的回调，该值为1
         *                  The identifier of the callback result.If the scan is successful, the value is 1
         * @param param1    (reserve)
         * @param param2    扫码结果数据 Code data.
         * @param length    The length of code data.
         */
        int onScanningCallback(int eventCode, int param1, byte[] param2, int length);
    }


    /**
     * 固件更新回调接口，更新过程中会调用该接口
     * Callback function for firmware upgrade progress.This function will be called during the upgrade process
     *
     * @param progressValue 当前包数 Current progress
     * @param totalValue    包总数 Total progress
     */
    public static int callBackUpdateProgress(int progressValue, int totalValue) {
//        Log.d(TAG, "callBackUpdateProgress " + progressValue + " " + totalValue);
        if (mUpgradeProgressCallback != null) {
            mUpgradeProgressCallback.onUpgradeCallback(progressValue, totalValue);
        }
        return 1;
    }

    /**
     * 固件更新回调接口
     * Callback interface for firmware upgrade progress
     */
    public interface UpgradeProgressCallback {
        /**
         * 回调函数
         *
         * @param progressValue 当前包数 Current progress
         * @param totalValue    包总数 Total progress
         */
        void onUpgradeCallback(int progressValue, int totalValue);
    }

    /**
     * 设置更新回调函数
     * Set upgradeCallback
     *
     * @param upgradeCallback 回调接口
     */
    public void setUpgradeCallback(UpgradeProgressCallback upgradeCallback) {
        mApiLock.lock();
        try {
            this.mUpgradeProgressCallback = upgradeCallback;
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 反初始化SoftEngine
     * Release the resource of SDK.
     *
     * @return true - 成功Success; false - 失败Fail
     */
    public boolean Deinit() {
        mApiLock.lock();
        try {
            Log.d(TAG, "Deinit() ");
            quickJniClose();
            return quickJniDeInit();
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 获取解码方案版本信息
     * Get SDK version
     *
     * @return 版本信息字符串 SDK version string
     */
    public String SDKVersion() {
        mApiLock.lock();
        try {
            return JniGetVersion(JNI_IOCTRL_GET_SDK_VERSION);
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 获取扫描头固件版本、硬件版本
     * Get scanner firmware version and hardware version
     *
     * @return 版本信息字符串 Version string
     */
    public String getScannerVersion() {
        mApiLock.lock();
        try {
            return JniGetVersion(JNI_IOCTRL_GET_SCANNER_VERSION);
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 获取解码算法库版本信息
     * Get algorithm library version
     *
     * @return 版本信息字符串 Version string
     */
    public String getDecodeVersion() {
        mApiLock.lock();
        try {
            return JniGetVersion(JNI_IOCTRL_GET_DECODE_VERSION);
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 码制参数设置
     * Set code parameter
     *
     * @param Id     码制（Id） Code Name
     * @param Param1 设置项     Attribute
     * @param Param2 设置值     Value
     * @return >= 0  成功Success;
     * < 0 失败Fail
     */
    public int ScanSet(String Id, String Param1, String Param2) {
        mApiLock.lock();
        try {
            return JniSetCodeAttrValue(Id, Param1, Param2);
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 获取码制参数设置值
     * get code parameter value
     *
     * @param Id     码制（Id） Code Name
     * @param Param1 设置项     Attribute
     * @return 参数值     Value
     */
    public String ScanGet(String Id, String Param1) {
        mApiLock.lock();
        try {
            return JniGetCodeAttrValue(Id, Param1);
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 设置扫码引擎使用的camera id
     * Set the camera ID used by softEngine
     *
     * @param cameraId
     */
    public void setCameraId(int cameraId) {
        setSoftEngineIOCtrlEx(JNI_SOFTENGINE_IOCTRL_SET_CAMERA_ID, cameraId, null);
    }

    /**
     * 获取最后一次解码图片,无论是否解码成功
     * Get the last decoded picture
     *
     * @return 图片数据 Image bytes
     */
    public byte[] getLastImage() {
        mApiLock.lock();
        try {
            return JniGetLastImage();
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 获取扫描头的当前温度
     * Get current temperature of scanner
     *
     * @return 扫描头的当前摄氏温度 temperature
     */
    public int getScannerTemperature() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_SCANNER_TEMP, 0, null);
    }

    /**
     * 设置单次扫描的超时时间
     * Set scanning timeout (ms)
     *
     * @param timeout 单次扫描的超时时间，单位毫秒
     */
    public void setScanTimeout(int timeout) {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_SCAN_TIMEOUT, timeout, null);
    }

    /**
     * 设置补光灯使能
     * Set FillLight Enable
     *
     * @param enable 开关使能
     */
    public void setFillLightEnable(int enable) {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_SCAN_ILLUMINATION_ON_OFF, enable, null);
    }

    /**
     * 获取补光灯使能
     * Get FillLight Enable
     *
     * @param
     * @return enable  使能
     */
    public int getFillLightEnable() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_SCAN_ILLUMINATION_ON_OFF, 0, null);
    }

    /**
     * 设置对焦灯使能
     *
     * @param enable 是否使能
     * @return 是否设置成功
     */
    public boolean setAimerEnable(boolean enable) {
        byte[] value = new byte[1];
        // 必须先读取，不然会覆盖其他位
        if (setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, ENG_REG_AIMER_MODE, value) <= 0) {
            return false;
        }
        // 必须用03才能兼容多个模组
        if (enable) {
            value[0] |= 0x3;
        } else {
            value[0] &= ~0x3;
        }
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_REGS, ENG_REG_AIMER_MODE, value) > 0;
    }

    /**
     * 获取对焦灯使能
     *
     * @return 获取对焦灯是否使能
     */
    public boolean getAimerEnable() {
        byte[] value = new byte[1];
        if (setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, ENG_REG_AIMER_MODE, value) <= 0) {
            return false;
        }
        return (value[0] & 0x3) > 0x0;
    }

    /**
     * 获取模组升级状态
     *
     * @return true-normal false-unexpected 获取模组升级状态是否异常
     */
    public boolean getModuleUpgradeStatus() {
        byte[] value = new byte[2];
        if (setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, ENG_REG_LK_MODE, value) <= 0) {
            return false;
        }
        if (value[0] != (byte) 0xCE || value[1] != (byte) 0x50) {
            return true;
        } else {
            return false;
        }
    }


    /**
     * 获取工作模式中的帧率
     *
     * @return 获取工作模式中的帧率
     */
    public int getWorkModeFps() {
        byte[] value = new byte[1];
        int fps;
        if (setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, ENG_REG_WORK_MODE, value) <= 0) {
            return 0;
        }
        switch((value[0] & 0xF0) >> 4)
        {
            case 0:
                fps = 60;
                break;
            case 1:
                fps = 50;
                break;
            case 2:
                fps = 40;
                break;
            case 3:
                fps = 30;
                break;
            default:
                fps = 0;
        }
        return fps;
    }


    /**
     * 设置高爆闪使能
     * Set Highlight Enable
     *
     * @param enable 开关使能
     */
    public int setHighlightEnable(int enable) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_HIGHLIGHT_SUPPORT, enable, null);
    }

    /**
     * 获取高爆闪使能
     * Get Highlight Enable
     *
     * @param
     * @return enable  使能
     */
    public int getHighlightEnable() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_HIGHLIGHT_SUPPORT, 0, null);
    }

    /**
     * 设置高爆闪帧率
     * Set Highlight Frames
     *
     * @param frames 帧率
     */
    public int setHighlightFrames(int frames) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_HIGHLIGHT_FRAMES, frames, null);
    }

    /**
     * 获取高爆闪帧率
     * Get Highlight Frames
     *
     * @param
     * @return frames  帧率
     */
    public int getHighlightFrames() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_HIGHLIGHT_FRAMES, 0, null);
    }

    /**
     * 设置期望亮度
     * Set Expect Brightness
     *
     * @param brightness 亮度
     */
    public int setExpectBrightness(int brightness) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_BRIGHTNESS, brightness, null);
    }

    /**
     * 获取期望亮度
     * Get Expect Brightness
     *
     * @return brightness  亮度
     */
    public int getExpectBrightness() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_BRIGHTNESS, -1, null);
    }

    /**
     * 设置最大曝光值
     * Set MaxExposure
     *
     * @param exposure 曝光值
     */
    public int setMaxExposure(int exposure) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_EXPOSURE, exposure, "MAX");
    }

    /**
     * 设置最小曝光值
     * Set MinExposure
     *
     * @param exposure 曝光值
     */
    public int setMinExposure(int exposure) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_EXPOSURE, exposure, "MIN");
    }

    /**
     * 获取最大曝光值
     * Get MaxExposure
     *
     * @return exposure  曝光值
     */
    public int getMaxExposure() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_EXPOSURE, -1, "MAX");
    }

    /**
     * 获取最小曝光值
     * Get MinExposure
     *
     * @return exposure  曝光值
     */
    public int getMinExposure() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_EXPOSURE, -1, "MIN");
    }

    /**
     * 设置最大曝光增益
     * Set MaxGain
     *
     * @param gain 增益值
     */
    public int setMaxGain(int gain) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_GAIN, gain, "MAX");
    }

    /**
     * 设置最小曝光增益
     * Set MinGain
     *
     * @param gain 增益值
     */
    public int setMinGain(int gain) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_GAIN, gain, "MIN");
    }

    /**
     * 获取最大曝光增益
     * Get MaxExposure
     *
     * @return gain  增益值
     */
    public int getMaxGain() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_GAIN, -1, "MAX");
    }

    /**
     * 获取最小曝光增益
     * Get MinExposure
     *
     * @return gain  增益值
     */
    public int getMinGain() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SETUP_GAIN, -1, "MIN");
    }

    /**
     * 设置多码同图解码的分隔符
     * Set the separator for multi-code decoding with the same picture
     *
     * @param spec 分隔符字节数组
     */
    public void setMulticodeSeparator(byte[] spec) {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_MULTICODE_SEPARATOR, spec.length, spec);
    }

    /**
     * 设置系统语言
     * Set System Language
     *
     * @param langId 0-zh 1-en
     */
    public void setNdkSystemLanguage(int langId) {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SETTING_SYSTEM_LANGUAGE, langId, null);
    }

    /**
     * 设置中心区域解码使能
     * set Focus Decode Enable
     *
     * @param enable 0-Disable 1-Enable
     */
    public void setFocusDecodeEnable(int enable) {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_FOCUS_DECODE_ENABLE, enable, null);
    }

    /**
     * 获取中心区域解码使能
     * get Focus Decode Enable
     *
     * @return 1-On else-Off
     */
    public int getFocusDecodeEnable() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_FOCUS_DECODE_ENABLE, 0, null);
    }

    /**
     * 中心区域解码校准
     * setFocusDecodeCalibration
     * \
     */
    public void setFocusDecodeCalibration() {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_FOCUS_DECODE_CALIBRATION, 1, null);
    }

    /**
     * 设置瞄准模式使能
     * set aiming mode Enable
     *
     * @param enable 0-Disable 1-Enable
     */
    public void setPreAimingEnable(int enable) {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_AIMINGMODE_ENABLE, enable, null);
    }

    /**
     * GS码制AI信息配置
     * setGsAiParamEnable
     *
     * @param enable 0-Disable 1-Enable
     * @param jsonStr json格式字符串，参数如下
     * fixedElementSuffix  插入固定长度AI段末尾的字符串,如"\n"
     * variableElementSuffix 插入可变长度AI段末尾的字符串,如"\n"
     * aiPrefix AI头前的字符串,如"("
     * aiSuffix AI头后的字符串,如")"
     * sendNoAi 是否删除AI头,默认为0
     * sendElementCheck 是否发送校验位，默认为0
     */
    public void setGsAiParamEnable(int enable, String jsonStr) {
        setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_GS_AIPARAM, enable, jsonStr);
    }

    /**
     * 获取扫码头ID
     * get the engine id
     *
     * @return 扫码头id
     */
    public int getEngineId() {
        byte[] value = new byte[1];
        SoftEngine.getInstance().setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, ENG_REG_CM_ID1, value);
        return (int) value[0];
    }

    /**
     * 获取硬件信息
     * get the hardware version
     *
     * @return 获取硬件信息
     */
    public int getHardwareVersion() {
        byte[] value = new byte[1];
        SoftEngine.getInstance().setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, ENG_REG_CM_ID2, value);
        return (int) value[0];
    }

    /**
     * 获取扫码头升级版本信息
     * get the firmware version
     *
     * @return 扫码头升级版本信息
     */
    public String getFirmwareVersionString() {
        // 获取 实际版本
        int length = 0;
        String firmwareVersion;
        byte[] value = new byte[32];
        SoftEngine.getInstance().setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, ENG_REG_CM_ID4, value);
        for (int i = 0; i < value.length; i++) {
            if (value[i] == 0) {
                length = i;
                break;
            }
        }
        firmwareVersion = new String(value, 0, length);
        return firmwareVersion;
    }

    public int setDecodeImage(byte[] img) {
        if (mApiLock.tryLock()) {
            try {
                return JniScnIOCtrlEx(SoftEngine.JNI_IOCTRL_SET_DECODE_IMG, img.length, img);
            } finally {
                mApiLock.unlock();
            }
        }
        return -1;
    }

    /**
     * 批量获取码制属性值 Get code attribute values in bulk
     * 回调函数 Callback：callBackCodeAttrProp
     *
     * @param codeName 可为"ALL" . If get all, set "ALL"
     * @param attrName 可为"ALL" . If get all, set ALL"
     */
    public int getCodeHelpDoc(String codeName, String attrName) {
        mApiLock.lock();
        try {
            return JniCodeHelpDoc(codeName, attrName);
        } finally {
            mApiLock.unlock();
        }
    }

    /**
     * 启动授权线程
     */
    public synchronized int startAuthThread(String ip) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_MANUAL_AUTH, 0, ip);
    }

    /**
     * 关闭授权线程
     */
    public synchronized int closeAuthThread() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_CLOSE_AUTH, 0, null);
    }

    /**
     * 获取授权线程状态
     */
    public synchronized int getAuthThreadStatus() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_GETSTATUS_AUTH, 0, null);
    }


    /**
     * Native 代码中回调该接口，返回码制属性
     * This function will be called When the attribute value is returned
     */
    public static int callBackCodeAttrProp(String codeName, String fullCodeName, String codeType,
                                           String attrName, String attrNickName, String attrType,
                                           int value, String propNote) {
        Log.d(TAG, "setCodeHelpCallback:" + codeName + " " + fullCodeName + " " + codeType + " "
                + attrName + " " + attrNickName + " " + attrType + " " + value + " " + propNote);
//        Log.v(TAG,)
        if (null != mInterfaceCodeAttrProp) {
            mInterfaceCodeAttrProp.onCodeAttrPropCallback(
                    codeName, fullCodeName, codeType, attrName, attrNickName, attrType, value, propNote);
        }
        return 0;
    }

    /**
     * 设置图片文件路径
     * Set ImgFilePath
     *
     * @param resolution 分辨率
     * @param path   图片路径
     */
    public int setImgFilePath(int resolution,String path) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_IMG_FILE_PTAGH, resolution, path);
    }

    /**
     * 设置ITF25巴西长码扩展
     * Set ITF25ExtendEnable
     *
     * @param enable 使能 0-关  1-开
     */
    public int setITF25ExtendEnable(int enable) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_ITF25_EXTENDENABLE, enable, null);
    }

    /**
     * 码制属性回调interface
     * Callback interface for attribute value query
     */
    public interface InterfaceCodeAttrProp {
        public void onCodeAttrPropCallback(String codeName, String fullCodeName, String codeType,
                                           String attrName, String attrNickName, String attrType,
                                           int value, String propNote);
    }

    /**
     * 设置预处理图片间隔张数，0不开启,每隔n-1张进行
     * setJniIoctrlSetPropPreproc
     */
    public int setJniIoctrlPropPreprocValue(int img_interval) {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_SET_PROP_PREPROC, img_interval, null);
    }

    /**
     * 设置预处理图片间隔张数，0不开启,每隔n-1张进行
     * setJniIoctrlSetPropPreproc
     */
    public int getJniIoctrlPropPreprocValue() {
        return setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_PROP_PREPROC, -1, null);
    }

    public void setInterfaceCodeAttrProp(InterfaceCodeAttrProp newInterface) {
        this.mInterfaceCodeAttrProp = newInterface;
    }

    /**
     * 获取节点取图模式
     * getMemnlsMode
     * @return true-解码库取图 false-app取图
     */
    public boolean getMemnlsMode() {
        return SystemPropertyUtil.get("persist.nlscan.memnls.mode","1").equals("1")?true:false;
    }

    /**
     * 获取节点取图路径
     * getMemnlsPath
     */
    public String getMemnlsPath() {
        return MEMNLS_PATH;
    }

    /**
     * 获取节点取图数据大小
     * getMemnlsDataLen
     */
    public int getMemnlsDataLen() {
        return MEMNLS_DATALEN;
    }

    private boolean quickJniInit() {
        if ((FLAG_STATE & SIGN_INIT) == SIGN_INIT) {
            return true;
        }
        try {
            if (JniInit()) {
                FLAG_STATE |= SIGN_INIT;
                return true;
            } else {
                Log.d(TAG, "JNI Init Fail. ");
            }
        } catch (DLException e) {
            Log.e(TAG, e.getCode() + e.getReasonPhrase());
        }
        return false;
    }

    private boolean quickJniDeInit() {
        if ((FLAG_STATE & SIGN_INIT) != SIGN_INIT) {
            return true;
        }
        if (JniDeInit()) {
            FLAG_STATE &= ~SIGN_INIT;
            return true;
        }
        return false;
    }

    private boolean quickJniOpen() {
        if ((FLAG_STATE & SIGN_OPEN) == SIGN_OPEN) {
            return true;
        }
        if (JniOpen()) {
            FLAG_STATE |= SIGN_OPEN;
            return true;
        }
        return false;
    }

    private boolean quickJniClose() {
        if ((FLAG_STATE & SIGN_OPEN) != SIGN_OPEN) {
            return true;
        }
        if (JniClose()) {
            FLAG_STATE &= ~SIGN_OPEN;
            return true;
        }
        return false;
    }

    private boolean quickJniStartDecode(String callbackFunc, int workMode) {
        if ((FLAG_STATE & SIGN_OPEN) != SIGN_OPEN) {
            return false;
        }
        //APP节点取图开启线程
        if(!getMemnlsMode())
        {
            if(!startMemnlsThread)
            {
                startMemnlsThread = true;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            File file = new File(MEMNLS_PATH);
                            FileInputStream fileInputStream = new FileInputStream(file);
                            while (startMemnlsThread) {
                                byte[] data = new byte[MEMNLS_DATALEN];
                                if(fileInputStream.read(data) == MEMNLS_DATALEN) {
                                    SoftEngine.getInstance().setDecodeImage(data);
                                }
                                Thread.sleep(5);
                            }
                            fileInputStream.close();
                        }
                        catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }
                }).start();
            }
        }
        return JniStartDecode(callbackFunc, workMode);
    }

    private boolean quickJniStopDecode(int workMode) {
        if ((FLAG_STATE & SIGN_OPEN) != SIGN_OPEN) {
            return false;
        }
        if(!getMemnlsMode())
            startMemnlsThread = false;
        return JniStopDecode(workMode);
    }

    private native boolean JniInit() throws DLException;

    private native boolean JniDeInit();

    private native boolean JniOpen();

    private native boolean JniClose();

    private native boolean JniStartDecode(String callbackFunc, int WorkMode);

    private native boolean JniStopDecode(int WorkMode);

    private native int JniScnIOCtrlEx(int cmd, int param1, Object obj);

    private native int JniSetCodeAttrValue(String codeName, String attrName, String value);

    private native String JniGetCodeAttrValue(String codeName, String attrName);

    private native String JniGetHelpDoc(String codeName);

    private native int JniCodeHelpDoc(String codeName, String attrName);

    private native byte[] JniGetLastImage();

    private native String JniGetVersion(int cmd);

}
