package demo.com.funsdkdemo.utils;

import android.content.Context;
import android.text.TextUtils;

import com.google.gson.Gson;
import com.lib.sdk.bean.account.PhoneLocalResp;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import demo.com.funsdkdemo.bean.CountryItem;
import demo.com.funsdkdemo.bean.CountryList;

/**
 * 国家列表加载（同 iCSee AreaCodeUtils）
 */
public class CountryUtils {

    /**
     * @param list 服务端返回的区号列表
     */
    public static List<CountryItem> loadCountry(Context context, List<PhoneLocalResp> list) {
        try {
            HashMap<String, PhoneLocalResp> map = new HashMap<>();
            if (list != null) {
                for (PhoneLocalResp item : list) {
                    map.put(item.getRemark() == null ? "" : item.getRemark(), item);
                }
            }
            List<CountryItem> countryList = onlyLoadCountry(context);
            for (CountryItem item : countryList) {
                PhoneLocalResp resp = map.get(item.getIndex());
                if (resp != null) {
                    item.setAreaCode(resp.getHead());
                    item.setRule(resp.getRule());
                }
            }
            return countryList;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new ArrayList<>();
    }

    public static List<CountryItem> onlyLoadCountry(Context context) {
        try {
            String fileName = "country/" + LanguageUtils.getLanguageNoTxt() + ".txt";
            InputStream inputStream;
            try {
                inputStream = context.getResources().getAssets().open(fileName);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
                //如果语言对应的文件不存在 就使用英文
                inputStream = context.getResources().getAssets().open("country/en.txt");
            }
            BufferedReader bufReader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder result = new StringBuilder();
            String line;
            while ((line = bufReader.readLine()) != null) {
                result.append(line);
            }
            bufReader.close();
            if (TextUtils.isEmpty(result)) {
                return new ArrayList<>();
            }
            CountryList countryList = new Gson().fromJson(result.toString(), CountryList.class);
            return countryList.getRESULT() != null ? countryList.getRESULT() : new ArrayList<CountryItem>();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new ArrayList<>();
    }
}
