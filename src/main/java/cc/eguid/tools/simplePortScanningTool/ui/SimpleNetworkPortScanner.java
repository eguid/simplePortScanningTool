package cc.eguid.tools.simplePortScanningTool.ui;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 内网端口扫描工具 - 单线程版
 * @author eguid
 */
public class SimpleNetworkPortScanner extends JFrame {

    private JTextField networkField;
    private JTextField portField;
    private JButton scanButton;
    private JButton stopButton;
    private JProgressBar progressBar;
    private JLabel statusLabel;
    private JLabel currentScanLabel;
    private JTable resultTable;
    private DefaultTableModel tableModel;
    private JLabel progressLabel;

    private volatile boolean scanning = false;
    private Thread scanThread;
    private AtomicInteger currentProgress = new AtomicInteger(0);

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

    public SimpleNetworkPortScanner() {
        initUI();
        setTitle(EMOJI_COMPUTER + " 内网端口扫描工具");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);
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

        // 端口输入
        gbc.gridx = 2;
        gbc.weightx = 0;
        panel.add(new JLabel("端口:"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 1;
        portField = new JTextField("8080");
        portField.setToolTipText("请输入要扫描的端口号 (1-65535)");
        panel.add(portField, gbc);

        // 按钮
        gbc.gridx = 4;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        scanButton = createStyledButton(EMOJI_SCAN + " 开始扫描", new Color(60, 179, 113));
        panel.add(scanButton, gbc);

        gbc.gridx = 5;
        stopButton = createStyledButton(EMOJI_STOP + " 停止扫描", new Color(205, 92, 92));
        stopButton.setEnabled(false);
        panel.add(stopButton, gbc);

        // 进度条和进度标签
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setBackground(Color.WHITE);
        progressBar.setForeground(new Color(60, 179, 113));
        progressBar.setVisible(false);
        panel.add(progressBar, gbc);

        gbc.gridx = 4;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        progressLabel = new JLabel("0/0");
        progressLabel.setForeground(Color.GRAY);
        progressLabel.setVisible(false);
        panel.add(progressLabel, gbc);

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

        statusLabel = new JLabel(EMOJI_INFO + " 就绪，请输入网段和端口号后开始扫描");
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
        String portStr = portField.getText().trim();

        if (network.isEmpty() || portStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    EMOJI_WARNING + " 请输入网段和端口号",
                    "输入错误",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    EMOJI_ERROR + " 端口号必须是1-65535之间的整数",
                    "端口号错误",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 验证网段格式
        String[] parts = network.split("\\.");
        if (parts.length < 1 || parts.length > 4) {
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
                JOptionPane.showMessageDialog(this,
                        EMOJI_ERROR + " 网段格式错误: " + part + " 不是有效的IP段(0-255)",
                        "网段错误",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        // 清空之前的结果
        tableModel.setRowCount(0);

        // 开始扫描
        scanning = true;
        scanButton.setEnabled(false);
        stopButton.setEnabled(true);
        networkField.setEnabled(false);
        portField.setEnabled(false);
        progressBar.setVisible(true);
        progressBar.setValue(0);
        progressLabel.setVisible(true);

        // 初始化当前扫描信息
        currentScanLabel.setText(EMOJI_TARGET + " 当前扫描: 准备开始...");
        currentScanLabel.setForeground(new Color(0, 80, 160));

        currentProgress.set(0);

        // 更新状态
        statusLabel.setText(EMOJI_SCAN + " 正在准备扫描...");

        // 启动扫描线程
        scanThread = new Thread(() -> {
            try {
                // 生成要扫描的IP列表
                List<String> ipList = generateIPList(network);
                int totalIPs = ipList.size();
                int successCount = 0;

                if (totalIPs == 0) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this,
                                EMOJI_ERROR + " 无法生成IP列表，请检查网段格式",
                                "网段错误",
                                JOptionPane.ERROR_MESSAGE);
                        resetUI();
                    });
                    return;
                }

                // 更新UI显示总IP数
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText(EMOJI_SCAN + " 正在扫描 " + totalIPs + " 个IP，端口: " + port);
                    progressLabel.setText("0/" + totalIPs);
                });

                // 同步扫描所有IP
                for (int i = 0; i < ipList.size() && scanning; i++) {
                    String ip = ipList.get(i);

                    // 更新当前扫描信息
                    final String currentIP = ip;
                    SwingUtilities.invokeLater(() -> {
                        currentScanLabel.setText(EMOJI_TARGET + " 当前扫描: " + currentIP + ":" + port);
                    });

                    // 扫描单个IP
                    ScanResult result = scanPort(ip, port);

                    // 根据扫描结果更新当前扫描信息颜色
                    SwingUtilities.invokeLater(() -> {
                        if (result.success) {
                            currentScanLabel.setForeground(new Color(0, 150, 0)); // 绿色表示成功
                        } else {
                            currentScanLabel.setForeground(new Color(0, 80, 160)); // 蓝色表示进行中
                        }
                    });

                    // 更新进度
                    final int current = currentProgress.incrementAndGet();
                    final int progress = (int) ((current * 100.0) / totalIPs);

                    SwingUtilities.invokeLater(() -> {
                        progressBar.setValue(progress);
                        progressBar.setString("扫描进度: " + progress + "%");
                        progressLabel.setText(current + "/" + totalIPs);
                    });

                    // 如果端口开放，添加到表格
                    if (result.success) {
                        successCount++;
                        SwingUtilities.invokeLater(() -> addResultToTable(result));
                    }

                    // 实时更新状态栏状态
                    if (current % 10 == 0) { // 每扫描10个IP更新一次状态
                        final int finalCurrent = current;
                        int finalSuccessCount1 = successCount;
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText(EMOJI_SCAN + " 已扫描: " + finalCurrent + "/" + totalIPs + " 发现: " + finalSuccessCount1);
                        });
                    }

                    // 添加一点延迟，避免太快
                    Thread.sleep(10); // 10毫秒延迟
                }

