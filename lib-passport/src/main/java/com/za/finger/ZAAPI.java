package com.za.finger;


import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.util.Log;

import java.io.DataOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;

public class ZAAPI {

	public final int VendorId = 0x2109;
	public final int ProductId = 0x7638;
	public final int ZAZ_OK = 0x00;
	public final int ZAZ_COMM_ERR = 0x01;
	public final int ZAZ_NO_FINGER = 0x02;
	public final int ZAZ_GET_IMG_ERR = 0x03;
	public final int ZAZ_FP_TOO_DRY = 0x04;
	public final int ZAZ_FP_TOO_WET = 0x05;
	public final int ZAZ_FP_DISORDER = 0x06;
	public final int ZAZ_LITTLE_FEATURE = 0x07;
	public final int ZAZ_NOT_MATCH = 0x08;
	public final int ZAZ_NOT_SEARCHED = 0x09;
	public final int ZAZ_MERGE_ERR = 0x0a;
	public final int ZAZ_ADDRESS_OVER = 0x0b;
	public final int ZAZ_READ_ERR = 0x0c;
	public final int ZAZ_UP_TEMP_ERR = 0x0d;
	public final int ZAZ_RECV_ERR = 0x0e;
	public final int ZAZ_UP_IMG_ERR = 0x0f;
	public final int ZAZ_DEL_TEMP_ERR = 0x10;
	public final int ZAZ_CLEAR_TEMP_ERR = 0x11;
	public final int ZAZ_SLEEP_ERR = 0x12;
	public final int ZAZ_INVALID_PASSWORD = 0x13;
	public final int ZAZ_RESET_ERR = 0x14;
	public final int ZAZ_INVALID_IMAGE = 0x15;
	public final int ZAZ_HANGOVER_UNREMOVE = 0x17;

	public final int CHAR_BUFFER_A = 0x01;
	public final int CHAR_BUFFER_B = 0x02;
	public final int MODEL_BUFFER = 0x03;

	private String TAG = "ZAZAPI";
	private int isonline = 0;
	private int isbus = 0;

	public int ishavepara = 0;
	byte[] ab_buffer = new byte[4*1024];
	private ZAandroid a6 = new ZAandroid();
	private MosaicAlgo ma = new MosaicAlgo();

	public int opendevice(Context  env)
	{
		int rootqx;
		int status = -1;
		int DEV_ADDR = 0xffffffff;
		byte[] pPassword = new byte[4];
		isusbfinshed = 3;
		rootqx = 0;
        if(isbus!=0)return -101;
        isbus = 1;

		if( 0 == rootqx)
		{
			Log.i(TAG,"use by not root ");
			device = null;
			isusbfinshed  = 0;
			int fd = 0;
			isusbfinshed = getrwusbdevices(env);
			//skipshow("watting a time");
			Log.i(TAG,"waiting user put root ");
			if(WaitForInterfaces() == false)  {
                status = -1;
			}
			else {
                fd = OpenDeviceInterfaces();
                if (fd == -1) {
                    status = -2;
                }
                else {
                    status = a6.InitORCDev(fd);
                    if (status == 0) {
                        isonline = 1;
                        status = 1;
                    }
                    else{
                        status = -3;
                    }

                }
            }
		}
        isbus=0;
		return status;
	}
	public int closedevice()
	{   if(isonline!=1)return -100;
		if(isbus!=0)return -101;
		isbus = 1;
		int ret = a6.CloseORCDev();
		isbus = 0;
		return ret;
	}

	//获取原图参数说明
	//int mode :采集模式  0-raw图像   1-bmp图像
	//byte[] mrzimage : 图像数据，模式0为raw图像内存   模式1为bmp图像内存
	//int[] w ：图像宽
	//int[] h ：图像高
	public int readimage(int mode,byte[] mrzimage,int[] w ,int[] h ){
		if(isonline!=1)return -100;
		if(isbus!=0)return -101;
		isbus = 1;
		int ret = a6.ORCImage(mode,mrzimage,w,h);
		isbus = 0;
		return ret;
	}
	public int readorc(byte[] mrz1,byte[] mrz2 ,byte[] mrz3 ){
		if(isonline!=1)return -100;
		if(isbus!=0)return -101;
		isbus = 1;
		int ret = a6.ORCString(mrz1,mrz2,mrz3);
		isbus = 0;
		return ret;
	}

	public int readpara(byte[] ab_buffer ){
		if(isonline!=1)return -100;
		if(isbus!=0)return -101;
		isbus = 1;
		int ret = a6.ORCReadPara(ab_buffer);
		isbus = 0;
		return ret;
	}



