package cc.eguid.tools.simplePortScanningTool.util;

import java.net.InetAddress;

/**
 * 网络工具
 */
public class NetUtil {

    public static String getLocalIp() {
        try {
            // 优先获取局域网IP（192.168.x.x 或 10.x.x.x）
            java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                java.net.NetworkInterface ni = interfaces.nextElement();

                // 跳过回环接口和未启用的接口
                if (ni.isLoopback() || !ni.isUp()) {
                    continue;
                }

                java.util.Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();

                    // 只处理IPv4地址
                    if (addr instanceof java.net.Inet4Address) {
                        String ip = addr.getHostAddress();

                        // 优先返回192.168.x.x段的IP（最常见的家庭网络）
                        if (ip.startsWith("192.168.")) {
                            System.out.println("检测到局域网IP: " + ip + " (网卡: " + ni.getDisplayName() + ")");
                            return ip;
                        }

                        // 其次是10.x.x.x段
                        if (ip.startsWith("10.")) {
                            System.out.println("检测到局域网IP: " + ip + " (网卡: " + ni.getDisplayName() + ")");
                            return ip;
                        }

                        // 最后是172.16-31.x.x段（但排除172.17.x.x，这通常是Docker）
                        if (ip.startsWith("172.")) {
                            String[] parts = ip.split("\\.");
                            int second = Integer.parseInt(parts[1]);
                            if (second >= 16 && second <= 31 && second != 17) {
                                System.out.println("检测到局域网IP: " + ip + " (网卡: " + ni.getDisplayName() + ")");
                                return ip;
                            }
                        }
                    }
                }
            }

            // 如果没找到局域网IP，返回第一个非回环的IPv4地址
            interfaces = java.net.NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                java.net.NetworkInterface ni = interfaces.nextElement();
                if (ni.isLoopback() || !ni.isUp()) {
                    continue;
                }

                java.util.Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof java.net.Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        System.out.println("使用备用IP: " + ip + " (网卡: " + ni.getDisplayName() + ")");
                        return ip;
                    }
                }
            }

            // 最后的备选方案
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            e.printStackTrace();
            return "localhost";
        }
    }
}
