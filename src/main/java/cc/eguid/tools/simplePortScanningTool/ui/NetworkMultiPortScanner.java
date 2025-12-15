package cc.eguid.tools.simplePortScanningTool.ui;

import cc.eguid.tools.simplePortScanningTool.util.AppLogger;
import cc.eguid.tools.simplePortScanningTool.util.Utils;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 内网多IP多端口扫描工具 - 多线程版
 * @author eguid
 */
public class NetworkMultiPortScanner extends JFrame {
    private JTextField networkField;
    private JTextField startPortField;
    private JTextField endPortField;
    private JSpinner threadSpinner;
    private JButton scanButton;
    private JButton stopButton;
    private JProgressBar progressBar;
    private JLabel statusLabel;
    private JLabel currentScanLabel;
    private JLabel timeLabel;
    private JTable resultTable;
    private DefaultTableModel tableModel;
    private JLabel progressLabel;
    private JMenuBar menuBar;
    private JMenu aboutMenu;
    private JMenu helpMenu;

    private volatile boolean scanning = false;
    private Thread scanThread;
    private ExecutorService executorService;
    private AtomicInteger currentProgress = new AtomicInteger(0);
    private AtomicInteger successCount = new AtomicInteger(0);
    private AtomicInteger activeThreads = new AtomicInteger(0);

    private long startTime;

    // Emoji图标
    private static final String EMOJI_SCAN = "\uD83D\uDD0D"; // 🔍
    private static final String EMOJI_STOP = "\u23F9"; // ⏹️
    private static final String EMOJI_SUCCESS = "\u2705"; // ✅
    private static final String EMOJI_ERROR = "\u274C"; // ❌
    private static final String EMOJI_WARNING = "\u26A0"; // ⚠️
    private static final String EMOJI_INFO = "\u2139"; // ℹ️
    private static final String EMOJI_COMPUTER = "\uD83D\uDCBB"; // 💻
    private static final String EMOJI_PORT = "\uD83D\uDD0C"; // 🔌
    private static final String EMOJI_NETWORK = "\uD83C\uDF10"; // 🌐
    private static final String EMOJI_TARGET = "\uD83D\uDDE1"; // 🗡️
    private static final String EMOJI_THREAD = "\uD83D\uDD27"; // 🔧
    private static final String EMOJI_TIME = "\u23F1"; // ⏱️
    private static final String EMOJI_HELP = "\u2753"; // ❓

    //logo配置
    private static final String LOGO_RESOURCE = "/logo.png";

    public NetworkMultiPortScanner() {
        initUI();
        setTitle("网络端口扫描工具");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 650); // 稍微增加高度以适应端口范围输入
        setLocationRelativeTo(null);

