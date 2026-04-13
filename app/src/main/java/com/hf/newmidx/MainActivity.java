package com.hf.newmidx;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AlertDialog;

import com.dawn.java.ui.homePage.HomeActivity;
import com.eyecool.iris.IrisMainActivity;
import com.hf.newmidx.databinding.ActivityMainBinding;
import com.hf.newmidx.facepass.ScanFaceActivity;
import com.hf.newmidx.fingerprint.FingerPrintWithDBActivity;
import com.hf.newmidx.qrbarcode.ScanActivity;
import com.hf.newmidx.uhf.UhfActivity;
import com.hf.passport.ui.CameraActivity;
import com.hf.passport.ui.OCRActivity;
import com.hf.passport.ui.PassportActivity;

public class MainActivity extends BaseActivity {

    ActivityMainBinding mainBinding;

    EasyPermission easyPermission;

    String function = "";

    @Override
    public void onCreateBase(Bundle bundle) {
        mainBinding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(mainBinding.getRoot());

        function = getResources().getString(R.string.function);

        easyPermission = new EasyPermission(MainActivity.this);

        mainBinding.actionbar.titleStyle(getString(R.string.app_name));

        mainBinding.module.setText(Build.MODEL + "-" + Build.DISPLAY);
        mainBinding.vn.setText("version_name:" + getVersionName());
        mainBinding.vc.setText("version_code:" + getVersionCode() + "");

        mainBinding.llFinger.setOnClickListener(v -> {
            if (!easyPermission.manage_storage(MainActivity.this)) {
                return;
            }
            easyPermission.storage(allGranted -> {
                if (allGranted) {
                    easyPermission.phone(allGranted2 -> {
                        if (allGranted2) {
                            startActivity(new Intent(MainActivity.this, FingerPrintWithDBActivity.class));
                        }
                    });
                }
            });
        });

        if (!function.equals("all")) {
            mainBinding.llScan.setVisibility(View.GONE);
        } else {
            mainBinding.llScan.setVisibility(View.VISIBLE);
            mainBinding.llScan.setOnClickListener(v -> {
                if (!easyPermission.manage_storage(MainActivity.this)) {
                    return;
                }
                easyPermission.storageAndCameraPhoneState(allGranted -> {
                    if (allGranted) {
                        if (MODEL.contains("FP07")) {
                            startActivity(new Intent(MainActivity.this, ScanActivity.class));
                        } else {
                            startActivity(new Intent(MainActivity.this, HomeActivity.class));
                        }
                    }
                });
            });
        }

        if (!function.equals("all")) {
            mainBinding.llUhf.setVisibility(View.GONE);
        } else {
            mainBinding.llUhf.setVisibility(View.VISIBLE);
            mainBinding.llUhf.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, UhfActivity.class)));
        }

        if (!function.equals("all")) {
            mainBinding.llIris.setVisibility(View.GONE);
        } else {
            mainBinding.llIris.setVisibility(View.VISIBLE);
            mainBinding.llIris.setOnClickListener(v -> {
                if (!easyPermission.manage_storage(MainActivity.this)) {
                    return;
                }
                easyPermission.storageAndCameraPhoneState(allGranted -> {
                    if (allGranted) {
                        startActivity(new Intent(MainActivity.this, IrisMainActivity.class));
                    }
                });
            });
        }

        mainBinding.llScanface.setOnClickListener(v -> {
            if (!easyPermission.manage_storage(MainActivity.this)) {
                return;
            }
            easyPermission.storageAndCameraPhoneState(allGranted -> {
                if (allGranted) {
                    startActivity(new Intent(MainActivity.this, ScanFaceActivity.class));
                }
            });
        });

        if (!function.equals("all")) {
            mainBinding.llScanPassport.setVisibility(View.GONE);
        } else {
            mainBinding.llScanPassport.setVisibility(View.VISIBLE);
            mainBinding.llScanPassport.setOnClickListener(v -> {
                if (!easyPermission.manage_storage(MainActivity.this)) {
                    return;
                }
                easyPermission.storageAndCameraPhoneState(allGranted2 -> {
                    if (allGranted2) {
                        showListDialog();
//                    startActivity(new Intent(MainActivity.this, CameraActivity.class));
//                    startActivity(new Intent(MainActivity.this, PassportActivity.class));
                    }
                });
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        new Handler().postDelayed(() -> startActivity(new Intent(MainActivity.this, FingerPrintWithDBActivity.class)), 2000);
    }

    private void showListDialog() {
        // 定义列表项
        String[] items = new String[]{getString(R.string.item_fast), getString(R.string.item_ocr), getString(R.string.item_ocr_new)};

        // 创建一个数组适配器
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);

        // 创建一个AlertDialog构建器
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select an item");
        builder.setAdapter(adapter, (dialog, which) -> {
            // 当用户选择列表中的项时，执行一些操作
            // 这里我们只是显示所选的项
            String selectedItem = adapter.getItem(which);
            dialog.dismiss();
            // 你可以在这里更新UI，例如显示所选的项
            if (0 == which) {
                startActivity(new Intent(MainActivity.this, PassportActivity.class));
            } else if (1 == which) {
                startActivity(new Intent(MainActivity.this, CameraActivity.class));
            } else {
                startActivity(new Intent(MainActivity.this, OCRActivity.class));
            }
        });

        // 创建并显示AlertDialog
        AlertDialog dialog = builder.create();
        dialog.show();
    }
}
