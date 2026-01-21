package com.sie.snest.cloudedge.utils;


import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.Data;
import org.apache.avro.LogicalTypes;
import org.apache.avro.Schema;
import org.apache.avro.SchemaBuilder;
import org.apache.avro.data.TimeConversions;
import org.apache.avro.file.CodecFactory;
import org.apache.avro.file.DataFileReader;
import org.apache.avro.file.DataFileWriter;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;
import org.apache.avro.util.Utf8;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * AvroUtil工具类
 *
 * @author admin
 */
@Data
public class AvroUtil {
    /**
     * 每个Avro文件的最大记录数
     */
    private static final int MAX_RECORDS_PER_FILE = 10000;
    private static final Logger log = LoggerFactory.getLogger(AvroUtil.class);

    private DataFileWriter<GenericRecord> dataFileWriter = null;

    private int recordCount = 0;

    private int fileIndex = 0;

    private final Schema schema;

    public AvroUtil(Schema schema) {
        this.schema = schema;
    }


    /**
     * 根据模型信息生成Avro Schema
     *
     * @param properties meta_model_property模型查询回来的信息
     * @return Avro Schema
     */
    public static Schema generateSchemaFromProperties(List<Map<String, Object>> properties) {
        // 属性的每一个对象都包含这model_name，所以直接拿第一个即可
        String modelName = (String) properties.get(0).get("model_name");

        SchemaBuilder.FieldAssembler<Schema> fieldAssembler = SchemaBuilder
                .record(modelName)
                .fields();

        for (Map<String, Object> property : properties) {
            String name = (String) property.get("name");
            String dataType = (String) property.get("data_type");

            Schema fieldSchema = getSchemaForType(dataType);
            if (null != fieldSchema) {
                fieldAssembler = fieldAssembler.name(name).type(fieldSchema).noDefault();
            }
        }

        return fieldAssembler.endRecord();
    }

    public static Schema generateSchemaFromProperties(String modelName, List<Map<String, Object>> properties,Map<String,Object> row) {
        // 属性的每一个对象都包含这model_name，所以直接拿第一个即可
        SchemaBuilder.FieldAssembler<Schema> fieldAssembler = SchemaBuilder
                .record(modelName)
                .fields();
        for (Map<String, Object> property : properties) {
            String name = MapUtils.getString(property, "name");
            String dataType = MapUtils.getString(property, "dataType");
            Object value = row.get(name);
            boolean inferSchema = inferSchemaForType(fieldAssembler,name,value);
            if(!inferSchema) {
                handleDataType(fieldAssembler,property);
            }
            //如果dataType为BigDecimal，单独处理生成Schema
//            Schema fieldSchema;
//            if (Constants.BIGDECIMAL.equals(dataType)) {
//                int length = (Integer) property.getOrDefault("length", 10);
//                int scale = (Integer) property.getOrDefault("scale", 2);
//                fieldSchema = getSchemaForBigDecimalType(length, scale);
//            } else {
//                fieldSchema = getSchemaForType(dataType);
//            }
//            if (null != fieldSchema) {
//                fieldAssembler = fieldAssembler.name(name).type(fieldSchema).noDefault();
//            }
        }

        return fieldAssembler.endRecord();
    }
    public static void handleDataType(SchemaBuilder.FieldAssembler<Schema> fieldAssembler, Map<String, Object> property) {
        String name = MapUtils.getString(property, "name");
        String dataType = MapUtils.getString(property, "dataType");
        switch (dataType) {
            case "Integer":
                fieldAssembler.name(name).type().nullable().intType().noDefault();
                break;
            case "Long":
                fieldAssembler.name(name).type().nullable().longType().noDefault();
                break;
            case "Float":
                fieldAssembler.name(name).type().nullable().floatType().noDefault();
                break;
            case "Double":
                fieldAssembler.name(name).type().nullable().doubleType().noDefault();
                break;
            case "Boolean":
                fieldAssembler.name(name).type().nullable().booleanType().noDefault();
                break;
            case "Date":
                fieldAssembler.name(name).type().unionOf()
                        .nullType()
                        .and().type(LogicalTypes.date().addToSchema(Schema.create(Schema.Type.INT)))
                        .endUnion().noDefault();
                break;
            case "Time":
                fieldAssembler.name(name).type().unionOf()
                        .nullType()
                        .and().type(LogicalTypes.timeMillis().addToSchema(Schema.create(Schema.Type.INT)))
                        .endUnion().noDefault();
                break;
            case "DateTime":
                fieldAssembler.name(name).type().unionOf()
                        .nullType()
                        .and().type(LogicalTypes.timestampMillis().addToSchema(Schema.create(Schema.Type.LONG)))
                        .endUnion().noDefault();
                break;
            case "BigDecimal":
                fieldAssembler.name(name).type(LogicalTypes.decimal(10, 2).addToSchema(Schema.create(Schema.Type.BYTES))).noDefault();
                break;
            case "OneToMany":
            case "ManyToMany":
                break;
            default:
                fieldAssembler.name(name).type().nullable().stringType().noDefault();
                break;
        }
    }

