package org.example;

// 招聘信息数据类
public class WorkInf {
    private String title;
    private String salary;
    private String company;
    private String industry;
    private String companyScale;
    private String companyAddress;
    private String experience;
    private String education;
    private String description;

    // 职位名称
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    // 薪资信息
    public String getSalary() {
        return salary;
    }

    public void setSalary(String salary) {
        this.salary = salary;
    }

    // 公司名称
    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    // 公司行业
    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    // 公司规模
    public String getCompanyScale() {
        return companyScale;
    }

    public void setCompanyScale(String companyScale) {
        this.companyScale = companyScale;
    }

    // 公司地址
    public String getCompanyAddress() {
        return companyAddress;
    }

    public void setCompanyAddress(String companyAddress) {
        this.companyAddress = companyAddress;
    }

    // 经验要求
    public String getExperience() {
        return experience;
    }

    public void setExperience(String experience) {
        this.experience = experience;
    }

    // 学历要求
    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    // 职位描述
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}