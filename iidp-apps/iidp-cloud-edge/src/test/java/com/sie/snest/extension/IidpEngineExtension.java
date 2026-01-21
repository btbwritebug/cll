package com.sie.snest.extension;

import com.sie.snest.cloudedge.model.CloudRegistrationTest;
import com.sie.snest.engine.container.AppLifecycleProcess;
import com.sie.snest.engine.container.Engine;
import com.sie.snest.engine.container.load.WebMode;
import com.sie.snest.engine.container.load.factory.LoaderFactory;
import com.sie.snest.engine.container.manger.IMetaManager;
import com.sie.snest.engine.container.manger.IMetaType;
import com.sie.snest.engine.container.manger.factory.IMetaFactory;
import com.sie.snest.engine.model.Loader;
import com.sie.snest.engine.utils.ConfigUtils;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @Description
 * @Author kinven
 * @Date 2024/2/27 9:55
 */
public class IidpEngineExtension implements BeforeAllCallback {
    private static final Logger logger = LoggerFactory.getLogger(CloudRegistrationTest.class);

    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
        // 在这里启动容器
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
    }
}
