package com.sie.snest.cloudedge.utils;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sie.snest.cloudedge.constant.Constants;
import com.sie.snest.cloudedge.model.CloudEdgeProxy;
import okhttp3.*;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * @Description 参考调用service的结构进行输入
 * @Author kinven
 * @Date 2024/2/1 15:41
 */
public abstract class JsonRpcClientUtil {

    private static final Logger log = LoggerFactory.getLogger(JsonRpcClientUtil.class);

    private static OkHttpClient client;

    static {
        client = new OkHttpClient();
    }

    /**
     * 构建请求对象
     * @param hostUrl 服务地址
     * @param apiPath 服务路径
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @param tag 服务版本
     * @param args 请求参数
     * @param context 请求上下文
     * @return 请求对象
     */
    public static Request buildJsonRpcRequest(String hostUrl,String apiPath,String app,String model,String service, String tag,JSONObject args,Map<String,Object> context) {
        return buildJsonRpcRequest(hostUrl,apiPath,app,model,service,tag,args,context,new HashMap<>());
    }

    /**
     * 构建请求对象，带上请求头的
     * @param hostUrl 服务地址
     * @param apiPath 服务路径
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @param tag 服务版本
     * @param args 请求参数
     * @param context 请求上下文
     * @param headers 请求头
     * @return 请求对象
     */
    public static Request buildJsonRpcRequest(String hostUrl,String apiPath,String app,String model,String service, String tag,JSONObject args,Map<String,Object> context,Map<String,Object> headers) {
        String serverUrl = String.format("%s%s",hostUrl,apiPath) ;
        // 构建请求体
        JSONObject request = new JSONObject();
        request.put("jsonrpc", "2.0");
        request.put("method", "service");
        request.put("id", "guid");
        JSONObject params = new JSONObject();
        request.put("params", params);
        params.put("app",app);
        params.put("service",service);
        params.put("model",model);
        params.put("tag", Optional.ofNullable(tag).orElse("master"));
        params.put("args",args);
        params.put("context",Optional.ofNullable(context).orElse(new JSONObject()));
        params.getJSONObject("context").putIfAbsent("lang", "zh_CN");
        // 创建请求对象
        RequestBody requestBody = RequestBody.create(MediaType.parse(Constants.JSON_MEDIA_TYPE), JSONObject.toJSONString(request));
        // 创建请求对象
        Request.Builder httpRequestBuilder = new Request.Builder()
                .url(serverUrl)
                .post(requestBody);
        if(StringUtils.isNotBlank(MapUtils.getString(headers,"token"))) {
            httpRequestBuilder.header("Authorization",String.format("Bearer %s", MapUtils.getString(headers,"token")));
        }
        // 添加自定义的Header头
        httpRequestBuilder.addHeader("Content-Type", "application/json");

        return httpRequestBuilder.build();
    }


    /**
     * 调用服务
     * @param hostUrl 服务地址
     * @param apiPath 服务路径
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @param tag 服务版本
     * @param args 请求参数
     * @param context 请求上下文
     * @return 响应内容
     */
    public static String callApi(String hostUrl,String apiPath,String app,String model,String service, String tag,JSONObject args,Map<String,Object> context) {
        try {
            Request httpRequest = buildJsonRpcRequest(hostUrl,apiPath,app,model,service,tag,args,context, new CloudEdgeProxy().getSuperUserToken());
            // 设置超时时间为30秒
            OkHttpClient clientWithTimeout = client.newBuilder()
                    .connectTimeout(MapUtils.getInteger(context,Constants.KEY_CONNECT_TIMEOUT,Constants.TIMEOUT_SECOND), TimeUnit.SECONDS)
                    .readTimeout(MapUtils.getInteger(context,Constants.KEY_CONNECT_TIMEOUT,Constants.TIMEOUT_SECOND), TimeUnit.SECONDS)
                    .build();

            // 发送请求并获取响应
            Response response = clientWithTimeout.newCall(httpRequest).execute();
            String resultText = response.body().string();
            int code = response.code();
            response.close();
            if (200 != code) {
                // 解析响应
                log.warn("请求服务错误 post {},request: {}, code: {}, body: {}", String.format("%s%s",hostUrl,apiPath),httpRequest.body(), code, resultText);
                throw new Exception(getErrorMessage(resultText,app,model,service));
            }
            return resultText;
        } catch (Exception e) {
            log.error("建立服务连接错误！",e);
            throw new RuntimeException(e.getMessage());
        }
    }