        setWindowIcon();
        createMenuBar();
        setVisible(true);
    }

    private void initUI() {
        setLayout(new BorderLayout(10, 10));

        // 顶部控制面板
        JPanel controlPanel = createControlPanel();
        add(controlPanel, BorderLayout.NORTH);

        // 中间结果表格
        JPanel resultPanel = createResultPanel();
        add(resultPanel, BorderLayout.CENTER);

        // 底部状态栏（包含状态和当前扫描信息）
        JPanel bottomPanel = createBottomPanel();
        add(bottomPanel, BorderLayout.SOUTH);
    }

    // 创建菜单栏
    private void createMenuBar() {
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
        setJMenuBar(menuBar);
    }

    // 显示关于对话框
    private void showAboutDialog() {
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

        JOptionPane.showMessageDialog(this, scrollPane,
                "关于软件", JOptionPane.NO_OPTION);
    }

    // 显示使用说明对话框
    private void showUsageDialog() {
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

        JOptionPane.showMessageDialog(this, scrollPane,
                "使用说明", JOptionPane.INFORMATION_MESSAGE);
    }

    // 替换原来的setWindowIcon方法
    private boolean setWindowIcon() {
        // 优先尝试从资源加载
        ImageIcon icon = Utils.loadIconFromResource(LOGO_RESOURCE);
        if (icon != null) {
            setIconImage(icon.getImage());
            return true;
            // 尝试从外部文件加载
        } else if (loadIconFromFile(LOGO_RESOURCE)) {
            return true;
        }
        return false;
    }

    // 从文件系统加载图标
    private boolean loadIconFromFile(String filePath) {
        try {
            File iconFile = new File(filePath);
            if (iconFile.exists()) {
                ImageIcon icon = new ImageIcon(filePath);
                setIconImage(icon.getImage());
                return true;
            }
        } catch (Exception e) {
            AppLogger.error("加载图标文件失败: " + filePath + " - " + e.getMessage());
        }
        return false;
    }

    private JPanel createControlPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                EMOJI_NETWORK + " 扫描设置",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                null,
                new Color(0, 102, 204)
        ));
        panel.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 网络段输入
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        panel.add(new JLabel("网段:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        networkField = new JTextField("192.168");
        networkField.setToolTipText("支持格式:\n" +
                "• 192.168 (扫描192.168.0.1-192.168.255.255)\n" +
                "• 192.168.1 (扫描192.168.1.1-192.168.1.255)\n" +
                "• 192.168.103 (扫描192.168.103.1-192.168.103.255)\n" +
                "• 192.168.103.100 (扫描单个IP)");
        panel.add(networkField, gbc);

        // 起始端口输入
        gbc.gridx = 2;
        gbc.weightx = 0;
        panel.add(new JLabel("起始端口:"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.5;
        startPortField = new JTextField("80");
        startPortField.setToolTipText("请输入起始端口号 (1-65535)");
        startPortField.setColumns(6);
        panel.add(startPortField, gbc);

        // 分隔符
        gbc.gridx = 4;
        gbc.weightx = 0;
        JLabel dashLabel = new JLabel(" - ");
        dashLabel.setForeground(Color.GRAY);
        panel.add(dashLabel, gbc);

        // 结束端口输入
        gbc.gridx = 5;
        gbc.weightx = 0.5;
        endPortField = new JTextField("100");
        endPortField.setToolTipText("请输入结束端口号 (1-65535)");
        endPortField.setColumns(6);
        panel.add(endPortField, gbc);

        // 线程数调整
        gbc.gridx = 6;
        gbc.weightx = 0;
        panel.add(new JLabel(EMOJI_THREAD + " 线程:"), gbc);

        gbc.gridx = 7;
        gbc.weightx = 0.5;
        int coreCount = Runtime.getRuntime().availableProcessors();
        int defaultThreads = coreCount * 2;

        SpinnerNumberModel spinnerModel = new SpinnerNumberModel(
                defaultThreads, // 初始值
                1,              // 最小值
                100,            // 最大值
                1               // 步长
        );
        threadSpinner = new JSpinner(spinnerModel);
        threadSpinner.setToolTipText("线程数 (CPU核心数: " + coreCount + "，推荐: " + defaultThreads + ")");

        // 设置编辑器
        JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) threadSpinner.getEditor();
        editor.getTextField().setColumns(3);

        panel.add(threadSpinner, gbc);

        // 按钮
        gbc.gridx = 8;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        scanButton = createStyledButton(EMOJI_SCAN + " 开始扫描", new Color(105, 172, 222));
        panel.add(scanButton, gbc);

        gbc.gridx = 9;
        stopButton = createStyledButton(EMOJI_STOP + " 停止扫描", new Color(205, 222, 222));
        stopButton.setEnabled(false);
        panel.add(stopButton, gbc);

        // 进度条和进度标签 - 第二行
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 6;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setBackground(Color.WHITE);
        progressBar.setForeground(new Color(60, 179, 113));
        progressBar.setVisible(false);
        panel.add(progressBar, gbc);

        gbc.gridx = 6;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        progressLabel = new JLabel("0/0");
        progressLabel.setForeground(Color.GRAY);
        progressLabel.setVisible(false);
        panel.add(progressLabel, gbc);

        // 耗时标签
        gbc.gridx = 8;
        gbc.gridwidth = 2;
        timeLabel = new JLabel(EMOJI_TIME + " 耗时: --");
        timeLabel.setForeground(new Color(100, 100, 100));
        panel.add(timeLabel, gbc);

        // 事件监听
        scanButton.addActionListener(e -> startScanning());
        stopButton.addActionListener(e -> stopScanning());

        return panel;
    }

    private JPanel createResultPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                EMOJI_INFO + " 扫描结果",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                null,
                new Color(0, 102, 204)
        ));
        panel.setBackground(Color.WHITE);

        // 创建表格
        String[] columnNames = {"序号", "IP地址", "端口", "状态"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // 不可编辑
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class; // 序号
                if (columnIndex == 2) return Integer.class; // 端口
                return String.class;
            }
        };

        resultTable = new JTable(tableModel);
        resultTable.setRowHeight(25);
        resultTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultTable.setAutoCreateRowSorter(true); // 允许排序

        // 设置列宽
        resultTable.getColumnModel().getColumn(0).setPreferredWidth(60); // 序号
        resultTable.getColumnModel().getColumn(1).setPreferredWidth(150); // IP地址
        resultTable.getColumnModel().getColumn(2).setPreferredWidth(80); // 端口
        resultTable.getColumnModel().getColumn(3).setPreferredWidth(100); // 状态

        // 添加表格到滚动面板
        JScrollPane scrollPane = new JScrollPane(resultTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 225)));

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createBottomPanel() {
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(new Color(240, 240, 245));

        // 状态栏部分
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(new Color(240, 240, 245));
        statusPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(200, 200, 210)),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));

        statusLabel = new JLabel(EMOJI_INFO + " 就绪，请输入网段和端口范围后开始扫描");
        statusLabel.setForeground(new Color(70, 70, 70));

        statusPanel.add(statusLabel, BorderLayout.WEST);

        // 当前扫描信息部分
        JPanel currentScanPanel = new JPanel(new BorderLayout());
        currentScanPanel.setBackground(new Color(230, 240, 255));
        currentScanPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(180, 200, 230)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        currentScanLabel = new JLabel(EMOJI_TARGET + " 当前扫描: --");
        currentScanLabel.setForeground(new Color(0, 80, 160));
        currentScanLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel labelContainer = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        labelContainer.setBackground(new Color(230, 240, 255));
        labelContainer.add(currentScanLabel);

        currentScanPanel.add(labelContainer, BorderLayout.CENTER);

        // 将两部分添加到主底部面板
        bottomPanel.add(statusPanel, BorderLayout.NORTH);
        bottomPanel.add(currentScanPanel, BorderLayout.SOUTH);

        return bottomPanel;
    }

    private JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color.darker()),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(color.brighter());
            }

            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(color);
            }
        });

        return button;
    }

    private void startScanning() {
        // 验证输入
        String network = networkField.getText().trim();
        String startPortStr = startPortField.getText().trim();
        String endPortStr = endPortField.getText().trim();

        if (network.isEmpty() || startPortStr.isEmpty() || endPortStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    EMOJI_WARNING + " 请输入网段和端口范围",
                    "输入错误",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 验证端口范围
        int startPort, endPort;
        try {
            startPort = Integer.parseInt(startPortStr);
            endPort = Integer.parseInt(endPortStr);

            if (startPort < 1 || startPort > 65535 || endPort < 1 || endPort > 65535) {
                throw new NumberFormatException();
            }

            if (startPort > endPort) {
                AppLogger.warn(EMOJI_ERROR + " 起始端口不能大于结束端口");
                JOptionPane.showMessageDialog(this,
                        EMOJI_ERROR + " 起始端口不能大于结束端口",
                        "端口范围错误",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

        } catch (NumberFormatException e) {
            AppLogger.warn(EMOJI_ERROR + " 端口号必须是1-65535之间的整数");
            JOptionPane.showMessageDialog(this,
                    EMOJI_ERROR + " 端口号必须是1-65535之间的整数",
                    "端口号错误",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 计算总端口数
        int totalPorts = endPort - startPort + 1;
        if (totalPorts > 1000) {
            int result = JOptionPane.showConfirmDialog(this,
                    EMOJI_WARNING + " 您要扫描 " + totalPorts + " 个端口，可能会耗时较长，是否继续？",
                    "端口范围较大",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);

            if (result != JOptionPane.YES_OPTION) {
                return;
            }
        }

        // 验证网段格式
        String[] parts = network.split("\\.");
        if (parts.length < 1 || parts.length > 4) {
            AppLogger.warn(EMOJI_ERROR + " 网段格式错误!");
            JOptionPane.showMessageDialog(this,
                    EMOJI_ERROR + " 网段格式错误，支持格式:\n" +
                            "• 192.168 (扫描整个B类网段)\n" +
                            "• 192.168.1 (扫描C类网段)\n" +
                            "• 192.168.103 (扫描指定第三段)\n" +
                            "• 192.168.103.100 (扫描单个IP)",
                    "网段错误",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 验证每段是否都是数字
        for (String part : parts) {
            try {
                int num = Integer.parseInt(part);
                if (num < 0 || num > 255) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                AppLogger.warn(EMOJI_ERROR + " 网段格式错误: " + part + " 不是有效的IP段(0-255)");
                JOptionPane.showMessageDialog(this,
                        EMOJI_ERROR + " 网段格式错误: " + part + " 不是有效的IP段(0-255)",
                        "网段错误",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        // 获取线程数
        int threadCount = (int) threadSpinner.getValue();
        if (threadCount < 1 || threadCount > 100) {
            AppLogger.warn(EMOJI_ERROR + " 线程数必须在1-100之间!");
            JOptionPane.showMessageDialog(this,
                    EMOJI_ERROR + " 线程数必须在1-100之间",
                    "线程数错误",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 清空之前的结果
        tableModel.setRowCount(0);

        // 开始扫描
        scanning = true;
        scanButton.setEnabled(false);
        stopButton.setEnabled(true);
        networkField.setEnabled(false);
        startPortField.setEnabled(false);
        endPortField.setEnabled(false);
        threadSpinner.setEnabled(false);
        progressBar.setVisible(true);
        progressBar.setValue(0);
        progressLabel.setVisible(true);

        // 重置计数器
        currentProgress.set(0);
        successCount.set(0);
        activeThreads.set(0);

        // 记录开始时间
        startTime = System.currentTimeMillis();

        // 初始化当前扫描信息
        currentScanLabel.setText(EMOJI_TARGET + " 当前扫描: 准备开始...");
        currentScanLabel.setForeground(new Color(0, 80, 160));

        // 更新耗时显示
        updateTimeElapsed();

        // 启动计时器，每秒更新一次耗时显示
        Timer timer = new Timer(1000, e -> updateTimeElapsed());
        timer.start();

        // 更新状态
        statusLabel.setText(EMOJI_SCAN + " 正在准备扫描...");

        // 启动扫描线程
        scanThread = new Thread(() -> {
            try {
                // 生成要扫描的IP列表
                List<String> ipList = generateIPList(network);
                int totalIPs = ipList.size();

                if (totalIPs == 0) {
                    SwingUtilities.invokeLater(() -> {
                        AppLogger.warn(EMOJI_ERROR + "网段错误。无法生成IP列表，请检查网段格式");
                        JOptionPane.showMessageDialog(this,
                                EMOJI_ERROR + " 无法生成IP列表，请检查网段格式",
                                "网段错误",
                                JOptionPane.ERROR_MESSAGE);
                        resetUI();
                        timer.stop();
                    });
                    return;
                }

                // 计算总任务数（IP数 × 端口数）
                int totalTasks = totalIPs * totalPorts;

                // 创建线程池
                executorService = Executors.newFixedThreadPool(threadCount);

                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText(EMOJI_SCAN + " 正在扫描 " + totalIPs + " 个IP，端口: " +
                            startPort + "-" + endPort + " (" + threadCount + "线程)");
                    progressLabel.setText("0/" + totalTasks);
                });

                // 创建任务列表
                List<Future<ScanResult>> futures = new ArrayList<>();

                // 批量提交扫描任务到线程池
                for (String ip : ipList) {
                    if (!scanning) break;

                    for (int port = startPort; port <= endPort; port++) {
                        if (!scanning) break;

                        final int currentPort = port;

                        // 提交扫描任务到线程池
                        Future<ScanResult> future = executorService.submit(() -> {
                            activeThreads.incrementAndGet();
                            try {
                                // 更新当前扫描信息
                                SwingUtilities.invokeLater(() -> {
                                    currentScanLabel.setText(EMOJI_TARGET + " 正在扫描: " + ip + ":" + currentPort);
                                });

                                ScanResult result = scanPort(ip, currentPort);

                                // 更新进度
                                int current = currentProgress.incrementAndGet();
                                int progress = (int) ((current * 100.0) / totalTasks);

                                SwingUtilities.invokeLater(() -> {
                                    progressBar.setValue(progress);
                                    progressBar.setString("扫描进度: " + progress + "%");
                                    progressLabel.setText(current + "/" + totalTasks);

                                    // 每50个更新一次状态
                                    if (current % 50 == 0) {
                                        statusLabel.setText(EMOJI_SCAN + " 已扫描: " + current + "/" + totalTasks +
                                                " 发现: " + successCount.get() + " (" + activeThreads.get() + "线程运行中)");
                                    }
                                });

                                if (result.success) {
                                    successCount.incrementAndGet();
                                    SwingUtilities.invokeLater(() -> {
                                        addResultToTable(result);
                                        currentScanLabel.setForeground(new Color(0, 150, 0)); // 绿色表示成功
                                    });
                                } else {
                                    SwingUtilities.invokeLater(() -> {
                                        currentScanLabel.setForeground(new Color(0, 80, 160)); // 蓝色表示进行中
                                    });
                                }

                                return result;
                            } finally {
                                activeThreads.decrementAndGet();
                            }
                        });

                        futures.add(future);

                        // 控制提交速度，避免一次性提交太多任务
                        if (futures.size() >= threadCount * 2) {
                            // 等待一些任务完成
                            while (futures.size() > threadCount && scanning) {
                                // 移除已完成的任务
                                futures.removeIf(Future::isDone);
                                Thread.sleep(10);
                            }
                        }

                        // 添加微小延迟，避免过快提交
                        Thread.sleep(1);
                    }
                }

                // 等待所有任务完成
                executorService.shutdown();
                executorService.awaitTermination(1, TimeUnit.HOURS);

                // 计算总耗时
                long endTime = System.currentTimeMillis();
                long totalTime = endTime - startTime;
                String timeStr = formatTime(totalTime);

                // 扫描完成
                SwingUtilities.invokeLater(() -> {
                    timer.stop();
                    scanning = false;
                    scanButton.setEnabled(true);
                    stopButton.setEnabled(false);
                    networkField.setEnabled(true);
                    startPortField.setEnabled(true);
                    endPortField.setEnabled(true);
                    threadSpinner.setEnabled(true);
                    progressBar.setVisible(false);
                    progressLabel.setVisible(false);
                    currentScanLabel.setText(EMOJI_TARGET + " 扫描完成");
                    currentScanLabel.setForeground(new Color(0, 150, 0)); // 绿色完成状态

                    timeLabel.setText(EMOJI_TIME + " 耗时: " + timeStr);

                    int finalSuccessCount = successCount.get();
                    if (finalSuccessCount > 0) {
                        statusLabel.setText(EMOJI_SUCCESS + " 扫描完成！共发现了 " + finalSuccessCount +
                                " 个开放端口。端口范围：" + startPort + "-" + endPort + "。耗时：" + timeStr);
                        AppLogger.info(EMOJI_SUCCESS + " 扫描完成！共发现了 " + finalSuccessCount +
                                " 个开放端口。端口范围：" + startPort + "-" + endPort + "。耗时：" + timeStr);
                    } else {
                        statusLabel.setText(EMOJI_INFO + " 扫描完成！未发现开放端口。端口范围：" + startPort +
                                "-" + endPort + "。耗时：" + timeStr);
                        AppLogger.info(EMOJI_INFO + " 扫描完成！未发现开放端口。端口范围：" + startPort +
                                "-" + endPort + "。耗时：" + timeStr);
                    }
                });

            } catch (InterruptedException e) {
                // 被中断，正常停止
                SwingUtilities.invokeLater(() -> {
                    timer.stop();
                    resetUI();
                    currentScanLabel.setText(EMOJI_TARGET + " 扫描已停止");
                    currentScanLabel.setForeground(new Color(180, 0, 0)); // 红色表示停止
                    statusLabel.setText(EMOJI_STOP + " 扫描已停止");
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    timer.stop();
                    resetUI();
                    currentScanLabel.setText(EMOJI_TARGET + " 扫描出错");
                    currentScanLabel.setForeground(new Color(180, 0, 0)); // 红色表示错误
                    statusLabel.setText(EMOJI_ERROR + " 扫描过程中出现错误: " + e.getMessage());
                    AppLogger.info(EMOJI_ERROR + " 扫描过程中出现错误: " + e.getMessage());
                    e.printStackTrace();
                });
            } finally {
                // 确保线程池关闭
                if (executorService != null && !executorService.isShutdown()) {
                    executorService.shutdownNow();
                }
            }
        }, "PortScanner");

        scanThread.start();
    }

    // 格式化时间
    private String formatTime(long milliseconds) {
        if (milliseconds < 1000) {
            return milliseconds + "毫秒";
        } else if (milliseconds < 60000) {
            double seconds = milliseconds / 1000.0;
            DecimalFormat df = new DecimalFormat("#0.0");
            return df.format(seconds) + "秒";
        } else {
            long minutes = milliseconds / 60000;
            long seconds = (milliseconds % 60000) / 1000;
            return minutes + "分" + seconds + "秒";
        }
    }

    // 更新耗时显示
    private void updateTimeElapsed() {
        if (scanning) {
            long elapsed = System.currentTimeMillis() - startTime;
            String timeStr = formatTime(elapsed);
            timeLabel.setText(EMOJI_TIME + " 耗时: " + timeStr);
        }
    }

    // 生成IP列表的方法
    private List<String> generateIPList(String network) {
        List<String> ipList = new ArrayList<>();
        String[] parts = network.split("\\.");

        if (parts.length == 2) {
            // 格式: 192.168.x.x (扫描整个B类网段)
            String prefix = parts[0] + "." + parts[1];
            for (int i = 0; i <= 255; i++) {
                for (int j = 1; j <= 255; j++) { // 从1开始，避免.0地址
                    ipList.add(prefix + "." + i + "." + j);
                }
            }
        } else if (parts.length == 3) {
            // 格式: 192.168.1.x (扫描C类网段)
            String prefix = parts[0] + "." + parts[1] + "." + parts[2];
            for (int i = 1; i <= 255; i++) { // 从1开始，避免.0地址
                ipList.add(prefix + "." + i);
            }
        } else if (parts.length == 4) {
            // 格式: 192.168.1.1 (单个IP)
            ipList.add(network);
        }

        return ipList;
    }

    private ScanResult scanPort(String ip, int port) {
        ScanResult result = new ScanResult(ip, port);

        try {
            InetAddress address = InetAddress.getByName(ip);

            // 设置较短的超时时间，加快扫描速度
            int timeout = 100; // 100毫秒

            // 先尝试ping一下（100毫秒超时）
            if (address.isReachable(100)) {
                // 尝试连接端口
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(address, port), timeout);
                    result.success = true;
                    result.status = "端口开放";
                } catch (SocketTimeoutException e) {
                    result.status = "连接超时";
                } catch (Exception e) {
                    result.status = "连接拒绝";
                }
            } else {
                result.status = "主机不可达";
            }
        } catch (Exception e) {
            result.status = "地址无效";
        }

        return result;
    }

    private void addResultToTable(ScanResult result) {
        int rowNum = tableModel.getRowCount() + 1;
        String statusWithEmoji = EMOJI_SUCCESS + " " + result.status;
        tableModel.addRow(new Object[]{rowNum, result.ip, result.port, statusWithEmoji});
    }

    private void resetUI() {
        scanning = false;
        scanButton.setEnabled(true);
        stopButton.setEnabled(false);
        networkField.setEnabled(true);
        startPortField.setEnabled(true);
        endPortField.setEnabled(true);
        threadSpinner.setEnabled(true);
        progressBar.setVisible(false);
        progressLabel.setVisible(false);

        // 关闭线程池
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdownNow();
        }
    }

    private void stopScanning() {
        scanning = false;
        SwingUtilities.invokeLater(() -> {
            currentScanLabel.setText(EMOJI_TARGET + " 正在停止...");
            currentScanLabel.setForeground(new Color(200, 100, 0)); // 橙色表示正在停止
            statusLabel.setText(EMOJI_STOP + " 正在停止扫描...");
        });

        if (scanThread != null && scanThread.isAlive()) {
            scanThread.interrupt();
        }

        // 关闭线程池
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdownNow();
        }

        // 恢复UI状态
        SwingUtilities.invokeLater(() -> {
            resetUI();
            currentScanLabel.setText(EMOJI_TARGET + " 扫描已停止");
            currentScanLabel.setForeground(new Color(180, 0, 0));
            statusLabel.setText(EMOJI_STOP + " 扫描已停止");
        });
    }

    // 扫描结果类
    private static class ScanResult {
        String ip;
        int port;
        boolean success;
        String status;

        ScanResult(String ip, int port) {
            this.ip = ip;
            this.port = port;
            this.success = false;
            this.status = "未扫描";
        }
    }
}

