package com.efun.gobang.util;

import java.awt.Image;
import java.io.InputStream;
import java.net.URL;
import java.util.Properties;

import javax.swing.ImageIcon;

import com.efun.gobang.Gobang;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Resource {
    /**
   * 从 classpath 获取资源地址
   *
   * @param s classpath 根目录下的资源路径
   * @return 资源地址，未找到时返回 null
   */
  private static URL getResource(String s) {
      return Gobang.class.getClassLoader().getResource(s);
  }

  /**
   * 从 classpath 加载图片
   *
   * @param path classpath 根目录下的图片路径
   * @return 图片图标
   */
  public static ImageIcon getImage(String path) {
      return new ImageIcon(getResource(path));
  }

  /**
   * 获取缩放后的图片（用于弹窗图标等需要固定尺寸的场景）
   *
   * @param path classpath 图片路径
   * @param size 目标边长（正方形）
   * @return 缩放后的图标
   */
  public static ImageIcon getScaledImage(String path, int size) {
      Image image = getImage(path).getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
      return new ImageIcon(image);
  }

    /**
     * 从 classpath 获取配置文件（兼容 IDE 及 jar 包）
     * @param resourcePath classpath 根下的路径（不含“src/main/resources”前缀）
     * @return 已加载的配置属性
     * @throws Exception 配置资源不存在或读取失败
     */
    public static Properties getProperties(String resourcePath) throws Exception {
        Properties prop = new Properties();
        InputStream in = Gobang.class.getClassLoader().getResourceAsStream(resourcePath);
        if (in == null) {
            log.error("未在 classpath 中找到配置文件: {}", resourcePath);
            throw new RuntimeException("配置文件不存在: " + resourcePath);
        }
        try (in) { prop.load(in); }
        return prop;
    }
}