package com.sie.snest.cloudedge.utils;

import com.sie.snest.cloudedge.constant.Constants;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static com.sie.snest.cloudedge.constant.Constants.CONNECT_TIMEOUT_MILLISECOND;


/**
 * @Description okhttp的工具类
 * @Author kinven
 * @Date 2024/2/21 14:59
 */
public abstract class OkHttpUtil {

    private static final Logger log = LoggerFactory.getLogger(OkHttpUtil.class);
    private static OkHttpClient client = new OkHttpClient();

    /**
     * get请求
     * @param url 请求地址
     * @param timeout 超时时间
     * @return 响应内容
     */
    public static String get(String url,int timeout) {
        String resultText = null;
        // 创建请求对象
        Request.Builder httpRequestBuilder = new Request.Builder()
                .url(url)
                .get();
        httpRequestBuilder.addHeader("Content-Type", "application/json");

        Request httpRequest = httpRequestBuilder.build();
        OkHttpClient clientWithTimeout = client.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT_MILLISECOND, TimeUnit.MILLISECONDS)
                .readTimeout(timeout, TimeUnit.MILLISECONDS)
                .build();
        try (Response response = clientWithTimeout.newCall(httpRequest).execute()){
            resultText = response.body().string();
            response.close();
            if (!response.isSuccessful()) {
                // 解析响应
                log.warn("请求服务错误 get: {}, code: {}, body: {}", url, response.code(), resultText);
                throw new Exception(String.format("请求[%s]服务错误！",url),new Throwable(resultText));
            }
            return resultText;
        } catch (Exception e) {
            log.error("请求服务错误！",e);
            throw new RuntimeException(e.getMessage());
        }
    }

    /**
     * 默认超时时间为30秒
     * @param url 请求地址
     * @return 响应内容
     */
    public static String get(String url) {
        return get(url, Constants.TIMEOUT_MILLISECOND);
    }

    /**
     * 默认超时时间为30秒
     * @param url 请求地址
     * @param consumer 响应内容
     */
    public static void get(String url, Consumer<String> consumer) {
        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();
        try (Response response = client.newCall(request).execute()) {
            if(!response.isSuccessful()) {
                log.error("请求服务错误！");
                throw new Exception("请求服务错误！",new Throwable(response.body().string()));
            }
            consumer.accept(response.body().string());
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    /**
     * 重试请求
     * @param url 请求地址
     * @return 响应内容
     */
    public static String getByRetry(String url) {
        for (int retry = 0; retry < Constants.MAX_RETRIES; retry++) {
            try {
                return get(url, Constants.TIMEOUT_MILLISECOND);
            } catch (Exception e) {
                log.error("请求服务错误！",e);
                if ((retry + 1) >= Constants.MAX_RETRIES ) {
                    throw new RuntimeException(String.format("重试%s失败, %s",Constants.MAX_RETRIES , e.getMessage()));
                }
                safeSleep(Constants.DEFAULT_DELAY);
            }
        }
        return "error";
    }
    /**
     * post请求
     * @param url 请求地址
     * @param request 请求体
     * @param timeout 超时时间
     * @return 响应内容
     */
    public static String post(String url,Request request,int timeout) {
        String resultText = null;
        // 设置超时时间为30秒
        OkHttpClient clientWithTimeout = client.newBuilder()
                .connectTimeout(timeout, TimeUnit.MILLISECONDS)
                .readTimeout(timeout, TimeUnit.MILLISECONDS)
                .build();
        try(Response response = clientWithTimeout.newCall(request).execute()) {
            resultText = response.body().string();
            if (!response.isSuccessful()) {
                // 解析响应
                log.warn("请求服务错误 post {},request: {}, code: {}, body: {}", url,request.body(),  response.code(), resultText);
                throw new Exception(String.format("请求[%s]服务错误！",url),new Throwable(resultText));
            }
            return resultText;
        } catch (Exception e) {
            log.error("请求服务错误！",e);
            throw new RuntimeException(e.getMessage());
        }

    }
    /**
     * post请求
     * @param url 请求地址
     * @param requestBodyJson 请求体
     * @param timeout 超时时间
     * @return 响应内容
     */
    public static String post(String url,String requestBodyJson,int timeout) {
        String resultText = null;
        // 创建请求对象
        Request httpRequest = buildRequest(url,requestBodyJson);
        return post(url,httpRequest,timeout);
    }

    /**
     * post请求,默认超时时间为30秒
     * @param url 请求地址
     * @param requestBodyJson 请求体
     * @return 响应内容
     */
    public static String post(String url,String requestBodyJson) {
        return post(url,requestBodyJson,Constants.TIMEOUT_MILLISECOND);
    }


    public static Request buildRequest(String url,String requestBodyJson) {
        RequestBody requestBody = RequestBody.create(MediaType.parse(Constants.JSON_MEDIA_TYPE), requestBodyJson);
        Request.Builder httpRequestBuilder = new Request.Builder()
                .url(url)
                .post(requestBody);
        httpRequestBuilder.addHeader("Content-Type", "application/json");
        return httpRequestBuilder.build();
    }

    /**
     * post请求带回调
     * @param url 请求地址
     * @param requestBodyJson 请求体
     * @param consumer 回调函数
     */
    public static void post(String url, String requestBodyJson,Consumer<String> consumer) {
        String resultText = null;
        // 创建请求对象
        RequestBody requestBody = RequestBody.create(MediaType.parse(Constants.JSON_MEDIA_TYPE), requestBodyJson);
        Request.Builder httpRequestBuilder = new Request.Builder()
                .url(url)
                .post(requestBody);
        httpRequestBuilder.addHeader("Content-Type", "application/json");

        Request httpRequest = httpRequestBuilder.build();

        // 设置超时时间为30秒
        OkHttpClient clientWithTimeout = client.newBuilder().build();
        try(Response response = clientWithTimeout.newCall(httpRequest).execute()) {
            resultText = response.body().string();
            if (!response.isSuccessful()) {
                // 解析响应
                log.warn("请求服务错误 post {},request: {}, code: {}, body: {}", url,requestBody,  response.code(), resultText);
                throw new Exception(String.format("请求[%s]服务错误！",url),new Throwable(resultText));
            }
            consumer.accept(resultText);
        } catch (Exception e) {
            log.error("请求服务错误！",e);
            throw new RuntimeException(e.getMessage());
        }
    }

    /**
     * 重试post请求
     * @param url 请求地址
     * @param request 请求体
     * @return 响应内容
     */
    public static String postByRetry(String url,Request request,int timeout) {
        for (int retry = 0; retry < Constants.MAX_RETRIES; retry++) {
            try {
                return post(url,request, Optional.of(timeout).orElse(Constants.TIMEOUT_MILLISECOND));
            } catch (Exception e) {
                log.error("请求服务错误！",e);
                if ((retry + 1) >= Constants.MAX_RETRIES ) {
                    throw new RuntimeException(String.format("重试%s失败, %s",Constants.MAX_RETRIES , e.getMessage()));
                }
                safeSleep(Constants.DEFAULT_DELAY);
            }
        }
        return "error";
    }

    /**
     * 文件上传
     * @param url 请求地址
     * @param fileList 文件列表
     * @param modelId 模型id
     * @param uid 用户id
     * @param description 描述
     * @return 响应内容
     */
    public static String uploadFile(String url, List<File> fileList, String modelId, String uid, String description) {
        MultipartBody.Builder builder = new MultipartBody.Builder();
        builder.setType(MultipartBody.FORM);
        for(File file : fileList) {
            builder.addFormDataPart("file", file.getName(),
                    RequestBody.create(MediaType.parse("application/octet-stream"), file));
        }
        RequestBody requestBody = builder.addFormDataPart("model_id", modelId)
                .addFormDataPart("uid", uid)
                .addFormDataPart("description", description)
                .build();

        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (response.code() == 200) {
                log.info("文件上传成功！"); //Get ResultData;
                return response.body().string();
            } else {
                log.error("文件上传失败！原因：{}" , response.message());
            }
        } catch (IOException e) {
            throw new RuntimeException("文件上传错误！",e);
        }
        return "{}";
    }

    /**
     * 睡眠事件
     * @param millis
     * @return
     */
    public static boolean safeSleep(long millis) {
        long spendTime;
        for(long done = 0L; done >= 0L && done < millis; done += spendTime) {
            long before = System.currentTimeMillis();
            if (!sleep(millis - done)) {
                return false;
            }

            spendTime = System.currentTimeMillis() - before;
            if (spendTime <= 0L) {
                break;
            }
        }
        return true;
    }

    /**
     * 睡眠事件
     * @param millis 毫秒
     * @return 是否成功
     */
    public static boolean sleep(long millis) {
        if (millis > 0L) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException var3) {
                return false;
            }
        }

        return true;
    }

    /**
     * 文件名编码,用户url的传送
     * @param fileName 文件名
     * @return 编码后的文件名
     */
    public static String encodedName(String fileName) {
        String encodedFileName = null;
        try {
            encodedFileName = java.net.URLEncoder.encode(fileName, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            log.error("文件名编码失败！",e);
        }
        return encodedFileName;
    }
}
