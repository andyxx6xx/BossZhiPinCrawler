// ... existing code ...
import java.util.Random;

public class BossZhiPinCrawler {
    // ... existing fields ...
    private Random random = new Random();
    private static final int MAX_RETRIES = 3;
    private static final int BASE_DELAY = 2000;
    private static final int MAX_DELAY = 5000;

    // ... existing constructor ...

    public void crawl(String startUrl) {
        // ... existing code ...
        while (!toVisit.isEmpty() && pagesCrawled < maxPages) {
            String url = toVisit.iterator().next();
            toVisit.remove(url);

            if (visitedUrls.contains(url)) {
                continue;
            }

            int retryCount = 0;
            boolean success = false;

            while (retryCount < MAX_RETRIES && !success) {
                try {
                    System.out.println("爬取: " + url + " (重试次数: " + retryCount + ")");
                    String htmlContent = fetchHtmlContent(url);
                    visitedUrls.add(url);
                    pagesCrawled++;

                    // ... existing processing code ...

                    // 随机延迟，避免请求过于频繁
                    int delay = BASE_DELAY + random.nextInt(MAX_DELAY - BASE_DELAY + 1);
                    Thread.sleep(delay);
                    success = true;

                } catch (Exception e) {
                    retryCount++;
                    System.err.println("爬取 " + url + " 时出错: " + e.getMessage() + "，正在重试...");
                    try {
                        // 重试前增加更长的延迟
                        Thread.sleep(5000 + random.nextInt(5000));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
        // ... existing code ...
    }

    // ... existing methods ...
}