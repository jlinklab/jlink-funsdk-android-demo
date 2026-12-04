package demo.com.funsdkdemo.ui.adapter;

import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.recyclerview.widget.RecyclerView;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.constant.DeviceConstant;
import com.lib.FunSDK;
import com.lib.sdk.bean.StringUtils;
import com.lib.sdk.bean.share.OtherShareDevUserBean;
import com.manager.db.DevDataCenter;
import com.manager.db.XMDevInfo;
import com.manager.device.config.mqtt.DevStateNotifyMqttManager;
import com.manager.device.config.shadow.DevShadowManager;
import com.manager.device.config.shadow.OnDevShadowManagerListener;
import com.manager.device.config.shadow.ShadowConfigEnum;
import com.utils.LogUtils;
import com.xm.ui.widget.ListSelectItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import demo.com.funsdkdemo.R;

import static com.constant.SDKLogConstant.APP_WEB_SOCKET;
import static com.manager.account.share.ShareInfo.SHARE_ACCEPT;
import static com.manager.account.share.ShareInfo.SHARE_NOT_YET_ACCEPT;
import static com.manager.account.share.ShareInfo.SHARE_REJECT;

/**
 * Created by hws on 2018-10-10.
 */

public class DevListAdapter extends RecyclerView.Adapter<DevListAdapter.ViewHolder> implements
        DevStateNotifyMqttManager.OnDevStateNotifyListener {
    private RecyclerView recyclerView;
    private List<HashMap<String, Object>> data;
    private HashMap<String, Bundle> isSupportInterDevLink = new HashMap<>();//缓存是否支持设备之间联动
    private DevStateNotifyMqttManager devStateNotifyManager;
    public static final String[] DEV_STATE = new String[]{
            FunSDK.TS("Offline"),//离线
            FunSDK.TS("Online"),//在线
            FunSDK.TS("Sleep"),//休眠
            FunSDK.TS("WakeUp"),//唤醒中
            FunSDK.TS("Wake"),//已唤醒
            FunSDK.TS("Not awakened"),//不可唤醒
            FunSDK.TS("Ready to sleep")//准备休眠中
    };

    public DevListAdapter(Application application, RecyclerView recyclerView, ArrayList<HashMap<String, Object>> data, OnItemDevClickListener ls) {
        this.recyclerView = recyclerView;
        this.data = data;
        this.onItemDevClickListener = ls;
        devStateNotifyManager = DevStateNotifyMqttManager.getInstance(application);
        devStateNotifyManager.addNotifyListener(this);
        devStateNotifyManager.connectMqtt();//连接MQTT
        DevShadowManager.getInstance().addDevShadowListener(onDevShadowManagerListener);
    }


    /**
     * 影子服务配置
     */
    private OnDevShadowManagerListener onDevShadowManagerListener = new OnDevShadowManagerListener() {
        @Override
        public void onDevShadowConfigResult(String devId, String configData, int errorId) {
            if (errorId >= 0 && configData != null) {
                //解析影子服务器返回的数据，如果有NetWork.LANLinkageBindInfo返回，表示支持联动
                HashMap hashMap = JSON.parseObject(configData, HashMap.class);
                JSONObject jsonObject = (JSONObject) hashMap.get("data");
                if (jsonObject != null && jsonObject.containsKey(ShadowConfigEnum.FunEnum.LAN_LINK_BIND_INFO.getFieldName())) {
                    jsonObject = jsonObject.getJSONObject(ShadowConfigEnum.FunEnum.LAN_LINK_BIND_INFO.getFieldName());
                    Integer otherDevBindAttr = 0;
                    String linkSn = null;
                    String linkPin = null;
                    boolean isBind = false;
                    if (jsonObject != null) {
                        if (jsonObject.containsKey("BindAttr")) {
                            //自身绑定属性
                            //0：无  1：主设备（摇头机）2：从设备（门锁）
                            otherDevBindAttr = jsonObject.getInteger("BindAttr");
                        }

                        if (jsonObject.containsKey("BindList")) {
                            //绑定设备列表
                            JSONArray jsonArray = jsonObject.getJSONArray("BindList");
                            if (jsonArray != null && jsonArray.size() > 0) {
                                jsonObject = jsonArray.getJSONObject(0);
                                if (jsonObject != null && jsonObject.containsKey("SN")) {
                                    linkSn = jsonObject.getString("SN");//发给摇头机时：门锁序列号前十二位 发给门锁时：摇头机序列号前十二位
                                    linkPin = jsonObject.getString("PIN");//六位PIN码

                                    //如果linkSn不是NoBound就表示已经被关联了
                                    if (!StringUtils.isStringNULL(linkSn) && !StringUtils.contrast(linkSn, "NoBound")) {
                                        isBind = true;
                                    }
                                }
                            }
                        }

                        Bundle bundle = new Bundle();
                        bundle.putInt("bindAttr", otherDevBindAttr);
                        bundle.putString("bindSn", linkSn);
                        bundle.putString("pin", linkPin);
                        bundle.putBoolean("isBind", isBind);
                        isSupportInterDevLink.put(devId, bundle);
                        if (recyclerView != null) {
                            Button btnInterDevLinkage = recyclerView.findViewWithTag("inter_dev_linkage:" + devId);
                            if (btnInterDevLinkage != null) {
                                btnInterDevLinkage.setVisibility(View.VISIBLE);
                            }
                        }
                    }
                }
            }

        }

        @Override
        public void onSetDevShadowConfigResult(String devId, boolean isSuccess, int errorId) {
        }

        @Override
        public void onLinkShadow(String s, int i) {

        }

        @Override
        public void onUnLinkShadow(String s, int i) {

        }

        @Override
        public void onLinkShadowDisconnect() {

        }
    };

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.adapter_dev_list, parent, false);
        ViewHolder viewHolder = new ViewHolder(view);
        return viewHolder;
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        String devId = (String) data.get(position).get("devId");
        String devName = (String) data.get(position).get("devName");
        holder.lsiDevInfo.setTip(devId);
        holder.lsiDevInfo.setRightText(DEV_STATE[(int) data.get(position).get("devState")]);

        XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo(devId);
        String strShareState = "";
        if (devInfo != null) {
            if (devInfo.isShareDev()) {
                Context context = holder.lsiDevInfo.getContext();
                strShareState = context.getString(R.string.from_share_dev);
                OtherShareDevUserBean otherShareDevUserBean = devInfo.getOtherShareDevUserBean();
                if (otherShareDevUserBean != null) {
                    int iShareState = otherShareDevUserBean.getShareState();
                    if (iShareState == SHARE_ACCEPT) {
                        strShareState = strShareState + "[" + context.getString(R.string.share_accept) + "]";
                    } else if (iShareState == SHARE_NOT_YET_ACCEPT) {
                        strShareState = strShareState + "[" + context.getString(R.string.share_not_yet_accept) + "]";
                    } else if (iShareState == SHARE_REJECT) {
                        strShareState = strShareState + "[" + context.getString(R.string.share_reject) + "]";
                    }
                }
            }
        }
        holder.lsiDevInfo.setTitle(devName + " " + strShareState);
        holder.lsiDevInfo.setTag(devId + ":state");
        holder.lsiDevInfo.setTag(devId);
        holder.btnInterDevLinkage.setTag("inter_dev_linkage:" + devId);
        //如果是来自分享的设备，需要隐藏分享管理
        //the device from shared,need hide the share management
        if (!DevDataCenter.getInstance().isLoginByAccount() || (devInfo != null && devInfo.isShareDev())) {
            holder.btnTurnToShareManage.setVisibility(View.GONE);
        } else {
            holder.btnTurnToShareManage.setVisibility(View.VISIBLE);
        }

        //如果有缓存的话，直接判断，没有的话需要从影子服务器获取
        if (isSupportInterDevLink.containsKey(devId)) {
            holder.btnInterDevLinkage.setVisibility(View.VISIBLE);
        } else {
            holder.btnInterDevLinkage.setVisibility(View.GONE);
            DevShadowManager.getInstance().getDevCfgsFromShadowService(devId, ShadowConfigEnum.FunEnum.LAN_LINK_BIND_INFO.getFieldName());
        }

        if (DevDataCenter.getInstance().isLowPowerDev(devId)) {
            holder.btnWakUpMaster.setVisibility(View.VISIBLE);
        } else {
            holder.btnWakUpMaster.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return data != null ? data.size() : 0;
    }

    public void setData(ArrayList<HashMap<String, Object>> data) {
        this.data = data;
        notifyDataSetChanged();
    }

    public void release() {
        if (devStateNotifyManager != null) {
            devStateNotifyManager.release();
        }

        DevShadowManager.getInstance().removeDevShadowListener(onDevShadowManagerListener);
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ListSelectItem lsiDevInfo;
        Button btnTurnToAlarmMsg;//跳转到报警消息  jump to alarm message
        Button btnTurnToPushSet;//跳转到推送设置   jump to push Settings
        Button btnTurnToCloudService;//跳转到云服务 jump to the cloud service

        Button btnTurnToCloudPlayBack;//跳转到云回放 jump to the cloud playback
        Button btnModifyDevName;//修改设备名称  change the device name
        Button btnTurnToShareManage;//跳转到分享管理  go to Share Management
        Button btnLocalDevUserPwd;//本地设备登录名和密码 local device login name and password
        Button btnWakUpMaster;//唤醒主控
        Button btnPingTest;//Ping
        Button btnSdPlayback;//SD卡录像回放 SD Playback
        Button btnInterDevLinkage;//门锁和其他摇头机之间的联动，该功能通过影子服务来判断是否支持 "The linkage between the door lock and other pan-tilt cameras is determined by the shadow service to ascertain its support."
        Button btnDevAbility;//设备能力集
        Button btnUpdateDevToken;//更新设备Token
        Button btnRetrieveDevPwd;//重置设备密码

        public ViewHolder(final View itemView) {
            super(itemView);
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (onItemDevClickListener != null) {
                        int index = getAdapterPosition();
                        XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(index).get("devId"));
                        onItemDevClickListener.onItemClick(index, devInfo);
                    }
                }
            });
            itemView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View view) {
                    if (onItemDevClickListener != null) {
                        int index = getAdapterPosition();
                        XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(index).get("devId"));
                        return onItemDevClickListener.onLongItemClick(index, devInfo);
                    }
                    return false;
                }
            });

            lsiDevInfo = itemView.findViewById(R.id.lsi_dev_info);
            btnTurnToAlarmMsg = itemView.findViewById(R.id.btn_turn_to_alarm_msg);
            btnTurnToAlarmMsg.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onItemDevClickListener != null) {
                        int index = getAdapterPosition();
                        onItemDevClickListener.onTurnToAlarmMsg(index);
                    }
                }
            });

            //该功能只有JF账号登录后才会显示
            btnTurnToAlarmMsg.setVisibility(DevDataCenter.getInstance().isLoginByAccount() ? View.VISIBLE : View.GONE);

            btnTurnToPushSet = itemView.findViewById(R.id.btn_turn_to_push_set);
            btnTurnToPushSet.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToPushSet(getAdapterPosition());
                    }
                }
            });

            btnTurnToPushSet.setVisibility(DevDataCenter.getInstance().isLoginByAccount() ? View.VISIBLE : View.GONE);

            btnTurnToCloudService = itemView.findViewById(R.id.btn_turn_to_cloud_service);
            btnTurnToCloudService.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToCloudService(getAdapterPosition());
                    }
                }
            });

            btnTurnToCloudService.setVisibility(DevDataCenter.getInstance().isLoginByAccount() ? View.VISIBLE : View.GONE);

            btnTurnToCloudPlayBack = itemView.findViewById(R.id.btn_turn_to_cloud_playback);
            btnTurnToCloudPlayBack.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToCloudPlayBack(getAdapterPosition());
                    }
                }
            });

            btnTurnToCloudPlayBack.setVisibility(DevDataCenter.getInstance().isLoginByAccount() ? View.VISIBLE : View.GONE);

            btnModifyDevName = itemView.findViewById(R.id.btn_modify_dev_name);
            btnModifyDevName.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onModifyDevName(getAdapterPosition(), devInfo);
                    }
                }
            });

            btnTurnToShareManage = itemView.findViewById(R.id.btn_share_dev);
            btnTurnToShareManage.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onShareDevManage(getAdapterPosition(), devInfo);
                    }
                }
            });
            btnTurnToShareManage.setVisibility(DevDataCenter.getInstance().isLoginByAccount() ? View.VISIBLE : View.GONE);

            btnLocalDevUserPwd = itemView.findViewById(R.id.btn_edit_user_password);
            btnLocalDevUserPwd.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToEditLocalDevUserPwd(getAdapterPosition(), devInfo);
                    }
                }
            });

            //唤醒设备（包括主控)

            btnWakUpMaster = itemView.findViewById(R.id.btn_wake_up_master);
            btnWakUpMaster.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onWakeUpDev(getAdapterPosition(), devInfo);
                    }
                }
            });


            //SD卡录像回放
            btnSdPlayback = itemView.findViewById(R.id.btn_sd_playback);
            btnSdPlayback.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToSdPlayback(getAdapterPosition(), devInfo);
                    }
                }
            });

            //设备之间联动
            btnInterDevLinkage = itemView.findViewById(R.id.btn_inter_device_linkage);
            btnInterDevLinkage.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    Bundle bundle = isSupportInterDevLink.get(devInfo.getDevId());
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToInterDevLinkage(getAdapterPosition(), devInfo, bundle);
                    }
                }
            });

            //Ping

            btnPingTest = itemView.findViewById(R.id.btn_ping);
            btnPingTest.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onPingTest(getAdapterPosition(), devInfo);
                    }
                }
            });

            //Device Ability
            btnDevAbility = itemView.findViewById(R.id.btn_dev_ability);
            btnDevAbility.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToDevAbility(getAdapterPosition(), devInfo);
                    }
                }
            });

            //从服务器端获取设备最新Token
            //Obtain the latest device token from the server
            btnUpdateDevToken = itemView.findViewById(R.id.btn_update_dev_token);
            btnUpdateDevToken.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onToGetDevTokenFromServer(getAdapterPosition(), devInfo);
                    }
                }
            });

            //该功能只有JF账号登录后才会显示
            btnUpdateDevToken.setVisibility(DevDataCenter.getInstance().isLoginByAccount() ? View.VISIBLE : View.GONE);

            //重置设备密码
            btnRetrieveDevPwd = itemView.findViewById(R.id.btn_retrieve_pwd);
            btnRetrieveDevPwd.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo((String) data.get(getAdapterPosition()).get("devId"));
                    if (onItemDevClickListener != null) {
                        onItemDevClickListener.onTurnToRetrievePwdActivity(getAdapterPosition(), devInfo);
                    }
                }
            });
        }
    }

    /**
     * WeBSocket 已经连接
     */
    @Override
    public void onConnected() {
        //订阅MQTT 传入设备列表
        devStateNotifyManager.subscribeDevIdsByMqtt(DevDataCenter.getInstance().getDevList());
    }

    /**
     * WeBSocket 已经断开
     */
    @Override
    public void onDisconnected() {

    }

    /**
     * WeBSocket 已经重连成功
     */
    @Override
    public void onReconnected() {
        //订阅MQTT 传入设备列表
        devStateNotifyManager.subscribeDevIdsByMqtt(DevDataCenter.getInstance().getDevList());
    }

    /**
     * WeBSocket 正在连接中
     */
    @Override
    public void onReconnecting() {

    }

    /**
     * 设备错误状态上报
     */
    @Override
    public void onDevErrorState(String devId, String errorId, Object errorMsg, JSONObject originalData) {

    }

    /**
     * 设备功能状态上报
     */
    @Override
    public void onDevFunState(String devId, String funId, Object value, JSONObject originalData) {

    }

    /**
     * 设备休眠状态上报
     */
    @Override
    public void onDevSleepState(String devId, Object value, JSONObject originalData) {
        LogUtils.debugInfo(APP_WEB_SOCKET, originalData.toJSONString());
        XMDevInfo devInfo = DevDataCenter.getInstance().getDevInfo(devId);
        if (devInfo == null) {
            return;
        }

        if (DeviceConstant.DevStateEnum.PREPARE_SLEEP.getDevState().equals(value)) {//准备休眠中
            devInfo.setDevState(XMDevInfo.PREPARE_SLEEP);
        } else if (DeviceConstant.DevStateEnum.LIGHT_SLEEP.getDevState().equals(value)) {//浅度休眠
            devInfo.setDevState(XMDevInfo.SLEEP);
        } else if (DeviceConstant.DevStateEnum.DEEP_SLEEP.getDevState().equals(value)) {//深度休眠
            devInfo.setDevState(XMDevInfo.SLEEP_UNWAKE);
        } else if (DeviceConstant.DevStateEnum.WAKE_UP.getDevState().equals(value)) {//已唤醒
            devInfo.setDevState(XMDevInfo.WAKE_UP);
        }

        if (recyclerView != null) {
            ListSelectItem lsiDevInfo = recyclerView.findViewWithTag(devId + ":state");
            if (lsiDevInfo != null) {
                lsiDevInfo.setRightText(DEV_STATE[devInfo.getDevState()]);
            }
        }
    }

    private OnItemDevClickListener onItemDevClickListener;

    public interface OnItemDevClickListener {
        void onItemClick(int position, XMDevInfo devInfo);

        boolean onLongItemClick(int position, XMDevInfo devInfo);

        void onTurnToAlarmMsg(int position);

        void onTurnToCloudService(int position);

        /**
         * 跳转到云存储回放
         * @param position
         */
        void onTurnToCloudPlayBack(int position);

        void onTurnToPushSet(int position);

        void onModifyDevName(int position, XMDevInfo devInfo);

        /**
         * 分享管理
         * share management
         *
         * @param position
         * @param devInfo
         */
        void onShareDevManage(int position, XMDevInfo devInfo);

        /**
         * 编辑本地设备登录名和密码
         * edit the login name and password of the local device
         *
         * @param position
         * @param devInfo
         */
        void onTurnToEditLocalDevUserPwd(int position, XMDevInfo devInfo);

        /**
         * 唤醒设备(包括主控)
         *
         * @param position
         * @param devInfo
         */
        void onWakeUpDev(int position, XMDevInfo devInfo);

        /**
         * 跳转到SD卡录像回放页面
         *
         * @param position
         * @param devInfo
         */
        void onTurnToSdPlayback(int position, XMDevInfo devInfo);

        /**
         * Ping
         *
         * @param position
         * @param devInfo
         */
        void onPingTest(int position, XMDevInfo devInfo);

        void onTurnToInterDevLinkage(int position, XMDevInfo devInfo, Bundle bundle);

        /**
         * 跳转到设备能力集
         *
         * @param position
         * @param devInfo
         */
        void onTurnToDevAbility(int position, XMDevInfo devInfo);

        /**
         * 从服务器获取设备Token
         *
         * @param position
         * @param devInfo
         */
        void onToGetDevTokenFromServer(int position, XMDevInfo devInfo);

        /**
         * 跳转到重置设备页面
         * @param position
         * @param devInfo
         */
        void onTurnToRetrievePwdActivity(int position, XMDevInfo devInfo);
    }
}
