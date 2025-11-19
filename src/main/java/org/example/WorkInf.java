package org.example;

// 招聘信息数据类
public class WorkInf {
    // 招聘链接
    private String url;
    // 工作名
    private String workName;
    // 薪水
    private String workSalary;
    // 工作地址
    private String workAddress;
    // 工作内容
    private String workContent;
    // 要求工作年限
    private String workYear;
    // 学历
    private String graduate;
    // 招聘人什么时候活跃
    private String HRTime;
    // 公司名
    private String companyName;
    // 城市
    private String city;
    // 公司类型
    private String companyType;
    // 公司规模
    private String companySize;
    // 公司行业
    private String companyIndustry;
    // 工作详情
    private String workDetail;
    // 技能要求
    private String skill;
    // 公司福利
    private String companyWelfare;

    // Getter和Setter方法
    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getWorkName() {
        return workName;
    }

    public void setWorkName(String workName) {
        this.workName = workName;
    }

    public String getWorkSalary() {
        return workSalary;
    }

    public void setWorkSalary(String workSalary) {
        this.workSalary = workSalary;
    }

    public String getWorkAddress() {
        return workAddress;
    }

    public void setWorkAddress(String workAddress) {
        this.workAddress = workAddress;
    }

    public String getWorkContent() {
        return workContent;
    }

    public void setWorkContent(String workContent) {
        this.workContent = workContent;
    }

    public String getWorkYear() {
        return workYear;
    }

    public void setWorkYear(String workYear) {
        this.workYear = workYear;
    }

    public String getGraduate() {
        return graduate;
    }

    public void setGraduate(String graduate) {
        this.graduate = graduate;
    }

    public String getHRTime() {
        return HRTime;
    }

    public void setHRTime(String HRTime) {
        this.HRTime = HRTime;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCompanyType() {
        return companyType;
    }

    public void setCompanyType(String companyType) {
        this.companyType = companyType;
    }

    public String getCompanySize() {
        return companySize;
    }

    public void setCompanySize(String companySize) {
        this.companySize = companySize;
    }

    public String getCompanyIndustry() {
        return companyIndustry;
    }

    public void setCompanyIndustry(String companyIndustry) {
        this.companyIndustry = companyIndustry;
    }

    public String getWorkDetail() {
        return workDetail;
    }

    public void setWorkDetail(String workDetail) {
        this.workDetail = workDetail;
    }

    public String getSkill() {
        return skill;
    }

    public void setSkill(String skill) {
        this.skill = skill;
    }

    public String getCompanyWelfare() {
        return companyWelfare;
    }

    public void setCompanyWelfare(String companyWelfare) {
        this.companyWelfare = companyWelfare;
    }

    @Override
    public String toString() {
        return "WorkInf{" +
                "url='" + url + '\'' +
                ", workName='" + workName + '\'' +
                ", workSalary='" + workSalary + '\'' +
                ", workAddress='" + workAddress + '\'' +
                ", workContent='" + workContent + '\'' +
                ", workYear='" + workYear + '\'' +
                ", graduate='" + graduate + '\'' +
                ", HRTime='" + HRTime + '\'' +
                ", companyName='" + companyName + '\'' +
                ", city='" + city + '\'' +
                ", companyType='" + companyType + '\'' +
                ", companySize='" + companySize + '\'' +
                ", companyIndustry='" + companyIndustry + '\'' +
                ", workDetail='" + workDetail + '\'' +
                ", skill='" + skill + '\'' +
                ", companyWelfare='" + companyWelfare + '\'' +
                '}';
    }
}