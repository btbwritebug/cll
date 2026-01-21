package com.sie.snest.cloudedge.constant;

/**
 * @Description 自生应用的常量
 * @Author kinven
 * @Date 2024/3/8 12:00
 */
public interface Constants {

    String DOT = ".";

    /**
     * 字符串逗号分隔符号
     */
    String COMMA = ",";

    /**
     * 冒号版本分隔符号
     */
    String COLON = ":";

    /**
     * 分号，模块分隔符号
     */
    String SEMICOLON = ";";

    String REDIS_LOCK_MODEL_KEY = "lock_model_list";

    /**
     * 日志跟踪表达式 log 格式
     */
    String LOG_TRACE_INFO = "跟踪ID【{}】，项目【{}】，应用【{}】，状态：【{}】,信息：【{}】";

    /**
     * 连接超时毫秒
     */
    int CONNECT_TIMEOUT_MILLISECOND = 500;

    /**
     * 读取超时毫秒
     */
    int READ_TIMEOUT_MILLISECOND = 500;

    /**
     * 重试次数
     */
    int MAX_RETRIES = 3;

    /**
     * 超时时间毫秒
     */
    int TIMEOUT_MILLISECOND = 30000;;

    /**
     * 超时时间秒
     */
    int TIMEOUT_SECOND = 30;

    /**
     * 超时时间分钟,单位是秒
     */
    int TIMEOUT_MINUTES = 30 * 60;


    /**
     * 超时时间分钟,单位是秒
     */
    int INSTALL_TIMEOUT_MINUTES = 30;

    long DEFAULT_DELAY = 500L;

    String KEY_RESULT = "result";
    String KEY_DATA = "data";

    String DEFAULT_PUB_PREFIX = "pub_";

    String KEY_INSTALL_TIMEOUT = "installTimeout";

    String KEY_CONNECT_TIMEOUT = "connectTimeout";

    String SERVICE_PATH = "/root/rpc/service";

    String JSON_MEDIA_TYPE = "application/json; charset=utf-8";

    String BIGDECIMAL = "BigDecimal";
}
