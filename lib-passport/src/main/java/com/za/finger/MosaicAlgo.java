package com.za.finger;

public class MosaicAlgo
{
    static
    {
        System.loadLibrary("MosaicAlgo");
    }
    public static native int InitDistortion(byte [] distortionData);
    public static native int ReleaseDistortion();
    public static native int ImageMosaic(byte [] src , byte [] dest , int [] destWidth , int [] destHeight);

}
