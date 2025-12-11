package cc.eguid.tools.simplePortScanningTool;

import cc.eguid.tools.simplePortScanningTool.config.AppConfig;
import cc.eguid.tools.simplePortScanningTool.config.ConfigKeys;
import cc.eguid.tools.simplePortScanningTool.ui.NetworkPortScanner;
import cc.eguid.tools.simplePortScanningTool.ui.SimpleNetworkPortScanner;
import cc.eguid.tools.simplePortScanningTool.util.AppLogger;
import cc.eguid.tools.simplePortScanningTool.util.JreInfoDetector;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;

//TIP 要<b>运行</b>代码，请按 <shortcut actionId="Run"/> 或
// 点击装订区域中的 <icon src="AllIcons.Actions.Execute"/> 图标。
public class App {
    private static AppConfig config;

    static {
        System.setProperty("file.encoding", "UTF-8");
        // 初始化配置
        config = AppConfig.getInstance();

        // 初始化日志（使用配置中的日志级别）
        String logLevel = config.getString(ConfigKeys.LOG_LEVEL);
        String logFile = config.getString(ConfigKeys.LOG_FILE);
        AppLogger.init(logFile,logLevel);
        AppLogger.info("======= Copyright 2025 eguid. All Rights Reserved. =======");
        AppLogger.info("======= 项目发布和下载地址：https://gitee.com/eguid/simple-port-scanning-tool =======");
        AppLogger.info("======= 关注微信公众号：eguid =======");

        String appName=config.getString(ConfigKeys.APP_NAME);

        // 记录启动信息
        AppLogger.info(appName+"应用启动初始化开始");

        AppLogger.info("======= 开始记录JRE环境信息 =======");

        // 记录简化的JRE信息
        var simpleInfo = JreInfoDetector.getSimpleJreInfo();
        for (var entry : simpleInfo.entrySet()) {
            AppLogger.info(String.format("%-20s: %s", entry.getKey(), entry.getValue()));
        }

        // 记录内存信息
        var memoryInfo = JreInfoDetector.getMemoryInfo();
        AppLogger.info(String.format("内存使用 - 最大:%dMB, 已分配:%dMB, 已用:%dMB, 空闲:%dMB",
                memoryInfo.get("max"), memoryInfo.get("total"),
                memoryInfo.get("used"), memoryInfo.get("free")));

        AppLogger.info("======= JRE环境信息记录完成 =======");
    }

    public static void main(String[] args) {
        // 设置FlatLaf主题（类似IDEA）
        String theme=config.getString(ConfigKeys.UI_THEME);
        try {
            // 根据配置文件选择其中一个主题
            if(theme==null||theme.equals("IntelliJ")){
                FlatIntelliJLaf.setup();// 类似IDEA Light主题
            }else if(theme.equals("Light")){
                FlatLightLaf.setup();// 浅色主题
            }else{
                FlatDarkLaf.setup();// 深色主题
            }

            // 或者使用自定义主题
//          FlatLaf.setGlobalExtraDefaults(Collections.singletonMap("@accentColor", "#5C7EBD"));
        } catch (Exception ex) {
            AppLogger.error("主界面UI主题加载失败！",ex);
            ex.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> new NetworkPortScanner());
    }
}
