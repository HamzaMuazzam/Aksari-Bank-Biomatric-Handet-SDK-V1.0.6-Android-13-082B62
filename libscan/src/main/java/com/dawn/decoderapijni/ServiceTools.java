package com.dawn.decoderapijni;

import android.content.Context;
import android.os.Handler;
import android.util.Log;

import com.dawn.decoderapijni.bean.AttrHelpBean;
import com.dawn.decoderapijni.bean.CodeEnableBean;
import com.dawn.decoderapijni.bean.PropValueHelpBean;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.dawn.decoderapijni.SoftEngine.JNI_IOCTRL_GET_REGS;

import androidx.annotation.NonNull;

public class ServiceTools {
    public static final int MSG_INIT_DONE = 0x1614;
    public static final int MSG_INIT_FIRMWARE_UPGRADE = 0x1615;

    private final String TAG = "dLog_tools";
    private static ServiceTools mInstance = new ServiceTools();
    private boolean initStatus = false;
    private final int SCAN_SET_SCAN_UPDATE = 0x02c1;  //DLScan

    public enum EngineID {
        NONE("UNKNOWN",0, "NONE"),
        CM30("CM30",0x0D, "ENC_CM30.SM101.ST.T"),
        CM30_V2("CM30_V2",0x0D, "ENC_CM30_V2.SMC01.ST.T"),
        CM47("CM47",0x0C, "ENC_CM47.SM101.ST.T"),
        CM60_V2("CM60",0x0B, "ENC_CM60.IM301.ST.T"),
        CM60_V3("CM60_V3",0x0B,"ENC_CM60_V3.SM701.ST.T"),
        CM66V("CM66V", 0x0F, "ENC_TAMPA_V3.IM401.IT.T");

        public String engineName;
        private String fileUpdateName;
        private int id;

        EngineID(String engine, int index, String filename) {
            this.engineName = engine;
            this.id = index;
            this.fileUpdateName = filename;
        }
        public String getEngineName() {
            return engineName;
        }
        private int getId() { return id; }
        private String getFileUpdateName() {
            return fileUpdateName;
        }
    }

    private Set<String> codeSet = new HashSet<>();

    private List<CodeEnableBean> listCodeEnable1D = new ArrayList<>();
    private List<CodeEnableBean> listCodeEnable2D = new ArrayList<>();
    private List<CodeEnableBean> listCodeEnableOCR = new ArrayList<>();
    private List<CodeEnableBean> listCodeEnableOther = new ArrayList<>();

    private List<AttrHelpBean> listAttrHelpBean = new ArrayList<>();

    private List<PropValueHelpBean> listPropHelpBean = new ArrayList<>();

    private ServiceTools() {
        Log.d(TAG, "new ServiceTools()");
    }

    public static ServiceTools getInstance() {
        return mInstance;
    }

    public boolean getInitStatus() {
        return initStatus;
    }