                // 扫描完成
                int finalSuccessCount = successCount;
                SwingUtilities.invokeLater(() -> {
                    scanning = false;
                    scanButton.setEnabled(true);
                    stopButton.setEnabled(false);
                    networkField.setEnabled(true);
                    portField.setEnabled(true);
                    progressBar.setVisible(false);
                    progressLabel.setVisible(false);
                    currentScanLabel.setText(EMOJI_TARGET + " 扫描完成");
                    currentScanLabel.setForeground(new Color(0, 150, 0)); // 绿色完成状态

                    if (finalSuccessCount > 0) {
                        statusLabel.setText(EMOJI_SUCCESS + " 扫描完成！发现 " + finalSuccessCount + " 个设备开放了端口 " + port);
                    } else {
                        statusLabel.setText(EMOJI_INFO + " 扫描完成！未发现开放端口 " + port + " 的设备");
                    }
                });

            } catch (InterruptedException e) {
                // 被中断，正常停止
                SwingUtilities.invokeLater(() -> {
                    resetUI();
                    currentScanLabel.setText(EMOJI_TARGET + " 扫描已停止");
                    currentScanLabel.setForeground(new Color(180, 0, 0)); // 红色表示停止
                    statusLabel.setText(EMOJI_STOP + " 扫描已停止");
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    resetUI();
                    currentScanLabel.setText(EMOJI_TARGET + " 扫描出错");
                    currentScanLabel.setForeground(new Color(180, 0, 0)); // 红色表示错误
                    statusLabel.setText(EMOJI_ERROR + " 扫描过程中出现错误: " + e.getMessage());
                    e.printStackTrace();
                });
            }
        }, "PortScanner");

        scanThread.start();
    }

    // 生成IP列表的方法 - 关键修改！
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
        // parts.length == 1 的情况不处理，因为不合法的IP格式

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
        portField.setEnabled(true);
        progressBar.setVisible(false);
        progressLabel.setVisible(false);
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
