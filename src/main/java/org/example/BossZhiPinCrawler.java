package org.example;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.opencsv.CSVWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

// BOSS直聘爬虫主类
public class BossZhiPinCrawler {
    // 搜索关键词
    private String query;
    // 城市代码列表（支持多城市）
    private List<String> cityCodes;
    // 最大爬取页面数
    private int maxPages;
    // 起始URL模板
    private String startUrlTemplate;

    public BossZhiPinCrawler(String startUrlTemplate, String query, List<String> cityCodes, int maxPages) {
        this.query = query;
        this.cityCodes = cityCodes;
        this.maxPages = maxPages;
        this.startUrlTemplate = startUrlTemplate;
    }

    // 单城市构造函数重载，保持向后兼容
    public BossZhiPinCrawler(String startUrlTemplate, String query, String cityCode, int maxPages) {
        this(startUrlTemplate, query, List.of(cityCode), maxPages);
    }

    /**
     * 启动多城市爬取
     */
    public void crawl() {
        List<Thread> threads = new ArrayList<>();
        
        for (String cityCode : cityCodes) {
            String cityName = getCityNameByCode(cityCode);
            CityCrawler cityCrawler = new CityCrawler(cityCode, cityName, query, startUrlTemplate, maxPages);
            Thread thread = new Thread(cityCrawler);
            threads.add(thread);
            thread.start();
        }
        
        // 等待所有线程完成
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        
        System.out.println("所有城市爬取完成");
    }

    /**
     * 城市爬虫线程类
     */
    private static class CityCrawler implements Runnable {
        private String cityCode;
        private String cityName;
        private String query;
        private String startUrlTemplate;
        private int maxPages;
        private Set<String> visitedUrls = ConcurrentHashMap.newKeySet();
        private List<WorkInf> workInfList = Collections.synchronizedList(new ArrayList<>());
        private ChromeDownloader chromeDownloader;
        private String domain;

        public CityCrawler(String cityCode, String cityName, String query, String startUrlTemplate, int maxPages) {
            this.cityCode = cityCode;
            this.cityName = cityName;
            this.query = query;
            this.startUrlTemplate = startUrlTemplate;
            this.maxPages = maxPages;
            
            // 初始化Chrome下载器
            this.chromeDownloader = new ChromeDownloader();
            
            // 设置域名
            try {
                URI uri = new URI(startUrlTemplate.replace("{cityCode}", cityCode));
                this.domain = uri.getHost();
            } catch (URISyntaxException e) {
                e.printStackTrace();
            }
        }
        
