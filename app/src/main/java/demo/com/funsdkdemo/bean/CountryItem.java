package demo.com.funsdkdemo.bean;

import java.io.Serializable;

/**
 * 选择国家
 */
public class CountryItem implements Serializable {

    //国家名字 必有
    private String name;
    //国家简称  必有
    private String index;
    //区号   如果不是服务端返回区号列表的数据  就不会有
    private String areaCode;
    //区号规则 如果不是服务端返回区号列表的数据  就不会有
    private String rule;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIndex() {
        return index;
    }

    public void setIndex(String index) {
        this.index = index;
    }

    public String getAreaCode() {
        return areaCode;
    }

    public void setAreaCode(String areaCode) {
        this.areaCode = areaCode;
    }

    public String getRule() {
        return rule;
    }

    public void setRule(String rule) {
        this.rule = rule;
    }
}
