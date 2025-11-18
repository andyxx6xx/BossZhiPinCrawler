package org.example;

import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFCell;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.Reader;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// 导入Selenium相关包
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import io.github.bonigarcia.wdm.WebDriverManager;



public class BossZhiPinCrawler {
    // 添加WebDriver成员变量
    private WebDriver driver;

    private Set<String> visitedUrls;
    private List<WorkInf> results;
    private HttpClient httpClient;
    private String startUrl;
    private String domain;
    private String cityName; // 新增：城市名称字段

    // 城市配置类
    static class CityConfig {
        private String code;
        private String name;
        private boolean enabled;

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    // 构造函数
    public BossZhiPinCrawler(String startUrl, String cityName) {
        this.startUrl = startUrl;
        this.cityName = cityName;
        this.domain = "https://www.zhipin.com";
        this.visitedUrls = new HashSet<>(); // 初始化visitedUrls集合
        this.results = new ArrayList<>(); // 初始化results集合
        // 初始化WebDriver
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless"); // 无头模式
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Safari/537.36");
        // 添加代理IP
        options.addArguments("--proxy-server=http://proxy.example.com:8080");
        // 禁用CDP以消除版本不匹配警告
        options.setExperimentalOption("excludeSwitches", new String[] {"enable-automation", "enable-chrome-browser-cloud-management"});
        options.setExperimentalOption("useAutomationExtension", false);
        this.driver = new ChromeDriver(options);
    }

    // 主方法
    public static void main(String[] args) throws InterruptedException, IOException {
        // 读取城市配置文件
        List<CityConfig> cityConfigs = readCityConfigs();

        // 遍历配置的城市，只爬取enabled为true的城市
        for (CityConfig cityConfig : cityConfigs) {
            if (cityConfig.isEnabled()) {
                String cityCode = cityConfig.getCode();
                String cityName = cityConfig.getName();
                String startUrl = "https://www.zhipin.com/c" + cityCode + "/";

                System.out.println("开始爬取城市: " + cityName + "(代码: " + cityCode + ")");
                System.out.println("起始URL: " + startUrl);

                BossZhiPinCrawler crawler = new BossZhiPinCrawler(startUrl, cityName);
                crawler.crawl();

                System.out.println("城市: " + cityName + "爬取完成，共爬取 " + crawler.results.size() + " 条招聘信息");
                System.out.println("============================");
                Thread.sleep(1000); // 爬取间隔，避免被反爬
            }
        }
    }

 // 读取城市配置文件
private static List<CityConfig> readCityConfigs() throws IOException {
    List<CityConfig> cityConfigs = new ArrayList<>();
    String jsonPath = System.getProperty("user.dir") + "/boss_city_codes.json";

    try (Reader reader = new FileReader(jsonPath)) {
        StringBuilder jsonContent = new StringBuilder();
        int c;
        while ((c = reader.read()) != -1) {
            jsonContent.append((char) c);
        }

        // 解析为JSON对象而不是JSON数组
        JSONObject jsonObject = new JSONObject(jsonContent.toString());
        
        // 遍历JSON对象的所有键（城市名称）
        for (String cityName : jsonObject.keySet()) {
            JSONObject cityJson = jsonObject.getJSONObject(cityName);
            CityConfig cityConfig = new CityConfig();
            cityConfig.setCode(cityJson.getString("code"));
            cityConfig.setName(cityName); // 使用键作为城市名称
            cityConfig.setEnabled(cityJson.getBoolean("enabled"));
            cityConfigs.add(cityConfig);
        }
    }

    return cityConfigs;
}

    // 爬取方法
    public void crawl() {
        // 爬取列表页
        processListPage(startUrl);

        // 保存结果到文件
        saveResultsToFile("boss_zhipin_results");
        
        // 关闭WebDriver
        driver.quit();
    }

    // 获取页面内容
    private String fetchHtmlContent(String url) {
        try {
            driver.get(url);
            // 等待页面加载完成
            Thread.sleep(3000);
            return driver.getPageSource();
        } catch (InterruptedException e) {
            e.printStackTrace();
            return "";
        }
    }

