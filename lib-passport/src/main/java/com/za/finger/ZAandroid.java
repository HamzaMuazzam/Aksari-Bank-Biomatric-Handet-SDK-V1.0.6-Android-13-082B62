package com.za.finger;

import android.util.Log;

public class ZAandroid {

	public native int InitORCDev(int handle);
	public native int CloseORCDev();
	public native int ORCString(byte[] mrz1,byte[] mrz2 ,byte[] mrz3 );
	public native int ORCImage(int mode,byte[] image,int[] w ,int[] h);
	public native int ORCReadPara(byte[] flashBuffer);


	static {
		System.loadLibrary("ZAandroid_ocr");
	}
}
