package com.sie.snest.cloudedge.server;

import com.sie.snest.engine.container.AppLifecycleProcess;
import com.sie.snest.engine.container.Engine;
import com.sie.snest.engine.container.load.WebMode;
import com.sie.snest.engine.container.load.factory.LoaderFactory;
import com.sie.snest.engine.container.manger.IMetaManager;
import com.sie.snest.engine.container.manger.IMetaType;
import com.sie.snest.engine.container.manger.factory.IMetaFactory;
import com.sie.snest.engine.model.Loader;
import com.sie.snest.engine.utils.ConfigUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * @author
 */
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
@ComponentScan(basePackages = "com.sie.snest")
public class Server {
	private final static Logger logger = LoggerFactory.getLogger(Server.class);

	public static void main(String[] args) {
		ConfigUtils.loadAllConfig();

		String metaStoreType = ConfigUtils.get("engine.store.meta.mode");
		String runMode = ConfigUtils.get("engine.run.mode");

		AppLifecycleProcess loader = LoaderFactory.getAppLoader(WebMode.of(runMode));
		IMetaManager metaManager = IMetaFactory.getMetaStoreManager(IMetaType.fromString(metaStoreType));
		loader.setMetaManager(metaManager);
		// 启动引擎
		Loader.setLoader(loader);
		logger.info("Loader: {}, IMetaManager: {}", loader.getClass().getName(), metaManager.getClass().getName());

		Engine.start();

		// 启动SpringBoot
		SpringApplication.run(Server.class, args);

	}
}