	//MRZ图像参数说明
	//int mode :模式  0-来源设备参数   1-来源文件
	//byte[] in_buffer:输入参数
	//byte[] mrzimage : 图像数据，模式0为raw图像内存   模式1为bmp图像内存
	//int[] w ：图像宽
	//int[] h ：图像高
	public  int imagemake(int mode,byte[] in_buffer ,byte[] src_buffer,int[] destWidth,int[] destHeight,byte[] dest_buffer)
	{
	//	if(isonline!=1)return -100;
		if(isbus!=0)return -101;
		isbus = 1;
		int ret = 1;
		//暂时拼接后的图像长宽是固定的,但为了更好的兼容,还是先读取一下
		if(mode==0) {
			if (ishavepara == 0) {
				ret = a6.ORCReadPara(ab_buffer);
				Log.e(TAG, "ORCReadPara :" + ret);
			}
			if (ret == 1) {
				ishavepara = 1;
				ret = ma.InitDistortion(ab_buffer);
				Log.e(TAG, "ab_buffer 1 :" + ab_buffer[0] + " " + ab_buffer[1]);
				Log.e(TAG, "InitDistortion :" + ret);
				System.arraycopy(ab_buffer,0,in_buffer,0,ab_buffer.length);
			}

		}
	 	else {
			System.arraycopy(in_buffer,0,ab_buffer,0,in_buffer.length);
			ret = ma.InitDistortion(ab_buffer);
			Log.e(TAG, "ab_buffer 2 :" + ab_buffer[0] + " " + ab_buffer[1]);
	 	}
		if(ret !=1)			return ret;
		ret = ma.ImageMosaic(src_buffer , null , destWidth , destHeight);
		Log.e(TAG , "ImageMosaic :" + ret);
		Log.e(TAG , "destWidth :" + destWidth[0]);
		Log.e(TAG , "destHeight :" + destHeight[0]);
		dest_buffer = new byte[destWidth[0] * destHeight[0]];
		ret = ma.ImageMosaic(src_buffer , dest_buffer , destWidth , destHeight);
		Log.e(TAG , "ImageMosaic :" + ret);
		isbus = 0;
		return ret;
	}



	private UsbManager mDevManager = null;
	private PendingIntent permissionIntent = null;
	private UsbInterface intf = null;
	private UsbDeviceConnection connection = null;
	private UsbDevice device = null;
	public int isusbfinshed = 0;
	private static final String ACTION_USB_PERMISSION = "com.android.example.USB_PERMISSION";
	public int getrwusbdevices(Context env) {

		mDevManager = ((UsbManager) env.getSystemService(Context.USB_SERVICE));
		permissionIntent = PendingIntent.getBroadcast(env, 0, new Intent(ACTION_USB_PERMISSION), 0);
		IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
		env.registerReceiver(mUsbReceiver, filter);
		//this.registerReceiver(mUsbReceiver, new IntentFilter(UsbManager.ACTION_USB_DEVICE_DETACHED));
		HashMap<String, UsbDevice> deviceList = mDevManager.getDeviceList();
		if (true) Log.e(TAG, "news:" + "mDevManager");


		for (UsbDevice tdevice : deviceList.values()) {
			Log.i(TAG,	tdevice.getDeviceName() + " "+ Integer.toHexString(tdevice.getVendorId()) + " "
					+ Integer.toHexString(tdevice.getProductId()));
			if (tdevice.getVendorId() == 0x2109 && (tdevice.getProductId() == 0x7638))
			{
				Log.e(TAG, " 指纹设备准备好了 ");
				mDevManager.requestPermission(tdevice, permissionIntent);
				return 1;
			}
		}
		Log.e(TAG, "news:" + "mDevManager  end");
		return 2;
	}

	private final BroadcastReceiver mUsbReceiver = new BroadcastReceiver() {
		public void onReceive(Context context, Intent intent) {
			context.unregisterReceiver(mUsbReceiver);
			isusbfinshed = 0;
			String action = intent.getAction();
			if (ACTION_USB_PERMISSION.equals(action)) {
				synchronized (context) {
					device = (UsbDevice) intent	.getParcelableExtra(UsbManager.EXTRA_DEVICE);
					Log.e("BroadcastReceiver","3333");
					if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
						if (device != null) {
							if (true) Log.e(TAG, "Authorize permission " + device);
							isusbfinshed = 1;
						}
					}
					else {
						if (true) Log.e(TAG, "permission denied for device " + device);
						device=null;
						isusbfinshed = 2;

					}
				}
			}
		}
	};

	private void Sleep(int times)
	{
		try {
			Thread.sleep(times);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	public boolean WaitForInterfaces() {

		while (device==null || isusbfinshed == 0) {
			Sleep(10);
			if(isusbfinshed == 2)break;
			if(isusbfinshed == 3)break;
		}
		if(isusbfinshed == 2)
			return false;
		if(isusbfinshed == 3)
			return false;
		return true;
	}

	public int OpenDeviceInterfaces() {
		UsbDevice mDevice = device;
		Log.d(TAG, "setDevice " + mDevice);
		int fd = -1;
		if (mDevice == null) return -1;
		connection = mDevManager.openDevice(mDevice);
		if (!connection.claimInterface(mDevice.getInterface(0), true)) return -1;

		if (mDevice.getInterfaceCount() < 1) return -1;
		intf = mDevice.getInterface(0);

		if (intf.getEndpointCount() == 0) 	return -1;

		if ((connection != null)) {
			if (true) Log.e(TAG, "open connection success!");
			fd = connection.getFileDescriptor();
			return fd;
		}
		else {
			if (true) Log.e(TAG, "finger device open connection FAIL");
			return -1;
		}
	}

}