    private static boolean inferSchemaForType(SchemaBuilder.FieldAssembler<Schema> fieldAssembler,String name,Object value) {
        if(Objects.isNull(value)) {
            return false;
        } else if (value instanceof Integer) {
            fieldAssembler.name(name).type().nullable().intType().noDefault();
        } else if (value instanceof Long) {
            fieldAssembler.name(name).type().nullable().longType().noDefault();
        } else if (value instanceof Double) {
            fieldAssembler.name(name).type().nullable().doubleType().noDefault();
        } else if (value instanceof Float) {
            fieldAssembler.name(name).type().nullable().floatType().noDefault();
        } else if (value instanceof String) {
            fieldAssembler.name(name).type().nullable().stringType().noDefault();
        } else if (value instanceof Boolean) {
            fieldAssembler.name(name).type().nullable().booleanType().noDefault();
        } else if (value instanceof LocalDate || value instanceof java.sql.Date ) {
            fieldAssembler.name(name).type().unionOf()
                    .nullType()
                    .and().type(LogicalTypes.date().addToSchema(Schema.create(Schema.Type.INT)))
                    .endUnion().noDefault();
        } else if (value instanceof Date || value instanceof LocalDateTime || value instanceof Timestamp) {
            fieldAssembler.name(name).type().unionOf()
                    .nullType()
                    .and().type(LogicalTypes.timestampMillis().addToSchema(Schema.create(Schema.Type.LONG)))
                    .endUnion().noDefault();
        } else if (value instanceof java.math.BigDecimal) {
            fieldAssembler.name(name).type().unionOf()
                    .nullType()
                    .and().type(LogicalTypes.decimal(12, 2).addToSchema(Schema.create(Schema.Type.BYTES)))
                    .endUnion().noDefault();
        } else {
            return false;
        }
        return true;
    }

    private static String getLogicalTypes(Schema schema,String key) {
        Schema.Field field = schema.getField(key);
        if (field != null) {
            Schema fieldSchema = field.schema();
            // 获取字段的逻辑类型
            if(fieldSchema.getType() == Schema.Type.UNION) {
                List<Schema> types = fieldSchema.getTypes();
                return types.stream().filter(item -> Objects.nonNull(item) && StringUtils.isNotBlank(item.getProp("logicalType")))
                        .map(item -> item.getProp("logicalType")).findFirst().orElse("");
            }
            return fieldSchema.getProp("logicalType");
        }
        return "";
    }

    private static Schema getSchemaForBigDecimalType(int precision, int scale) {
        Schema decimalSchema = Schema.create(Schema.Type.BYTES);
        LogicalTypes.decimal(precision, scale).addToSchema(decimalSchema);
        return decimalSchema;
    }

