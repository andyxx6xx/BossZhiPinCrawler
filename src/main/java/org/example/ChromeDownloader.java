package org.example;

import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import io.github.bonigarcia.wdm.WebDriverManager;

// Chrome浏览器下载器
public class ChromeDownloader {
    // 声明驱动
    private RemoteWebDriver driver;


    public ChromeDownloader() {
        // 自动下载并设置 chromedriver
        WebDriverManager.chromedriver().setup();

        // 创建浏览器参数对象
        ChromeOptions chromeOptions = new ChromeOptions();
        // chromeOptions.addArguments("--headless");
        chromeOptions.addArguments("--window-size=1280,700");
        chromeOptions.addArguments("--disable-blink-features=AutomationControlled");
        chromeOptions.addArguments("--user-agent=Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.101 Safari/537.36");

        // 创建驱动
        this.driver = new ChromeDriver(chromeOptions);
    }

    public String download(String url) {
        try {
            driver.get(url);
            Thread.sleep(2000);

            // 滚动到页面底部，确保所有内容加载
            driver.executeScript("window.scrollTo(0, document.body.scrollHeight - 1000)");
            Thread.sleep(1500);

            // 获取页面源代码
            String pageSource = driver.getPageSource();

            return pageSource;

        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void close() {
        if (driver != null) {
            driver.quit();
        }
    }
}