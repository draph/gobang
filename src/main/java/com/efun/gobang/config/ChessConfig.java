package com.efun.gobang.config;

import com.efun.gobang.ui.constant.ViewConst;
import java.io.*;
import java.util.Properties;

import com.efun.gobang.util.Resource;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ChessConfig {
	private static ChessConfig cc = new ChessConfig();
	private Properties prop;

	/**
	 * 用户配置目录 - 使用当前工作目录下的 config 子目录
	 */
	private static final String USER_CONFIG_DIR = System.getProperty("user.dir") + File.separator + "config";
	private static final String USER_CONFIG_PATH = USER_CONFIG_DIR + File.separator + "application.properties";

	private ChessConfig() {
		prop = new Properties();
	}

	public static ChessConfig getInstance() {
		return cc;
	}

	/**
	 * 加载配置
	 */
	public boolean loadConfig() {
		try {
			File userConfig = new File(USER_CONFIG_PATH);
			if (userConfig.exists()) {
				try (InputStream input = new FileInputStream(userConfig)) {
					prop.load(input);
				}
				log.info("已加载用户配置: {}", USER_CONFIG_PATH);
			} else {
				prop = Resource.getProperties(ViewConst.CONFIG_NAME);
				log.info("已加载默认配置");
				// 复制默认配置文件到用户目录
				copyDefaultConfig();
			}
			return true;
		} catch (Exception e) {
			log.error("加载配置文件失败", e);
		}
		return false;
	}

	/**
	 * 复制默认配置文件到用户目录
	 */
	private void copyDefaultConfig() {
		try {
			java.nio.file.Files.createDirectories(java.nio.file.Path.of(USER_CONFIG_DIR));
			try (InputStream input = Resource.class.getClassLoader().getResourceAsStream(ViewConst.CONFIG_NAME)) {
				if (input == null) throw new IOException("默认配置不存在");
				java.nio.file.Files.copy(input, java.nio.file.Path.of(USER_CONFIG_PATH));
			}
		} catch (IOException e) {
			log.warn("无法复制默认配置到用户目录", e);
		}
	}

	/**
	 * 读取配置档里的指定属性
	 */
	public String read(String key) {
		return prop.getProperty(key);
	}

	/**
	 * 更新内存中的配置属性；调用 saveConfig 后才保存到文件
	 */
	public void write(String key, String value) {
		prop.put(key, value);
	}

	/**
	 * 保存配置到用户目录
	 */
	public boolean saveConfig() {
		try {
			java.nio.file.Files.createDirectories(java.nio.file.Path.of(USER_CONFIG_DIR));
			try (OutputStream output = new FileOutputStream(USER_CONFIG_PATH)) {
				prop.store(output, "save config");
			}
			log.info("已保存配置到: {}", USER_CONFIG_PATH);
			return true;
		} catch (IOException e) {
			log.error("保存配置文件失败", e);
			return false;
		}
	}
}
