package cc.eguid.tools.simplePortScanningTool.ui;

import cc.eguid.tools.simplePortScanningTool.util.AppLogger;

import javax.swing.*;
import java.awt.*;

public class ExtMenuModule {
    JMenuBar menuBar;
    JMenu aboutMenu;
    JMenu helpMenu;

    static final String EMOJI_INFO = "\u2139"; // ℹ️
    static final String EMOJI_HELP = "\u2753"; // ❓

    // 创建菜单栏
    public JMenuBar createMenuBar() {
         menuBar = new JMenuBar();
        aboutMenu= new JMenu(EMOJI_INFO+"关于");
        // 帮助菜单
        helpMenu = new JMenu(EMOJI_HELP + " 帮助");

        // 关于菜单项
        JMenuItem aboutItem = new JMenuItem("关于软件");
        aboutItem.addActionListener(e -> showAboutDialog());
        aboutMenu.add(aboutItem);
        menuBar.add(aboutMenu);

        // 使用说明菜单项
        JMenuItem usageItem = new JMenuItem("使用说明");
        usageItem.addActionListener(e -> showUsageDialog());
        helpMenu.add(usageItem);
        menuBar.add(helpMenu);
        return menuBar;
    }

    // 显示关于对话框
    void showAboutDialog() {
        String aboutText =
                "<html>" +
                        "<div style='font-size:14px;'>" +
                        "<h2 style='color:#0066CC; text-align:center;'>网络端口扫描工具</h2>" +
                        "<div style='margin:20px; line-height:1.6;'>" +
                        "<p><b>版本:</b> v1.1.0</p>" +
                        "<p><b>作者:</b> eguid</p>" +
                        "<p><b>关注作者微信公众号:</b> eguid</p>" +
                        "<p><b>发布日期:</b> 2025年12月15日</p>" +
                        "<p><b>GitHub:</b> <a href='https://gitee.com/eguid/simple-port-scanning-tool'>https://gitee.com/eguid/simple-port-scanning-tool</a></p>" +
                        "</ul>" +
                        "<hr>" +
                        "</div>" +
                        "<p style='text-align:center; color:#666;'>Copyright © 2025 eguid. All rights reserved.</p>" +
                        "</div>" +
                        "</html>";

        JTextPane textPane = new JTextPane();
        textPane.setContentType("text/html");
        textPane.setText(aboutText);
        textPane.setEditable(false);
        textPane.setBackground(new Color(240, 245, 255));
        textPane.setCaretPosition(0);

        // 添加超链接支持
        textPane.addHyperlinkListener(e -> {
            if (e.getEventType() == javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) {
                try {
                    Desktop.getDesktop().browse(e.getURL().toURI());
                } catch (Exception ex) {
                    AppLogger.error("打开链接失败: " + ex.getMessage());
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(textPane);
        scrollPane.setPreferredSize(new Dimension(500, 400));

        JOptionPane.showMessageDialog(null, scrollPane,
                "关于软件", JOptionPane.NO_OPTION);
    }

    // 显示使用说明对话框
    void showUsageDialog() {
        String usageText =
                "<html>" +
                        "<div style='font-size:14px;'>" +
                        "<h3 style='color:#0066CC;'>使用说明</h3>" +
                        "<div style='margin:15px; line-height:1.6;'>" +
                        "<p><b>1. IP段格式:</b></p>" +
                        "<ul>" +
                        "<li>192.168 (扫描192.168.0.1-192.168.255.255)</li>" +
                        "<li>192.168.1 (扫描192.168.1.1-192.168.1.255)</li>" +
                        "<li>192.168.103 (扫描192.168.103.1-192.168.103.255)</li>" +
                        "<li>192.168.103.100 (扫描单个IP)</li>" +
                        "</ul>" +
                        "<p><b>2. 端口范围:</b></p>" +
                        "<ul>" +
                        "<li>支持单个端口: 8080</li>" +
                        "<li>支持端口范围: 80-100 (扫描80到100端口)</li>" +
                        "<li>范围限制: 1-65535</li>" +
                        "</ul>" +
                        "<p><b>3. 线程设置:</b></p>" +
                        "<ul>" +
                        "<li>默认线程数: CPU核心数 × 2</li>" +
                        "<li>建议范围: 10-100</li>" +
                        "<li>线程越多，扫描越快，但消耗更多系统资源</li>" +
                        "</ul>" +
                        "<p><b>4. 扫描结果:</b></p>" +
                        "<ul>" +
                        "<li>绿色✅表示端口开放</li>" +
                        "<li>支持点击表头排序</li>" +
                        "<li>右键表格可复制结果</li>" +
                        "</ul>" +
                        "</div>" +
                        "</div>" +
                        "</html>";

        JTextPane textPane = new JTextPane();
        textPane.setContentType("text/html");
        textPane.setText(usageText);
        textPane.setEditable(false);
        textPane.setBackground(new Color(255, 255, 240));
        textPane.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(textPane);
        scrollPane.setPreferredSize(new Dimension(500, 400));

        JOptionPane.showMessageDialog(null, scrollPane,
                "使用说明", JOptionPane.INFORMATION_MESSAGE);
    }
}
