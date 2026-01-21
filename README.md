# 分布式APP
## 版本依赖

引擎 v2.2.0-RELEASE
多租户APP v2.1.1-RELEASE

## 更新列表
### 1.2.1
1. 边端注册申请
2. 云端管理
   * 审核
   * 注销
   * 应用管理
3. 云端应用市场
### 1.3.1
1. 云端应用市场
   * 更新
   * 历史（更新）
### 1.3.2
1. 应用管理
   * 历史（卸载）

## 升级版本，需要进行的操作如下：
1. 更改主pom文件中的版本号
```xml
    <properties>
        <app.release.version>1.3.2</app.release.version>
    </properties>
```

2. 修正各个模块中的app.json
```json
{
   "version": "1.3.2"
}
```

3. 修正apps/apps.json
```json
{
   "apps": {
      "SDK": [
         "iidp-cloud-edge-v1.3.2-SNAPSHOT.jar"
      ]
   }
}
```