    // 处理列表页
    private void processListPage(String url) {
        if (visitedUrls.contains(url)) {
            return;
        }

        visitedUrls.add(url);
        String html = fetchHtmlContent(url);
        Document doc = Jsoup.parse(html);

        // 更新职位链接选择器
        Elements jobLinks = doc.select(".job-card-wrapper a.job-card-left");
        for (Element link : jobLinks) {
            String jobUrl = link.attr("href");
            if (jobUrl.startsWith("http")) {
                processDetailPage(jobUrl);
            } else if (jobUrl.startsWith("/")) {
                processDetailPage(domain + jobUrl);
            }
        }

        // 更新下一页链接选择器
        Elements nextPageLinks = doc.select("a.pagination-next");
        for (Element link : nextPageLinks) {
            String nextPageUrl = link.attr("href");
            if (nextPageUrl.startsWith("http")) {
                processListPage(nextPageUrl);
            } else if (nextPageUrl.startsWith("/")) {
                processListPage(domain + nextPageUrl);
            }
        }
    }

    // 处理详情页
    private void processDetailPage(String url) {
        if (visitedUrls.contains(url)) {
            return;
        }

        visitedUrls.add(url);
        String html = fetchHtmlContent(url);
        Document doc = Jsoup.parse(html);

        WorkInf workInf = new WorkInf();

        // 更新职位标题选择器
        Elements titleElements = doc.select(".job-detail-section .name");
        if (!titleElements.isEmpty()) {
            workInf.setTitle(titleElements.first().text());
        }

        // 更新薪资信息选择器
        Elements salaryElements = doc.select(".job-detail-section .salary");
        if (!salaryElements.isEmpty()) {
            workInf.setSalary(salaryElements.first().text());
        }

        // 更新公司名称选择器
        Elements companyElements = doc.select(".company-info-wrapper .name");
        if (!companyElements.isEmpty()) {
            workInf.setCompany(companyElements.first().text());
        }

        // 更新公司行业选择器
        Elements industryElements = doc.select(".company-info-wrapper .industry");
        if (!industryElements.isEmpty()) {
            workInf.setIndustry(industryElements.first().text());
        }

        // 更新公司规模选择器
        Elements scaleElements = doc.select(".company-info-wrapper .scale");
        if (!scaleElements.isEmpty()) {
            workInf.setCompanyScale(scaleElements.first().text());
        }

        // 更新公司地址选择器
        Elements addressElements = doc.select(".job-detail-section .location");
        if (!addressElements.isEmpty()) {
            workInf.setCompanyAddress(addressElements.first().text());
        }

        // 更新经验要求选择器
        Elements experienceElements = doc.select(".job-detail-section .experience");
        if (!experienceElements.isEmpty()) {
            workInf.setExperience(experienceElements.first().text());
        }

        // 更新学历要求选择器
        Elements educationElements = doc.select(".job-detail-section .education");
        if (!educationElements.isEmpty()) {
            workInf.setEducation(educationElements.first().text());
        }

        // 更新职位描述选择器
        Elements descriptionElements = doc.select(".job-detail-section .description");
        if (!descriptionElements.isEmpty()) {
            workInf.setDescription(descriptionElements.first().text());
        }

        results.add(workInf);
    }

// ... existing code ...

    // 保存结果到文件
    private void saveResultsToFile(String filename) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("招聘信息");

            // 创建表头
            XSSFRow headerRow = sheet.createRow(0);
            String[] headers = {"职位名称", "薪资", "公司名称", "公司行业", "公司规模", "公司地址", "经验要求", "学历要求", "职位描述"};
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }

            // 填充数据
            int rowIndex = 1;
            for (WorkInf workInf : results) {
                XSSFRow dataRow = sheet.createRow(rowIndex++);
                dataRow.createCell(0).setCellValue(workInf.getTitle());
                dataRow.createCell(1).setCellValue(workInf.getSalary());
                dataRow.createCell(2).setCellValue(workInf.getCompany());
                dataRow.createCell(3).setCellValue(workInf.getIndustry());
                dataRow.createCell(4).setCellValue(workInf.getCompanyScale());
                dataRow.createCell(5).setCellValue(workInf.getCompanyAddress());
                dataRow.createCell(6).setCellValue(workInf.getExperience());
                dataRow.createCell(7).setCellValue(workInf.getEducation());
                dataRow.createCell(8).setCellValue(workInf.getDescription());
            }

            // 写入文件，文件名包含城市名称
            String finalFilename = filename + "(" + this.cityName + ").xlsx";
            FileOutputStream fos = new FileOutputStream(finalFilename);
            workbook.write(fos);
            fos.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // 提取域名
    private String extractDomain(String url) {
        int endIndex = url.indexOf("/", 8); // 8是"https://"或"http://"的长度
        if (endIndex == -1) {
            return url;
        }
        return url.substring(0, endIndex);
    }
}