    /**
     * 简单的数据类型转换，转换为Avro Schema中的数据类型
     *
     * @param dataType 数据类型
     * @return Avro Schema中的数据类型
     */
    private static Schema getSchemaForType(String dataType) {
        switch (dataType) {
            case "Integer":
                return Schema.createUnion(Arrays.asList(
                    Schema.create(Schema.Type.INT),
                    Schema.create(Schema.Type.NULL)
            ));
            case "Long":
                return Schema.createUnion(Arrays.asList(
                        Schema.create(Schema.Type.LONG),
                        Schema.create(Schema.Type.NULL)
                ));
            case "Float":
                return Schema.createUnion(Arrays.asList(
                                Schema.create(Schema.Type.FLOAT),
                                Schema.create(Schema.Type.NULL)
                        ));
            case "Double":
                return Schema.createUnion(Arrays.asList(
                        Schema.create(Schema.Type.DOUBLE),
                        Schema.create(Schema.Type.NULL)
                ));
            case "Boolean":
                return Schema.createUnion(Arrays.asList(
                        Schema.create(Schema.Type.BOOLEAN),
                        Schema.create(Schema.Type.NULL)
                ));
            default:
                return Schema.createUnion(Arrays.asList(
                    Schema.create(Schema.Type.STRING), // 字符串类型
                    Schema.create(Schema.Type.NULL) // null类型
                ));
        }
    }

    /**
     * 序列化数据到Avro文件
     *
     * @param data         数据列表
     * @param baseFilePath Avro文件的基础路径
     * @throws IOException I/O异常
     */
    public void serializeData(List<Map<String, Object>> data, String baseFilePath) throws IOException {
        if (dataFileWriter == null || recordCount >= MAX_RECORDS_PER_FILE) {
            createNewAvroFile(baseFilePath);
        }

        for (Map<String, Object> recordMap : data) {
            GenericRecord record = new GenericData.Record(schema);
            recordMap.forEach(record::put);
            dataFileWriter.append(record);
            recordCount++;
            if (recordCount >= MAX_RECORDS_PER_FILE) {
                dataFileWriter.close();
                createNewAvroFile(baseFilePath);
            }
        }
    }

    /**
     * 关闭最后一个Avro文件
     *
     * @throws IOException
     */
    public void closeAvroFile() throws IOException {
        if (dataFileWriter != null) {
            dataFileWriter.close();
            dataFileWriter = null;
        }
    }

    /**
     * 创建Avro文件
     *
     * @param baseFilePath 基础路径
     * @throws IOException 异常
     */
    private void createNewAvroFile(String baseFilePath) throws IOException {
        if (dataFileWriter != null) {
            dataFileWriter.close();
        }
        String avroFileName = baseFilePath + "_" + (++fileIndex) + ".avro";
        File file = new File(avroFileName);
        GenericDatumWriter<GenericRecord> datumWriter = new GenericDatumWriter<>(schema);
        dataFileWriter = new DataFileWriter<>(datumWriter);
        dataFileWriter.setCodec(CodecFactory.deflateCodec(CodecFactory.DEFAULT_DEFLATE_LEVEL));
        dataFileWriter.create(schema, file);
        recordCount = 0;
    }


    public static void zipAvroFiles(String baseFilePath, int fileCount, String zipFilePath) throws IOException {
        // 创建ZipArchiveOutputStream对象，用于写入ZIP文件
        try (ZipArchiveOutputStream zipOutputStream = new ZipArchiveOutputStream(new FileOutputStream(zipFilePath))) {
            // 遍历文件计数器
            for (int i = 1; i <= fileCount; i++) {
                // 构造avro文件名
                String avroFileName = baseFilePath + "_" + i + ".avro";
                // 创建avro文件对象
                File avroFile = new File(avroFileName);
                // 将avro文件添加到ZIP文件中
                try {
                    zipOutputStream.putArchiveEntry(new ZipArchiveEntry(avroFile, avroFile.getName()));
                    // 创建FileInputStream对象，用于读取avro文件
                    try (FileInputStream inputStream = new FileInputStream(avroFile)) {
                        // 创建缓冲区
                        byte[] buffer = new byte[1024];
                        int len;
                        // 读取avro文件内容，并写入ZIP文件
                        while ((len = inputStream.read(buffer)) > 0) {
                            zipOutputStream.write(buffer, 0, len);
                        }
                    }
                } catch (IOException e) {
                    // 错误处理：记录日志或提示用户
                    e.printStackTrace();
                } finally {
                    // 关闭当前ZIP条目
                    zipOutputStream.closeArchiveEntry();
                }
            }
            // 完成ZIP文件写入
            zipOutputStream.finish();
        }
    }