        @Override
        public void run() {
            System.out.println("线程" + Thread.currentThread().getId() + "开始爬取城市: " + cityName + "(" + cityCode + ")");
            
            String startUrl = startUrlTemplate.replace("{cityCode}", cityCode);
            String urlTemplate = startUrlTemplate.replace("{cityCode}", cityCode).replace("{page}", "{page}");
            Set<String> visitedUrls = new HashSet<>();
            Queue<String> queue = new LinkedList<>();
            queue.add(startUrl);
            visitedUrls.add(startUrl);
            
            int currentPage = 1;
            
            while (!queue.isEmpty()) {
                try {
                    String currentUrl = queue.poll();
                    
                    // 获取页面内容
                    String htmlContent = fetchHtmlContent(currentUrl);
                    
                    // 随机延迟，防止反爬
                    Thread.sleep((long) (Math.random() * 4000 + 1000));
                    
                    // 检查是否是详情页
                    if (currentUrl.contains("job_detail")) {
                        // 处理详情页
                        processDetailPage(htmlContent, currentUrl);
                    } else {
                        // 处理列表页
                        processListPage(htmlContent, currentUrl);
                        
                        // 生成下一页URL并添加到队列
                        if (currentPage < maxPages) {
                            currentPage++;
                            String nextPageUrl = urlTemplate.replace("{page}", String.valueOf(currentPage));
                            if (!visitedUrls.contains(nextPageUrl)) {
                                queue.add(nextPageUrl);
                                visitedUrls.add(nextPageUrl);
                                System.out.println("添加下一页到队列: " + nextPageUrl);
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    System.err.println("线程" + Thread.currentThread().getId() + "被中断: " + e.getMessage());
                    break;
                } catch (Exception e) {
                    System.err.println("线程" + Thread.currentThread().getId() + "爬取时出错: " + e.getMessage());
                }
            }
            
            // 保存结果到文件
            saveResultsToFile();
            
            // 关闭Chrome下载器
            chromeDownloader.close();
            
            System.out.println("线程" + Thread.currentThread().getId() + "完成爬取城市: " + cityName + "(" + cityCode + ")");
        }
        
        /**
         * 获取HTML内容
         */
        private String fetchHtmlContent(String url) {
            // 使用ChromeDriver获取页面内容
            return chromeDownloader.download(url);
        }
        
        /**
         * 从HTML中提取链接
         */
        private Set<String> extractLinks(String html, String baseUrl) {
            Set<String> links = new HashSet<>();
            try {
                Document doc = Jsoup.parse(html, baseUrl);
                Elements linkElements = doc.select("a[href]");

                for (Element link : linkElements) {
                    String href = link.attr("abs:href"); // 获取绝对URL
                    if (!href.isEmpty() && !href.startsWith("javascript:") && href.contains("zhipin.com")) {
                        links.add(href);
                    }
                }
            } catch (Exception e) {
                System.err.println("解析链接时出错: " + e.getMessage());
            }
            return links;
        }
        
        /**
         * 处理列表页面
         */
        private void processListPage(String html, String url) {
            try {
                Document doc = Jsoup.parse(html);
                System.out.println(Thread.currentThread().getId() + "-处理列表页: " + url);

                // 提取职位链接
                Elements jobLinks = doc.select("a.job-card-left");
                for (Element link : jobLinks) {
                    String jobUrl = link.attr("abs:href");
                    if (!jobUrl.isEmpty() && !jobUrl.contains("javascript:")) {
                        // 处理详情页
                        String jobHtml = fetchHtmlContent(jobUrl);
                        processDetailPage(jobHtml, jobUrl);
                        
                        // 随机延迟，防止反爬
                        Thread.sleep((long) (Math.random() * 3000 + 500));
                    }
                }
            } catch (Exception e) {
                System.err.println(Thread.currentThread().getId() + "-处理列表页时出错: " + e.getMessage());
            }
        }
        
        /**
         * 处理详情页面
         */
        private void processDetailPage(String html, String url) {
            try {
                Document doc = Jsoup.parse(html);
                System.out.println(Thread.currentThread().getId() + "-处理详情页: " + url);

                WorkInf workInf = new WorkInf();
                workInf.setUrl(url);

                // 提取工作名称
                Element nameElement = doc.selectFirst("div.name h1");
                if (nameElement != null) {
                    workInf.setWorkName(nameElement.text());
                }

                // 提取薪水
                Element salaryElement = doc.selectFirst("div.name span.salary");
                if (salaryElement != null) {
                    workInf.setWorkSalary(salaryElement.text());
                }

                // 提取工作地址
                Element addressElement = doc.selectFirst("div.location-address");
                if (addressElement != null) {
                    workInf.setWorkAddress(addressElement.text());
                }

                // 提取工作经验要求
                Element experienceElement = doc.selectFirst("p.msg span:nth-child(2)");
                if (experienceElement != null) {
                    workInf.setWorkExperience(experienceElement.text());
                }

                // 提取学历要求
                Element educationElement = doc.selectFirst("p.msg span:nth-child(3)");
                if (educationElement != null) {
                    workInf.setWorkEducation(educationElement.text());
                }

                // 提取公司名称
                Element companyElement = doc.selectFirst("div.company-info h3 a");
                if (companyElement != null) {
                    workInf.setWorkCompany(companyElement.text());
                }

                // 提取公司类型
                Element companyTypeElement = doc.selectFirst("div.company-info p a:nth-child(1)");
                if (companyTypeElement != null) {
                    workInf.setCompanyType(companyTypeElement.text());
                }

                // 提取公司规模
                Element companySizeElement = doc.selectFirst("div.company-info p:nth-child(2) span:nth-child(2)");
                if (companySizeElement != null) {
                    workInf.setCompanySize(companySizeElement.text());
                }

                // 提取公司行业
                Element companyIndustryElement = doc.selectFirst("div.company-info p:nth-child(2) span:nth-child(4)");
                if (companyIndustryElement != null) {
                    workInf.setCompanyIndustry(companyIndustryElement.text());
                }

                // 提取工作描述
                Element descriptionElement = doc.selectFirst("div.job-sec:nth-child(1) div.text");
                if (descriptionElement != null) {
                    workInf.setWorkDetail(descriptionElement.text());
                }

                // 提取技能要求
                Elements skillElements = doc.select("div.job-badges span");
                StringBuilder skills = new StringBuilder();
                for (Element skill : skillElements) {
                    skills.append(skill.text()).append(",");
                }
                if (skills.length() > 0) {
                    skills.deleteCharAt(skills.length() - 1);
                    workInf.setSkill(skills.toString());
                }

                // 提取职位福利
                Elements welfareElements = doc.select("div.job-tags span");
                StringBuilder welfares = new StringBuilder();
                for (Element welfare : welfareElements) {
                    welfares.append(welfare.text()).append(",");
                }
                if (welfares.length() > 0) {
                    welfares.deleteCharAt(welfares.length() - 1);
                    workInf.setCompanyWelfare(welfares.toString());
                }

                // 设置城市
                workInf.setCity(cityName);

                // 将信息添加到列表
                workInfList.add(workInf);
                
                System.out.println(Thread.currentThread().getId() + "-保存职位: " + workInf.getWorkName() + " - " + workInf.getWorkCompany());
                
            } catch (Exception e) {
                System.err.println(Thread.currentThread().getId() + "-处理详情页时出错: " + e.getMessage());
            }
        }
        
        /**
         * 保存结果到CSV文件
         */
        private void saveResultsToFile() {
            // 构建文件名（按城市保存）
            String fileName = "boss_zhipin_results_" + cityName + ".csv";
            CSVWriter csvWriter = null;
            try {
                // 创建CSV写入器
                csvWriter = new CSVWriter(new OutputStreamWriter(new FileOutputStream(fileName), "UTF-8"),
                        CSVWriter.DEFAULT_SEPARATOR, CSVWriter.DEFAULT_QUOTE_CHARACTER,
                        CSVWriter.DEFAULT_ESCAPE_CHARACTER, CSVWriter.DEFAULT_LINE_END);

                // 写入表头
                String[] header = {"URL", "职位名称", "薪资", "工作地址", "工作经验", "学历要求", "公司名称", "公司类型", "公司规模", "公司行业", "工作描述", "技能要求", "公司福利", "城市"};
                csvWriter.writeNext(header);

                // 写入数据
                for (WorkInf workInf : workInfList) {
                    String[] row = new String[14];
                    row[0] = workInf.getUrl();
                    row[1] = workInf.getWorkName();
                    row[2] = workInf.getWorkSalary();
                    row[3] = workInf.getWorkAddress();
                    row[4] = workInf.getWorkYear();
                    row[5] = workInf.getGraduate();
                    row[6] = workInf.getCompanyName();
                    row[7] = workInf.getCompanyType();
                    row[8] = workInf.getCompanySize();
                    row[9] = workInf.getCompanyIndustry();
                    row[10] = workInf.getWorkDetail();
                    row[11] = workInf.getSkill();
                    row[12] = workInf.getCompanyWelfare();
                    row[13] = workInf.getCity();

                    csvWriter.writeNext(row);
                }

                System.out.println(Thread.currentThread().getId() + "-保存" + cityName + "数据完成，共" + workInfList.size() + "条记录");

            } catch (IOException e) {
                System.err.println(Thread.currentThread().getId() + "-保存CSV文件时出错: " + e.getMessage());
            } finally {
                if (csvWriter != null) {
                    try {
                        csvWriter.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
    /**
     * 根据城市代码获取城市名称（简单映射）
     */
    private String getCityNameByCode(String cityCode) {
        // 简单的城市代码映射表，可以根据需要扩展
        switch (cityCode) {
            case "101010100": return "北京";
            case "101020100": return "上海";
            case "101280100": return "广州";
            case "101280600": return "深圳";
            case "101190100": return "南京";
            case "101210100": return "杭州";
            default: return "未知城市";
        }
    }

    /**
     * 从HTML中提取链接
     */
    private Set<String> extractLinks(String html, String baseUrl) {
        Set<String> links = new HashSet<>();
        try {
            Document doc = Jsoup.parse(html, baseUrl);
            Elements linkElements = doc.select("a[href]");

            for (Element link : linkElements) {
                String href = link.attr("abs:href"); // 获取绝对URL
                if (!href.isEmpty() && !href.startsWith("javascript:") && href.contains("zhipin.com")) {
                    links.add(href);
                }
            }
        } catch (Exception e) {
            System.err.println("解析链接时出错: " + e.getMessage());
        }
        return links;
    }



    public static void main(String[] args) {
        // 使用示例 - 多城市配置
        String query = "财务经理"; // 搜索关键词
        
        // 城市代码列表：支持配置多个城市
        List<String> cityCodes = new ArrayList<>();
        cityCodes.add("101010100"); // 北京
        cityCodes.add("101020100"); // 上海
        cityCodes.add("101280100"); // 广州
        cityCodes.add("101280600"); // 深圳
        cityCodes.add("101210100"); // 杭州
        
        // 起始URL模板，包含{cityCode}占位符
        String startUrlTemplate = "https://www.zhipin.com/web/geek/job?query=" + query + "&city={cityCode}";
        int maxPages = 500; // 最大爬取页面数

        BossZhiPinCrawler crawler = new BossZhiPinCrawler(startUrlTemplate, query, cityCodes, maxPages);
        crawler.crawl();
    }
}