    public void startInit(final Context context, final String nlscanDataPath, final boolean autoUpdateFirmwareFlag, @NonNull final Handler msgHandler) {
        if (!initStatus) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    Log.d(TAG, "ScanInit_Runnable run"+nlscanDataPath);
                    File nlscanSdcardDir = new File(nlscanDataPath);

                    boolean canReadNlscanSdcard = nlscanSdcardDir.canRead();
                    boolean canWriteNlscanSdcard = nlscanSdcardDir.canWrite();

                    Log.d(TAG,  "NLScan SD Card - Read: " + canReadNlscanSdcard + ", Write: " + canWriteNlscanSdcard);


                    if (SoftEngine.getInstance().initSoftEngine(context.getApplicationContext(), nlscanDataPath)) {
                        SoftEngine.getInstance().Open();
                        initStatus = true;
                        String dirPath = nlscanDataPath+"/Firmware";
                        makeFirmwareDir(dirPath);
                        if (autoUpdateFirmwareFlag && updateFirmwareByPathAndVersion(dirPath, null, msgHandler)) {
                            SoftEngine.getInstance().Deinit();
                            initStatus = false;
                            if (SoftEngine.getInstance().initSoftEngine(context.getApplicationContext(), nlscanDataPath)) {
                                SoftEngine.getInstance().Open();
                                initStatus = true;
                            }
                        }
                        getCodeEnableList();
                    }
                    msgHandler.sendEmptyMessage(MSG_INIT_DONE);
                }
            }).start();
        } else {
            msgHandler.sendEmptyMessage(MSG_INIT_DONE);
        }
    }

    public void deInit() {
        SoftEngine.getInstance().StopDecode();
        SoftEngine.getInstance().Close();
        SoftEngine.getInstance().Deinit();
        initStatus = false;
    }

    public void startScan() {
        SoftEngine.getInstance().StartDecode();
    }

    public void stopScan() {
        SoftEngine.getInstance().StopDecode();
    }

    // 创建升级固件存放文件夹
    private void makeFirmwareDir(String dirPath) {
        File file = new File(dirPath);
        if (!file.exists()) {
            file.mkdirs();
        }
    }

    // 获取硬件版本信息
    public int getHwVersion() {
        int hwVersion = SoftEngine.getInstance().getHardwareVersion();
        return (hwVersion>>4);
    }

    public String getHwVersionString() {
        String hwVersionString;
        int count = 0;
        int length = 0;
        byte[] value = new byte[8];
        SoftEngine.getInstance().setSoftEngineIOCtrlEx(JNI_IOCTRL_GET_REGS, 0xC9, value);
        for(int i=0; i<value.length; i++) {
            if(value[i] == '.') {
                count++;
            }
            if(value[i] == 0) {
                length = i;
                break;
            }
        }
        if(count == 2) {
            hwVersionString = new String(value, 0 ,length);
        }
        else {
            int hwVersion = SoftEngine.getInstance().getHardwareVersion();
            hwVersionString = "HV_V"+ (hwVersion >> 4) + "." + (hwVersion & 0xf) + ".0";
        }
        return hwVersionString;
    }

        /**
         *  固件升级
         *  fileName: 固件文件绝对路径
         */
    public boolean updateFirmware(String fwFileAbsPath) {
        if (fwFileAbsPath==null) {
            return false;
        }

        FileChannel inChannel = null;

        File fwFile = new File(fwFileAbsPath);
        try {
            inChannel = new FileInputStream(fwFile).getChannel();

            int fwLen = (int) fwFile.length();
            ByteBuffer inBuffer = ByteBuffer.allocate(fwLen);
            if (fwLen != inChannel.read(inBuffer)) {
                return false;
            }
            return SoftEngine.getInstance().setSoftEngineIOCtrlEx(SCAN_SET_SCAN_UPDATE, fwLen, inBuffer.array()) == 0;

        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }finally {
            if (inChannel != null) {
                try {
                    inChannel.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return false;
    }

    // 检测当前版本
    private boolean checkVersion(String binPath) {
        String nowVersion = SoftEngine.getInstance().getFirmwareVersionString();
        if(nowVersion != null) {
            if(binPath.substring(0,binPath.lastIndexOf(".")).endsWith(nowVersion)) {
                return true;
            }
        }
        return false;
    }

    // 扫码头匹配
    public EngineID commonEngineProbe() {
        EngineID engineId = EngineID.NONE;
        int GetId = SoftEngine.getInstance().getEngineId();
        if(GetId == EngineID.CM30.getId()) {
            engineId = EngineID.CM30;
            if(getHwVersion() == 2) {
                engineId = EngineID.CM30_V2;
            }
            else {
                engineId = EngineID.CM30;
            }
        }
        else if(GetId == EngineID.CM47.getId()) {
            engineId = EngineID.CM47;
        }
        else if(GetId == EngineID.CM60_V2.getId()) {
            // CM60 V2/V3 设备ID相同，需要进一步判断
            if(getHwVersion() >= 3) {
                engineId = EngineID.CM60_V3;
            }
            else {
                engineId = EngineID.CM60_V2;
            }
        }
        else if(GetId == EngineID.CM66V.getId()) {
            engineId = EngineID.CM66V;
        }
        return engineId;
    }

    // 匹配对应硬件版本升级文件
    private String getMatchUpdateFilePath(File[] files) {
        String binName = null;
        EngineID engineId = commonEngineProbe();
        for(int i=0; i<files.length; i++) {
            if(files[i].getName().contains(engineId.getFileUpdateName())) {
                binName = files[i].getAbsolutePath();
                break;
            }
        }
        return binName;
    }

    /**
     *  固件升级
     *  path: 固件 查找路径
     *  defaultFirmwareFileName: 固件 版本
     *  接口说明:
     *      1.固件路径不为空
     *      2.defaultFirmwareFileName 不为空时,下载指定的固件.
     *                为空时,path 下选择硬件对应版本的固件
     */
    public boolean updateFirmwareByPathAndVersion(String path, String defaultFirmwareFileName, @NonNull final Handler msgHandler) {
        File filePath = new File(path);
        if(!filePath.exists() || !filePath.isDirectory()) {
            Log.e(TAG, "File Path is not exists!! " + path);
            return false;
        }

        File[] files = filePath.listFiles();
        if(files.length == 0) {
            Log.e(TAG, "no found .bin, skip update...");
            return false;
        }

        String binPath = null;

        if(defaultFirmwareFileName == null) {
            binPath = getMatchUpdateFilePath(files);
            if(binPath == null) {
                Log.e(TAG, "no found match bin, skip update...");
                return false;
            }
        } else {
            for (File bin : files) {
                if(bin.getName().equals(defaultFirmwareFileName)) {
                    binPath = bin.getAbsolutePath();
                    break;
                }
            }
        }

        if(binPath == null) {
            return false;
        }
        Log.d(TAG, "Firmware name is:" + binPath + " defaultFirmwareFileName:" + defaultFirmwareFileName);

        // 当前版本是指定版本
        if(checkVersion(binPath)) {
            Log.w(TAG, "no need to update!!");
            return false;
        }

        msgHandler.sendEmptyMessage(MSG_INIT_FIRMWARE_UPGRADE);

        for(int tryNum = 0; tryNum < 3; tryNum++) {
            if(updateFirmware(binPath)) {
                if(getInitStatus()) {
                    if(checkVersion(binPath)) {
                        Log.w(TAG, "update success!!");
                        return true;
                    } else {
                        Log.w(TAG, "update try again..");
                    }
                }
            }
        }

        return false;
    }

    private void getCodeEnableList() {
        listCodeEnable1D.clear();
        listCodeEnable2D.clear();
        listCodeEnableOCR.clear();
        listCodeEnableOther.clear();
        codeSet.clear();
        setCodeEnableListCallback();
        SoftEngine.getInstance().getCodeHelpDoc("ALL", "Enable");
        Collections.reverse(listCodeEnable1D);
        Collections.reverse(listCodeEnable2D);
        Collections.reverse(listCodeEnableOCR);
        Collections.reverse(listCodeEnableOther);
    }


    public List<CodeEnableBean> get1DCodeEnableList() {
        return listCodeEnable1D;
    }

    public List<CodeEnableBean> get2DCodeEnableList() {
        return listCodeEnable2D;
    }

    public List<CodeEnableBean> getOCREnableList() {
        return listCodeEnableOCR;
    }

    public List<CodeEnableBean> getOtherCodeEnableList() {
        return listCodeEnableOther;
    }

    public List<AttrHelpBean> getAttrHelpsBeans(String codeName) {
        listAttrHelpBean.clear();
        setAttrBeanListCallback();
        SoftEngine.getInstance().getCodeHelpDoc(codeName, "ALL");
        Collections.reverse(listAttrHelpBean);
        return listAttrHelpBean;
    }

    public List<PropValueHelpBean> getPropHelpsBeans(String codeName, String attrName) {
        listPropHelpBean.clear();
        setPropBeanListCallback();
        SoftEngine.getInstance().getCodeHelpDoc(codeName, attrName);
        Collections.reverse(listPropHelpBean);
        return listPropHelpBean;
    }

    //获取所有码制使能回调函数
    private void setCodeEnableListCallback() {
        SoftEngine.getInstance().setInterfaceCodeAttrProp(new SoftEngine.InterfaceCodeAttrProp() {
            @Override
            public void onCodeAttrPropCallback(String codeName, String fullCodeName, String codeType, String attrName, String attrNickName, String attrType, int value, String propNote) {
                if (codeName == null) {
                    return;
                }

                switch (codeType) {
                    case "1D":
                        if (!codeSet.contains(codeName)) {
                            codeSet.add(codeName);
                            listCodeEnable1D.add(new CodeEnableBean(codeName, fullCodeName, codeType, attrName, attrNickName, attrType, value + "", propNote));
                        }
                        break;
                    case "2D":
                        if (!codeSet.contains(codeName)) {
                            codeSet.add(codeName);
                            listCodeEnable2D.add(new CodeEnableBean(codeName, fullCodeName, codeType, attrName, attrNickName, attrType, value + "", propNote));
                        }
                        break;
                    case "OCR":
                        if (!codeSet.contains(codeName)) {
                            codeSet.add(codeName);
                            listCodeEnableOCR.add(new CodeEnableBean(codeName, fullCodeName, codeType, attrName, attrNickName, attrType, value + "", propNote));
                        }
                        break;
                    case "POST":
                        if (!codeSet.contains(codeName)) {
                            codeSet.add(codeName);
                            listCodeEnableOther.add(new CodeEnableBean(codeName, fullCodeName, codeType, attrName, attrNickName, attrType, value + "", propNote));
                        }
                        break;
                    default:
                        Log.e(TAG, "codeType: " + codeType);
                        break;
                }
            }
        });
    }

    public void updataOCRCodeEnable(String codeName,String enable) {
        for (CodeEnableBean item : listCodeEnableOCR) {
            if(item.getCodeName().equals(codeName)){
                item.setEnableValue(enable);
                break;
            }
        }
    }

    //获取某个码制的所有设置项回调函数
    private void setAttrBeanListCallback() {
        SoftEngine.getInstance().setInterfaceCodeAttrProp(new SoftEngine.InterfaceCodeAttrProp() {
            @Override
            public void onCodeAttrPropCallback(String codeName, String fullCodeName, String codeType, String attrName, String attrNickName, String attrType, int value, String propNote) {
                listAttrHelpBean.add(new AttrHelpBean(attrName, attrNickName, attrType, value, propNote));
            }
        });
    }

    //获取某个码制的某个多选设置项的选项回调函数
    private void setPropBeanListCallback() {
        SoftEngine.getInstance().setInterfaceCodeAttrProp(new SoftEngine.InterfaceCodeAttrProp() {
            @Override
            public void onCodeAttrPropCallback(String codeName, String fullCodeName, String codeType, String attrName, String attrNickName, String attrType, int value, String propNote) {
                listPropHelpBean.add(new PropValueHelpBean(value, propNote));
            }
        });
    }

    public byte[] getImageLast() {
        return SoftEngine.getInstance().getLastImage();
    }

}
