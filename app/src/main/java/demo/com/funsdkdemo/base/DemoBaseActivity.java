package demo.com.funsdkdemo.base;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;

import com.xm.activity.base.XMBaseActivity;
import com.xm.activity.base.XMBasePresenter;
import com.xm.ui.widget.XTitleBar;

import java.util.Locale;

import demo.com.funsdkdemo.R;
import demo.com.funsdkdemo.app.SDKDemoApplication;
import demo.com.funsdkdemo.ui.dialog.PermissionDialog;
import demo.com.funsdkdemo.utils.MobileInfoUtils;
import demo.com.funsdkdemo.utils.StatusBarUtils;
import demo.com.funsdkdemo.utils.ViewCompatUtils;
import io.reactivex.functions.Consumer;

/**
 * 动态申请权限封装 Activity（Android 6.0 以上）
 * Dynamically apply for permission
 * Created by hanzhenbo on 2017-06-28.
 */

public abstract class DemoBaseActivity <T extends XMBasePresenter> extends XMBaseActivity<T> {
    public static final String androidDoc = "https://docs.jftech.com/docs?menusId=ab0ed73834f54368be3e375075e27fb2&siderId=45357c529496431590a7e3463b7cc520&lang=" + Locale.getDefault().getLanguage();

    protected XTitleBar titleBar;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (titleBar != null) {
            titleBar.setBottomTip(getClass().getName());
        }

        if (getApplication() instanceof SDKDemoApplication) {
            ((SDKDemoApplication) getApplication()).addActivity(this);
        }
    }

    private boolean isInit = false;

    // 布局根 id 已不再叫 xm_root_layout，SDK 找不到根时会跳过整页翻译
    @Override
    protected ViewGroup getRootLayout() {
        return (ViewGroup) findViewById(android.R.id.content);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(!isInit){
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                StatusBarUtils.setRootView(this);
            }
            isInit = true;
        }

    }

    protected boolean checkLocationService() {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.LOLLIPOP_MR1) {
            LocationManager locationManager = (LocationManager) this.getSystemService(Context.LOCATION_SERVICE);
            boolean isOpenGPS = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
            return isOpenGPS;
        } else {
            return true;
        }
    }

    public void openBrowser(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse(url));
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        }
    }
}