    /**
     * 异步调用调用服务
     * @param hostUrl 服务地址
     * @param apiPath 服务路径
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @param tag 服务版本
     * @param args 请求参数
     * @param context 请求上下文
     * @param successConsumer 成功回调
     */
    public static void callAsyncApi(final String hostUrl,final String apiPath,final String app,final String model,final String service, String tag,JSONObject args,Map<String,Object> context,Map<String,Object> headers,Consumer<String> successConsumer) {
        try {
            Request httpRequest = buildJsonRpcRequest(hostUrl,apiPath,app,model,service,tag,args,context,headers);
            Call asyncCall = client.newBuilder()
                    .callTimeout(MapUtils.getInteger(context,Constants.KEY_CONNECT_TIMEOUT,Constants.TIMEOUT_MINUTES), TimeUnit.SECONDS)
                    .build().newCall(httpRequest);
            asyncCall.enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    log.warn("请求[{}][{}][{}]服务错误！原因：{}",app,model,service,e.getMessage());
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if(response.code() == 200) {
                        log.info("请求服务返回信息如下：{}",response.body().string());
                        successConsumer.accept(response.body().string());
                    } else {
                        log.error("请求服务错误！错误信息：{}",response.body().string());
                    }
                }
            });
        } catch (Exception e) {
            log.error("建立服务连接错误！",e);
        }
    }

    /**
     * 返回流处理的调用服务
     * @param hostUrl 服务地址
     * @param apiPath 服务路径
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @param tag 服务版本
     * @param args 请求参数
     * @param context 请求上下文
     * @param consumer 流处理
     */
    public static void callApiStream(String hostUrl, String apiPath, String app, String model, String service, String tag, JSONObject args, Map<String,Object> context, Consumer<InputStream> consumer) {
        Request httpRequest = buildJsonRpcRequest(hostUrl,apiPath,app,model,service,tag,args,context);
        // 设置超时时间为30秒
        OkHttpClient clientWithTimeout = client.newBuilder().build();
        try (Response response = clientWithTimeout.newCall(httpRequest).execute()) {;
            int code = response.code();
            if (200 != code) {
                // 解析响应
                log.warn("请求服务错误 post {},request: {}, code: {}", String.format("%s%s",hostUrl,apiPath),httpRequest.body(), code);
                throw new Exception(getErrorMessage(response.body().string(), app,model,service));
            }
            consumer.accept(response.body().byteStream());
        } catch (Exception e) {
            log.error("请求服务错误！",e);
            throw new RuntimeException(e.getMessage());
        }
    }


    /**
     * 调用服务简单版本
     * @param hostUrl 服务地址
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @param tag 服务版本
     * @param args 请求参数
     * @param context 请求上下文
     * @return 响应内容
     */
    public static JSONObject callService(String hostUrl, String app, String model, String service, String tag, JSONObject args, Map<String,Object> context) {
        if(null == app  || null == model || null == service) {
            throw new IllegalArgumentException("app or model or service is null");
        }
        String resultText = callApi(
                hostUrl,
                Constants.SERVICE_PATH,
                app,
                model,
                service,
                Optional.ofNullable(tag).orElse("master"),
                args,
                context
        );
        if(JsonConvert.isJsonObject(resultText)) {
            JSONObject result = JSONObject.parseObject(resultText);
            if (null == result.get("error")) {
                return result;
            }
            if(StringUtils.isNotEmpty(result.getJSONObject("error").getString("message"))) {
                throw new RuntimeException(result.getJSONObject("error").getString("message"));
            }
        }
        throw new RuntimeException(resultText);
    }

    /**
     * 调用服务,回调字符串版本
     * @param hostUrl 服务地址
     * @param apiPath 服务路径
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @param tag 服务版本
     * @param args 请求参数
     * @param context 请求上下文
     * @param headers 请求头
     * @param consumer 回调字符串
     */
    public static void callApiString(String hostUrl, String apiPath, String app, String model, String service, String tag, JSONObject args, Map<String,Object> context, Map<String,Object> headers, Consumer<String> consumer) {
        Request httpRequest = buildJsonRpcRequest(hostUrl,apiPath,app,model,service,tag,args,context,headers);
        // 设置超时时间为30分钟，确保能够正确执行
        OkHttpClient clientWithTimeout = client.newBuilder()
                .connectTimeout(MapUtils.getInteger(context,Constants.KEY_CONNECT_TIMEOUT,Constants.TIMEOUT_SECOND), TimeUnit.SECONDS)
                .readTimeout(MapUtils.getInteger(context,Constants.KEY_CONNECT_TIMEOUT,Constants.TIMEOUT_SECOND), TimeUnit.SECONDS).build();
        try (Response response = clientWithTimeout.newCall(httpRequest).execute()) {
            int code = response.code();
            if (200 != code) {
                // 解析响应
                log.warn("请求服务错误 post {},request: {}, code: {}", String.format("%s%s",hostUrl,apiPath),httpRequest.body(), code);
                throw new Exception(getErrorMessage(response.body().string(),app,model,service));
            }
            consumer.accept(response.body().string());
        } catch (Exception e) {
            log.error("请求服务错误！",e);
            throw new RuntimeException(e.getMessage());
        }
    }

    /**
     * 连接检查
     * @param hostUrl 服务地址
     * @return 是否连接成功
     */
    public static boolean checkHealth(String hostUrl) {
        Request request = buildJsonRpcRequest(hostUrl, Constants.SERVICE_PATH, "iidp-cloud-edge", "ops_cloud_registration", "pub_checkHealth", "master", new JSONObject(), new HashMap<>());
        try {
            //这个连接500毫秒内没有响应就应该连接不成功了。否则实在太慢了。
            OkHttpUtil.postByRetry(hostUrl, request, Constants.CONNECT_TIMEOUT_MILLISECOND);
        } catch (Exception e) {
            log.warn("{}不能成功连接.", hostUrl);
            return false;
        }
        return true;
    }

    /**
     * 获取错误信息
     * @param resultText 响应内容
     * @param app 应用名
     * @param model 模型名
     * @param service 服务名
     * @return 错误信息
     */
    public static String getErrorMessage(String resultText,String app,String model,String service) {
        String errorMessage = String.format("请求[%s.%s.%s]服务错误！",app,model,service);
        if(JsonConvert.isJsonObject(resultText)) {
            JSONObject resultJson = JSONObject.parseObject(resultText);
            if(!Objects.isNull(resultJson.getJSONObject("error"))) {
                errorMessage = String.format("%s 错误信息：%s",errorMessage,resultJson.getJSONObject("error").getString("message"));
            }
        }
        return errorMessage;
    }

    /**
     * 获取ListMap数据
     * @param response 响应内容
     * @return 数据
     */
    public static List<Map<String,Object>> getListMapData(JSONObject response) {
        List<Map<String,Object>> list = new ArrayList<>();
        JSONObject result = Optional.ofNullable(response).orElse(new JSONObject()).getJSONObject(Constants.KEY_RESULT);
        JSONArray data = Optional.ofNullable(result).orElse(new JSONObject()).getJSONArray(Constants.KEY_DATA);
        if(null != data && !data.isEmpty()) {
            for (int i = 0; i < data.size(); i++) {
                Map<String, Object> map = data.getJSONObject(i).getInnerMap();
                list.add(map);
            }
        }
        return list;
    }

    /**
     * 获取Map数据
     * @param response 响应内容
     * @return 数据
     */
    public static Map<String,Object> getMapData(JSONObject response) {
        JSONObject result = Optional.ofNullable(response).orElse(new JSONObject()).getJSONObject(Constants.KEY_RESULT);
        return Optional.ofNullable(result).orElse(new JSONObject()).getJSONObject(Constants.KEY_DATA);
    }

    /**
     * 获取列表字符串数据
     * @param response 响应内容
     * @return 数据
     */
    public static List<String> getListStringData(JSONObject response) {
        List<String> list = new ArrayList<>();
        JSONObject result = Optional.ofNullable(response).orElse(new JSONObject()).getJSONObject(Constants.KEY_RESULT);
        JSONArray data = Optional.ofNullable(result).orElse(new JSONObject()).getJSONArray(Constants.KEY_DATA);
        if(null != data && !data.isEmpty()) {
            for (int i = 0; i < data.size(); i++) {
                String recordId = data.getString(i);
                list.add(recordId);
            }
        }
        return list;
    }

    /**
     * 获取字符串数据
     * @param response 响应内容
     * @return 数据
     */
    public static String getStringData(JSONObject response) {
        JSONObject result = Optional.ofNullable(response).orElse(new JSONObject()).getJSONObject(Constants.KEY_RESULT);
        String data = Optional.ofNullable(result).orElse(new JSONObject()).getString(Constants.KEY_DATA);
        return Optional.ofNullable(data).orElse(StringUtils.EMPTY);
    }

    /**
     * 获取逻辑数据
     * @param response 响应内容
     * @return 数据
     */
    public static Boolean getBooleanData(JSONObject response) {
        JSONObject result = Optional.ofNullable(response).orElse(new JSONObject()).getJSONObject(Constants.KEY_RESULT);
        Boolean data = Optional.ofNullable(result).orElse(new JSONObject()).getBoolean(Constants.KEY_DATA);
        return Optional.ofNullable(data).orElse(false);
    }

    /**
     * 获取整形数据
     * @param response 响应内容
     * @return 数据
     */
    public static long getLongData(JSONObject response) {
        JSONObject result = Optional.ofNullable(response).orElse(new JSONObject()).getJSONObject(Constants.KEY_RESULT);
        long data = Optional.ofNullable(result).orElse(new JSONObject()).getLongValue(Constants.KEY_DATA);
        return Optional.ofNullable(data).orElse(0L);
    }



}