    /**
     * 在目录下直接生成数据内容
     * @param modelName 模型名称
     * @param dataFilePath 数据文件名称
     * @param propertiesList 元数据
     * @param data 数据内容
     */
    public static void serializeAvroFiles(String dataFilePath, String modelName, List<Map<String,Object>> propertiesList, List<Map<String, Object>> data) {
        if(CollectionUtils.isEmpty(data)) {
            throw new RuntimeException("空数据，不能序列化");
        }
        Map<String,Object> firstRow = data.get(0);
        Schema schema = generateSchemaFromProperties(modelName,propertiesList,firstRow);
        // 注册日期和时间的转换
        GenericData genericData = new GenericData();
        genericData.addLogicalTypeConversion(new TimeConversions.DateConversion());
        genericData.addLogicalTypeConversion(new TimeConversions.TimestampMillisConversion());
        try (DataFileWriter<GenericRecord> dataFileWriter = new DataFileWriter<>(new GenericDatumWriter<>(schema, genericData))) {
            dataFileWriter.create(schema, new File(dataFilePath));
            for (Map<String, Object> recordMap : data) {
                GenericRecord record = new GenericData.Record(schema);
                recordMap.forEach((key,value) -> {
                    if(Objects.nonNull(value)) {
                        //日期的转化
                        if (StringUtils.equals(getLogicalTypes(schema,key),"timestamp-millis")) {
                            // 将 Date 转换为自 Unix epoch 以来的毫秒数
                            //转换为timestamp
                            value = ((java.util.Date) value).getTime();
                        }
                        record.put(key,value);
                    }
                });
                dataFileWriter.append(record);
            }
        } catch (IOException e) {
            log.error("序列化Avro文件失败，原因：{}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public static void zipAvroFiles(String zipFilePath,List<String> avroFilePaths) {
        try (ZipArchiveOutputStream zipOutputStream = new ZipArchiveOutputStream(Files.newOutputStream(Paths.get(zipFilePath)))) {
            for (String avroFilePath : avroFilePaths) {
                File avroFile = new File(avroFilePath);
                try {
                    zipOutputStream.putArchiveEntry(new ZipArchiveEntry(avroFile, avroFile.getName()));
                    try (FileInputStream inputStream = new FileInputStream(avroFile)) {
                        byte[] buffer = new byte[1024];
                        int len;
                        while ((len = inputStream.read(buffer)) > 0) {
                            zipOutputStream.write(buffer, 0, len);
                        }
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                } finally {
                    zipOutputStream.closeArchiveEntry();
                }
            }
            zipOutputStream.finish();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }




    public static void unzipAndDeserializeAvroFiles(String zipFilePath, String outputFolder, Consumer<Map<String, Object>> databaseOperation) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFilePath))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory() && entry.getName().endsWith(".avro")) {
                    // 解压缩Avro文件到输出文件夹
                    File avroFile = new File(outputFolder, entry.getName());
                    try (FileOutputStream fos = new FileOutputStream(avroFile)) {
                        byte[] buffer = new byte[1024];
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }

                    // 反序列化Avro文件
                    DatumReader<GenericRecord> datumReader = new GenericDatumReader<>();
                    try (DataFileReader<GenericRecord> dataFileReader = new DataFileReader<>(avroFile, datumReader)) {
                        while (dataFileReader.hasNext()) {
                            GenericRecord record = dataFileReader.next();
                            // 将record转换为Map结构
                            Map<String, Object> recordMap = convertRecordToMap(record);
                            // 调用数据库操作的Consumer
                            databaseOperation.accept(recordMap);
                        }
                    }
                }
            }
        }
    }

    /**
     * 根据文件和路径，进行文件的解压缩，输出文件的路径
     * @param zipFilePath 要锁文件
     * @param outputFolder 输出文件夹
     */
    public static void unzipAvroFiles(String zipFilePath, String outputFolder) {
        File zipFile = new File(outputFolder,zipFilePath);
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipFile.toPath()))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory() && entry.getName().endsWith(".avro")) {
                    // 解压缩Avro文件到输出文件夹
                    File avroFile = new File(outputFolder, entry.getName());
                    try (FileOutputStream fos = new FileOutputStream(avroFile)) {
                        byte[] buffer = new byte[1024];
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    /**
     * 反序列话操作，并提供每条数据库的入库接口
     * @param avroFilePath avro 文件路径
     * @param databaseOperation 数据库操作回调
     */
    public static void deserializeAvroFiles(String avroFilePath, Consumer<Map<String, Object>> databaseOperation) {
        GenericData genericData = new GenericData();
        // 注册日期和时间的转换
        genericData.addLogicalTypeConversion(new TimeConversions.DateConversion());
        genericData.addLogicalTypeConversion(new TimeConversions.TimestampMillisConversion());
        DatumReader<GenericRecord> datumReader = new GenericDatumReader<>(null, null, genericData);
        File avroFile = new File(avroFilePath);
        try (DataFileReader<GenericRecord> dataFileReader = new DataFileReader<>(avroFile, datumReader)) {
            while (dataFileReader.hasNext()) {
                GenericRecord record = dataFileReader.next();
                // 将record转换为Map结构
                Map<String, Object> recordMap = convertRecordToMap(record);
                // 调用数据库操作的Consumer
                databaseOperation.accept(recordMap);
            }
        } catch (Exception e) {
            log.error("反序列化Avro文件失败", e);
            throw new RuntimeException(e);
        }
    }


    /**
     * 将GenericRecord转换为Map结构
     *
     * @param record GenericRecord对象
     * @return Map结构
     */
    private static Map<String, Object> convertRecordToMap(GenericRecord record) {
        // 创建一个Map对象
        Map<String, Object> result = new HashMap<>();
        Schema schema = record.getSchema();
        // 遍历record的Schema字段
        for (Schema.Field field : schema.getFields()) {
            // 获取字段名
            String fieldName = field.name();
            // 获取字段值
            Object fieldValue = record.get(fieldName);
//            if(StringUtils.equals(getLogicalTypes(schema,fieldName),"timestamp-millis")) {
//                fieldValue = new Date((long)fieldValue);
//            }
            // 如果字段值是GenericRecord类型，则递归调用convertRecordToMap方法
            if (fieldValue instanceof GenericRecord) {
                result.put(fieldName, convertRecordToMap((GenericRecord) fieldValue));
            }
            // 如果字段值是List类型
            else if (fieldValue instanceof List) {
                // 创建一个List对象
                List<Object> list = new ArrayList<>();
                // 遍历List
                for (Object item : (List<?>) fieldValue) {
                    // 如果List中的元素是GenericRecord类型，则递归调用convertRecordToMap方法
                    if (item instanceof GenericRecord) {
                        list.add(convertRecordToMap((GenericRecord) item));
                    }
                    // 否则直接添加到List中
                    else {
                        list.add(item);
                    }
                }
                // 将转换后的List添加到Map中
                result.put(fieldName, list);
            }
            else if (fieldValue instanceof Utf8) {
                result.put(fieldName, ((Utf8)fieldValue).toString());
            }
            // 否则直接添加到Map中
            else {
                result.put(fieldName, fieldValue);
            }
        }
        // 返回转换后的Map
        return result;
    }

    public static List<Map<String, Object>> jsonArrayToListMap(JSONArray jsonArray) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject jsonObject = jsonArray.getJSONObject(i);
            Map<String, Object> map = new HashMap<>();
            for (String key : jsonObject.keySet()) {
                map.put(key, jsonObject.get(key));
            }
            list.add(map);
        }
        return list;
    }

    public static boolean hasRecords(String filePath) {
        File file = new File(filePath);
        // 确保文件存在
        if (!file.exists()) {
            return false;
        }

        try (DataFileReader<GenericRecord> dataFileReader = new DataFileReader<>(file, new GenericDatumReader<>())) {
            // 检查是否有下一个记录，如果有，返回 true
            if (dataFileReader.hasNext()) {
                return true; // 文件中至少有一条记录
            }
        } catch (IOException e) {
            return false;
        }

        return false; // 没有记录或无法读取文件
    }
}

