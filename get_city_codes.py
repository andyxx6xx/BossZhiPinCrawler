import requests
from bs4 import BeautifulSoup
import json

def get_boss_city_codes():
    """
    从BOSS直聘获取城市代码列表
    :return: 城市代码字典，key为城市名，value为城市代码
    """
    # BOSS直聘城市选择页面URL
    url = "https://www.zhipin.com/web/geek/job"
    
    headers = {
        "User-Agent": "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.101 Safari/537.36"
    }
    
    try:
        response = requests.get(url, headers=headers)
        response.raise_for_status()
        
        soup = BeautifulSoup(response.text, 'html.parser')
        
        # 查找城市选择器的JavaScript代码
        scripts = soup.find_all('script')
        city_script = None
        for script in scripts:
            if script.string and 'cityList' in script.string:
                city_script = script.string
                break
        
        if not city_script:
            print("未找到城市列表数据，使用预定义城市代码")
            # 预定义主要城市代码
            return {
                "北京": "101010100",
                "上海": "101020100",
                "广州": "101300600",
                "深圳": "101280600",
                "杭州": "101210100",
                "苏州": "101190400",
                "南京": "101190100",
                "成都": "101270100",
                "西安": "101110100",
                "大连": "101070200",
                "合肥": "101220100",
                "武汉": "101200100",
                "重庆": "101040100",
                "天津": "101030100",
                "苏州": "101190400",
                "郑州": "101180100",
                "长沙": "101250100",
                "沈阳": "101070100",
                "青岛": "101120200",
                "济南": "101120100"
            }
        
        # 提取城市列表JSON数据
        start_pos = city_script.index('cityList') + 9
        end_pos = city_script.index('\n', start_pos) - 1
        city_json_str = city_script[start_pos:end_pos].strip()
        
        # 解析JSON
        city_list = json.loads(city_json_str)
        
        # 构建城市代码字典
        city_codes = {}
        for province in city_list:
            for city in province['subLevelModelList']:
                city_codes[city['name']] = city['code']
        
        return city_codes
        
    except requests.RequestException as e:
        print(f"请求失败: {e}")
        print("使用预定义城市代码")
        # 预定义主要城市代码
        return {
            "北京": "101010100",
            "上海": "101020100",
            "广州": "101300600",
            "深圳": "101280600",
            "杭州": "101210100",
            "苏州": "101190400",
            "南京": "101190100",
            "成都": "101270100",
            "西安": "101110100",
            "大连": "101070200",
            "合肥": "101220100",
            "武汉": "101200100",
            "重庆": "101040100",
            "天津": "101030100",
            "苏州": "101190400",
            "郑州": "101180100",
            "长沙": "101250100",
            "沈阳": "101070100",
            "青岛": "101120200",
            "济南": "101120100"
        }
    except (IndexError, json.JSONDecodeError) as e:
        print(f"解析失败: {e}")
        print("使用预定义城市代码")
        # 预定义主要城市代码
        return {
            "北京": "101010100",
            "上海": "101020100",
            "广州": "101300600",
            "深圳": "101280600",
            "杭州": "101210100",
            "苏州": "101190400",
            "南京": "101190100",
            "成都": "101270100",
            "西安": "101110100",
            "大连": "101070200",
            "合肥": "101220100",
            "武汉": "101200100",
            "重庆": "101040100",
            "天津": "101030100",
            "苏州": "101190400",
            "郑州": "101180100",
            "长沙": "101250100",
            "沈阳": "101070100",
            "青岛": "101120200",
            "济南": "101120100"
        }

def save_city_codes_to_file(city_codes, filename="boss_city_codes.json"):
    """
    将城市代码保存到JSON文件，包含爬取开关配置
    :param city_codes: 城市代码字典
    :param filename: 保存文件名
    """
    try:
        # 创建带有开关的配置结构
        city_config = {}
        for city_name, city_code in city_codes.items():
            city_config[city_name] = {
                "code": city_code,
                "enabled": False  # 默认关闭
            }
        
        # 默认开启指定城市的爬取开关
        enabled_cities = ["北京", "上海", "广州", "深圳", "杭州", "苏州", "南京", "成都", "西安", "大连", "合肥"]
        for city_name in enabled_cities:
            if city_name in city_config:
                city_config[city_name]["enabled"] = True
        
        with open(filename, 'w', encoding='utf-8') as f:
            json.dump(city_config, f, ensure_ascii=False, indent=2)
        print(f"城市代码配置已保存到 {filename}")
    except IOError as e:
        print(f"保存文件失败: {e}")

def load_city_codes_from_file(filename="boss_city_codes.json"):
    """
    从JSON文件加载城市代码
    :param filename: 保存文件名
    :return: 城市代码字典
    """
    try:
        with open(filename, 'r', encoding='utf-8') as f:
            return json.load(f)
    except IOError as e:
        print(f"加载文件失败: {e}")
        return {}

if __name__ == "__main__":
    # 获取城市代码
    city_codes = get_boss_city_codes()
    
    if city_codes:
        # 保存到文件
        save_city_codes_to_file(city_codes)
        
        # 打印部分城市代码
        print("\n主要城市代码:")
        major_cities = ["北京", "上海", "广州", "深圳", "杭州", "成都", "武汉", "重庆", "南京", "苏州"]
        for city in major_cities:
            if city in city_codes:
                print(f"{city}: {city_codes[city]}")
    else:
        print("未获取到城市代码")