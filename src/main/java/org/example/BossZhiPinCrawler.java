package org.example;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.FileWriter;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// BOSS直聘爬虫主类
public class BossZhiPinCrawler {
    private Set<String> visitedUrls = ConcurrentHashMap.newKeySet();
    // HttpClient实例
    private HttpClient httpClient;
    // 要爬取的域名限制
    private String domain;
    // Chrome下载器
    private ChromeDownloader chromeDownloader;
    // 页面计数器
    private AtomicInteger pageCounter = new AtomicInteger(1);
    // 最大爬取页面数
    private int maxPages;
    // 工作信息列表
    private List<WorkInf> workInfList = new ArrayList<>();
    // 搜索关键词
    private String query;
    // 城市代码
    private String cityCode;

    public BossZhiPinCrawler(String startUrl, String query, String cityCode, int maxPages) {
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        try {
            URI uri = new URI(startUrl);
            this.domain = uri.getHost();
        } catch (URISyntaxException e) {
        }

        this.chromeDownloader = new ChromeDownloader();
        this.maxPages = maxPages;
        this.query = query;
        this.cityCode = cityCode;
    }

    /**
     * 开始爬取
     * @param startUrl 起始URL
     */
    public void crawl(String startUrl) {
        Set<String> toVisit = new HashSet<>();
        toVisit.add(startUrl);

        int pagesCrawled = 0;

        while (!toVisit.isEmpty() && pagesCrawled < maxPages) {
            String url = toVisit.iterator().next();
            toVisit.remove(url);

            if (visitedUrls.contains(url)) {
                continue;
            }

            try {
                System.out.println("爬取: " + url);
                String htmlContent = fetchHtmlContent(url);
                visitedUrls.add(url);
                pagesCrawled++;

                // 解析HTML并提取链接
                Set<String> links = extractLinks(htmlContent, url);

                // 处理页面内容
                if (url.contains("/job_detail/")) {
                    // 详情页
                    processDetailPage(htmlContent, url);
                } else {
                    // 列表页
                    processListPage(htmlContent, url);

                    // 添加下一页
                    int nextPage = pageCounter.incrementAndGet();
                    String nextPageUrl = "https://www.zhipin.com/web/geek/job?query=" + query +
                            "&city=" + cityCode + "&page=" + nextPage;
                    if (!visitedUrls.contains(nextPageUrl) && nextPage <= 10) { // 限制最多10页
                        toVisit.add(nextPageUrl);
                    }
                }

                // 将新链接添加到待访问队列
                for (String link : links) {
                    if (!visitedUrls.contains(link) && isSameDomain(link) && link.contains("/job_detail/")) {
                        toVisit.add(link);
                    }
                }

                // 礼貌性延迟，避免请求过于频繁
                Thread.sleep(2000);

            } catch (Exception e) {
                System.err.println("爬取 " + url + " 时出错: " + e.getMessage());
            }
        }

        // 关闭浏览器
        chromeDownloader.close();

        // 保存结果到文件
        saveResultsToFile();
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
            System.out.println("处理列表页: " + url);

            // 提取职位链接
            Elements jobLinks = doc.select("a.job-card-left");
            for (Element link : jobLinks) {
                String jobUrl = link.attr("abs:href");
                if (!jobUrl.isEmpty() && !visitedUrls.contains(jobUrl)) {
                    visitedUrls.add(jobUrl);
                }
            }

        } catch (Exception e) {
            System.err.println("处理列表页时出错: " + e.getMessage());
        }
    }

    /**
     * 处理详情页面
     */
    private void processDetailPage(String html, String url) {
        try {
            Document doc = Jsoup.parse(html);
            System.out.println("处理详情页: " + url);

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

            // 提取工作内容
            Element contentElement = doc.selectFirst("div.job-sec-text");
            if (contentElement != null) {
                workInf.setWorkContent(contentElement.text());
            }

            // 提取工作经验要求
            Element yearElement = doc.selectFirst("p.text-experience");
            if (yearElement != null) {
                workInf.setWorkYear(yearElement.text());
            }

            // 提取学历要求
            Element graduateElement = doc.selectFirst("p.text-degree");
            if (graduateElement != null) {
                workInf.setGraduate(graduateElement.text());
            }

            // 提取HR活跃时间
            Element hrTimeElement = doc.selectFirst("h2.name span");
            if (hrTimeElement != null) {
                workInf.setHRTime(hrTimeElement.text());
            }

            // 提取公司名
            Element companyElement = doc.selectFirst("a.company-name");
            if (companyElement != null) {
                workInf.setCompanyName(companyElement.text());
            }

            // 添加到列表
            workInfList.add(workInf);
            System.out.println("成功提取工作信息: " + workInf.getWorkName());

        } catch (Exception e) {
            System.err.println("处理详情页时出错: " + e.getMessage());
        }
    }

    /**
     * 检查URL是否在同一域名下
     */
    private boolean isSameDomain(String url) {
        try {
            URI uri = new URI(url);
            return uri.getHost() != null && uri.getHost().equals(domain);
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /**
     * 保存结果到文件
     */
    private void saveResultsToFile() {
        try (FileWriter writer = new FileWriter("boss_zhipin_results.csv")) {
            // 写入CSV头部（添加工作内容）
            writer.write("URL,工作名称,薪水,工作地址,工作经验,学历要求,公司名称,工作内容\n");

            // 写入数据
            for (WorkInf workInf : workInfList) {
                writer.write(String.format("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"\n",
                        workInf.getUrl(),
                        workInf.getWorkName() != null ? workInf.getWorkName() : "",
                        workInf.getWorkSalary() != null ? workInf.getWorkSalary() : "",
                        workInf.getWorkAddress() != null ? workInf.getWorkAddress() : "",
                        workInf.getWorkYear() != null ? workInf.getWorkYear() : "",
                        workInf.getGraduate() != null ? workInf.getGraduate() : "",
                        workInf.getCompanyName() != null ? workInf.getCompanyName() : "",
                        workInf.getWorkContent() != null ? workInf.getWorkContent() : ""));
            }

            System.out.println("结果已保存到 boss_zhipin_results.csv，共 " + workInfList.size() + " 条记录");
        } catch (IOException e) {
            System.err.println("保存文件时出错: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        // 使用示例
        String query = "Java"; // 搜索关键词
        String cityCode = "101300600"; // 城市代码（广州）
        String startUrl = "https://www.zhipin.com/web/geek/job?query=" + query + "&city=" + cityCode;
        int maxPages = 500; // 最大爬取页面数

        BossZhiPinCrawler crawler = new BossZhiPinCrawler(startUrl, query, cityCode, maxPages);
        crawler.crawl(startUrl);
    }
}