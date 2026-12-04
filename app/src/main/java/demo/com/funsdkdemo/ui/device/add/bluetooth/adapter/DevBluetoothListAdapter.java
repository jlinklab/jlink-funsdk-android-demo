package demo.com.funsdkdemo.ui.device.add.bluetooth.adapter;

import static com.constant.SDKLogConstant.APP_BLE;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.lib.FunSDK;
import com.lib.sdk.bean.StringUtils;
import com.lib.sdk.bean.bluetooth.XMBleInfo;
import com.manager.db.DevDataCenter;
import com.manager.db.XMDevInfo;
import com.utils.LogUtils;
import com.xm.ui.widget.ListSelectItem;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import demo.com.funsdkdemo.R;
import demo.com.funsdkdemo.ui.device.add.bluetooth.DevBluetoothConnectActivity;
import demo.com.funsdkdemo.ui.device.add.bluetooth.listener.IDevBlueToothView;

public class DevBluetoothListAdapter extends RecyclerView.Adapter<DevBluetoothListAdapter.ViewHolder> {
    private List<XMBleInfo> bleInfoList = new ArrayList<>();
    private HashMap<String, Integer> rssiMap = new HashMap<>();
    private HashMap<String, Integer> progressMap = new HashMap<>();
    private IDevBlueToothView iDevBlueToothView;

    public DevBluetoothListAdapter(IDevBlueToothView iDevBlueToothView) {
        this.iDevBlueToothView = iDevBlueToothView;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int i) {
        return new ViewHolder(LayoutInflater.from(viewGroup.getContext()).inflate(R.layout.adapter_dev_bluetooth_list, null));
    }

    @Override
    public void onBindViewHolder(@NonNull DevBluetoothListAdapter.ViewHolder viewHolder, int i) {
        XMBleInfo bleInfo = bleInfoList.get(i);
        viewHolder.lsiDevBluetooth.setTip(bleInfo.getMac() + " " + rssiMap.get(bleInfo.getMac()));
        viewHolder.lsiDevBluetooth.setTitle(bleInfo.getDevSn());
        viewHolder.pbWaiting.setTag("waiting:" + bleInfo.getMac());
        viewHolder.lsiDevBluetooth.setTag("completed:" + bleInfo.getMac());

        Integer progress = progressMap.get(bleInfo.getMac());
        if (progress != null) {
            if (progress != 100) {
                viewHolder.pbWaiting.setProgress(progress);
            } else {
                viewHolder.lsiDevBluetooth.setRightText(viewHolder.lsiDevBluetooth.getContext().getString(R.string.completed));
            }
        } else {
            viewHolder.lsiDevBluetooth.setRightText(viewHolder.lsiDevBluetooth.getContext().getString(R.string.not_paired));
        }
    }

    @Override
    public int getItemCount() {
        return bleInfoList == null ? 0 : bleInfoList.size();
    }

    /**
     * 添加数据
     *
     * @param bleInfo
     */
    public void setData(XMBleInfo bleInfo) {
        if (!rssiMap.containsKey(bleInfo.getMac())) {
            bleInfoList.add(bleInfo);
            notifyDataSetChanged();
        }

        rssiMap.put(bleInfo.getMac(), bleInfo.getRssi());
        updateRssi(bleInfo.getMac(), bleInfo.getRssi());
    }

    /**
     * 获取单个数据
     *
     * @param position
     * @return
     */
    public XMBleInfo getData(int position) {
        if (bleInfoList != null && position < bleInfoList.size()) {
            return bleInfoList.get(position);
        }

        return null;
    }

    /**
     * 根据MAC地址获取蓝牙信息
     *
     * @param mac
     * @return
     */
    public XMBleInfo getData(String mac) {
        if (mac != null) {
            for (XMBleInfo bleInfo : bleInfoList) {
                if (bleInfo != null && StringUtils.contrast(bleInfo.getMac(), mac)) {
                    return bleInfo;
                }
            }
        }

        return null;
    }

    /**
     * 删除数据
     *
     * @param devInfo
     */
    public void removeData(XMDevInfo devInfo) {
        if (bleInfoList != null && bleInfoList.contains(devInfo)) {
            bleInfoList.remove(devInfo);
            notifyDataSetChanged();
        }
    }

    /**
     * 清除所有数据
     */
    public void clearData() {
        if (progressMap != null) {
            progressMap.clear();
        }

        if (bleInfoList != null) {
            bleInfoList.clear();
        }

        if (rssiMap != null) {
            rssiMap.clear();
        }

        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        ListSelectItem lsiDevBluetooth;
        ProgressBar pbWaiting;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            lsiDevBluetooth = itemView.findViewById(R.id.lsi_dev_bluetooth_name);
            lsiDevBluetooth.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    XMBleInfo bleInfo = bleInfoList.get(getAdapterPosition());
                    if (iDevBlueToothView != null) {
                        iDevBlueToothView.onDevBleItemSelected(bleInfo);
                    }
                }
            });

            pbWaiting = lsiDevBluetooth.getRightExtraView().findViewById(R.id.pb_waiting);
        }
    }

    /**
     * 显示配对等待
     */
    public void setProgress(String mac, int progress) {
        progressMap.put(mac, progress);
        RecyclerView recyclerView = iDevBlueToothView.getRecyclerView();
        if (recyclerView != null) {
            ListSelectItem listSelectItem = recyclerView.findViewWithTag("completed:" + mac);
            listSelectItem.setRightText("");
            ProgressBar progressBar = recyclerView.findViewWithTag("waiting:" + mac);
            progressBar.setVisibility(View.VISIBLE);
            progressBar.setProgress(progress);
            if (progress == 100) {
                progressBar.setVisibility(View.GONE);
                listSelectItem.setRightText(listSelectItem.getContext().getString(R.string.completed));
            }
        }
    }

    /**
     * 更新蓝牙接收信号的强度
     *
     * @param mac
     * @param rssi
     */
    private void updateRssi(String mac, int rssi) {
        RecyclerView recyclerView = iDevBlueToothView.getRecyclerView();
        if (recyclerView != null) {
            ListSelectItem listSelectItem = recyclerView.findViewWithTag("completed:" + mac);
            listSelectItem.setTip(mac + " " + rssi);
        }
    }
}
