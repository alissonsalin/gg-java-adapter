package com.gg.adapter.integration;

import com.gg.adapter.GGAdapterHandler;
import com.gg.adapter.format.TransformationFormatterAdapter;
import com.gg.adapter.transform.ColumnValue;
import com.gg.adapter.transform.TransformedRecord;
import org.junit.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import oracle.goldengate.datasource.DsColumn;
import oracle.goldengate.datasource.DsColumnAfterValue;
import oracle.goldengate.datasource.DsColumnComposite;
import oracle.goldengate.datasource.DsOperation;
import oracle.goldengate.datasource.DsRecord;
import oracle.goldengate.datasource.TxState;
import oracle.goldengate.datasource.meta.ColumnDataType;
import oracle.goldengate.datasource.meta.ColumnMetaData;
import oracle.goldengate.datasource.meta.DataTypes;
import oracle.goldengate.datasource.meta.TableMetaData;
import oracle.goldengate.datasource.meta.TableName;
import oracle.goldengate.util.DateString;

/**
 * Integration-style test that consumes a real logdump after-image hex snippet,
 * decodes row values, and runs the existing transformation pipeline.
 */
public class TrailHexTransformationIntegrationTest {

    private static final String TABLE_NAME = "employeeAccumulatorAllDetails_72bb02466cd542efbe2f20383273b1af";
    private static final String SCHEMA_NAME = "mysql10";

    // Exactly the bytes provided by the user (partial snippet).
    private static final String AFTER_IMAGE_HEX_DUMP =
        "0000 1400 0000 1000 656d 702d 6364 632d 7465 7374 | ........emp-cdc-test\n" +
        "2d30 3034 0100 0e00 0000 0a00 6164 6d69 6e5f 7573 | -004........admin_us\n" +
        "6572 0200 1100 0000 0d00 7265 7669 6577 6572 5f75 | er........reviewer_u\n" +
        "7365 7203 0015 0000 0032 3032 362d 3036 2d31 3320 | ser......2026-06-13\n" +
        "3130 3a30 303a 3030 0400 1500 0000 3230 3236 2d30 | 10:00:00......2026-0\n" +
        "362d 3133 2031 353a 3330 3a30 3005 000e 0000 000a | 6-13 15:30:00.......\n" +
        "0043 4c49 454e 545f 3132 3306 000e 0000 000a 0050 | .CLIENT_123........P";

    private static final List<String> COLUMN_BY_INDEX = Arrays.asList(
        "_id",
        "systemData.CreatedBy",
        "systemData.LastModifiedBy",
        "systemData.DateCreated",
        "systemData.LastModified",
        "systemData.ClientID",
        "systemData.Context",
        "systemData.ActorAuditld",
        "systemData.Transactionld",
        "systemData.DeletedBy",
        "record_effective_start_date",
        "record_effective_end_date",
        "codeKey6d11",
        "codeValue",
        "amountValueColumn",
        "statusFlag",
        "descriptionField",
        "transactionReference",
        "departmentCode",
        "employeeLevel",
        "salaryAmount",
        "bonusPercentage",
        "startDate",
        "endDate",
        "reviewNotes",
        "performanceScore",
        "approvalStatus",
        "metadata"
    );

    public static void main(String[] args) throws Exception {
        new TrailHexTransformationIntegrationTest().shouldParseHexSnippetAndRunExistingTransformations();
    }

    @Test
    public void shouldParseHexSnippetAndRunExistingTransformations() throws Exception {
        runTimedFlow("warmup", false);
        runTimedFlow("postWarmup-1", true);
        runTimedFlow("postWarmup-2", true);
    }

    private static void printComparison(String label, String expected, String actual) {
        System.out.println(label + " expected=" + expected + " actual=" + actual + " match=" + expected.equals(actual));
    }

    private static void printContains(String label, String text, String needle) {
        System.out.println(label + " contains=" + text.contains(needle) + " needle=" + needle);
    }

    private static void runTimedFlow(String label, boolean printOutput) throws Exception {
        long decodeStart = System.nanoTime();
        Map<String, ColumnValue> afterImage = decodeAfterImage(AFTER_IMAGE_HEX_DUMP);
        long decodeElapsed = System.nanoTime() - decodeStart;

        long buildStart = System.nanoTime();
        DsOperation op = buildRealOperation(afterImage);
        long buildElapsed = System.nanoTime() - buildStart;

        GGAdapterHandler handler = new GGAdapterHandler();
        handler.init();
        long transformElapsed;
        try {
            long transformStart = System.nanoTime();
            TransformedRecord transformed = handler.operationAdded(op);
            transformElapsed = System.nanoTime() - transformStart;

            if (printOutput) {
                printComparison("transformedTableName", "gh_employeeAccumulatorAllDetails_7", transformed.getTransformedTableName());
                printComparison("transformed._id", "emp-cdc-test-004", String.valueOf(transformed.getAfterImage().get("_id").getValue()));
            }
        } finally {
            handler.destroy();
        }

        TransformationFormatterAdapter formatter = new TransformationFormatterAdapter();
        formatter.init();
        long formatElapsed;
        String json;
        try {
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);

            long formatStart = System.nanoTime();
            formatter.formatOp(op, pw);
            formatElapsed = System.nanoTime() - formatStart;

            pw.flush();
            json = sw.toString();

            if (printOutput) {
                printContains("json has type", json, "\"type\":\"OPERATION\"");
                printContains("json has transformedTableName", json, "\"transformedTableName\":\"gh_employeeAccumulatorAllDetails_7\"");
                printContains("json has _id", json, "\"_id\":\"emp-cdc-test-004\"");
                printContains("json has systemData.CreatedBy", json, "\"systemData.CreatedBy\":\"admin_user\"");
                System.out.println("JSON output: " + json);
            }
        } finally {
            formatter.destroy();
        }

        System.out.println(label + " decodeAfterImage nanos=" + decodeElapsed);
        System.out.println(label + " buildRealOperation nanos=" + buildElapsed);
        System.out.println(label + " handler.operationAdded nanos=" + transformElapsed);
        System.out.println(label + " formatter.formatOp nanos=" + formatElapsed);
        long totalElapsed = decodeElapsed + buildElapsed + transformElapsed + formatElapsed;
        System.out.println(label + " total nanos=" + totalElapsed + " total millis=" + (totalElapsed / 1_000_000.0d));
    }

    private static DsOperation buildRealOperation(Map<String, ColumnValue> afterImage) {
        List<ColumnMetaData> columnMetaData = new ArrayList<ColumnMetaData>();
        List<DsColumn> columns = new ArrayList<DsColumn>();

        int index = 0;
        for (Map.Entry<String, ColumnValue> entry : afterImage.entrySet()) {
            String columnName = entry.getKey();
            String value = entry.getValue() == null || entry.getValue().getValue() == null
                ? null
                : String.valueOf(entry.getValue().getValue());

            ColumnMetaData meta = new ColumnMetaData(columnName, index);
            ColumnDataType dataType = new ColumnDataType();
            dataType.setDataType(inferDataType(columnName));
            meta.setColumnDataType(dataType);
            columnMetaData.add(meta);

            columns.add(new DsColumnComposite(new DsColumnAfterValue(value)));
            index++;
        }

        TableName tableName = new TableName(TABLE_NAME);
        TableMetaData tableMetaData = new TableMetaData(tableName, columnMetaData);
        DsRecord record = new DsRecord(columns);

        return new DsOperation(
            tableName,
            tableMetaData,
            DsOperation.OpType.DO_INSERT,
            new DateString(Instant.now()),
            0L,
            0L,
            record,
            TxState.WHOLE
        );
    }

    private static DataTypes inferDataType(String columnName) {
        if (columnName == null) {
            return DataTypes.T_Character;
        }
        String lower = columnName.toLowerCase();
        if (lower.contains("date") || lower.contains("modified")) {
            return DataTypes.T_DateTime;
        }
        if (lower.contains("amount") || lower.contains("salary") || lower.contains("bonus") || lower.contains("score")) {
            return DataTypes.T_FixedPoint;
        }
        if (lower.contains("flag")) {
            return DataTypes.T_Binary;
        }
        return DataTypes.T_Character;
    }

    private static String stringValue(Map<String, ColumnValue> image, String column) {
        ColumnValue value = image.get(column);
        return value == null || value.getValue() == null ? null : String.valueOf(value.getValue());
    }

    private static Map<String, ColumnValue> decodeAfterImage(String dump) {
        byte[] bytes = extractBytes(dump);
        Map<String, ColumnValue> out = new LinkedHashMap<String, ColumnValue>();

        int pos = 0;
        while (pos + 4 <= bytes.length) {
            int columnIndex = u16le(bytes, pos);
            int segmentLen = u16le(bytes, pos + 2);
            pos += 4;

            if (segmentLen <= 0 || pos + segmentLen > bytes.length) {
                break; // trailing/incomplete snippet
            }
            if (segmentLen < 4) {
                pos += segmentLen;
                continue;
            }

            int valueLen = u16le(bytes, pos + 2);
            int valueOffset = pos + 4;
            int maxReadable = segmentLen - 4;
            int safeValueLen = Math.min(valueLen, maxReadable);
            if (safeValueLen < 0) {
                safeValueLen = 0;
            }

            String value = new String(bytes, valueOffset, safeValueLen, StandardCharsets.UTF_8);
            String column = columnName(columnIndex);
            out.put(column, new ColumnValue(value, inferJdbcType(column)));

            pos += segmentLen;
        }

        return out;
    }

    private static int inferJdbcType(String column) {
        if (column.contains("Date") || column.contains("date") || column.contains("Modified")) {
            return Types.TIMESTAMP;
        }
        return Types.VARCHAR;
    }

    private static String columnName(int index) {
        if (index >= 0 && index < COLUMN_BY_INDEX.size()) {
            return COLUMN_BY_INDEX.get(index);
        }
        return "col_" + index;
    }

    private static byte[] extractBytes(String dump) {
        List<Byte> out = new ArrayList<Byte>();
        String[] lines = dump.split("\\r?\\n");
        for (String line : lines) {
            String left = line;
            int pipeIdx = line.indexOf('|');
            if (pipeIdx >= 0) {
                left = line.substring(0, pipeIdx);
            }

            String[] tokens = left.trim().split("\\s+");
            for (String token : tokens) {
                if (!token.matches("(?i)[0-9a-f]{4}")) {
                    continue;
                }
                out.add((byte) Integer.parseInt(token.substring(0, 2), 16));
                out.add((byte) Integer.parseInt(token.substring(2, 4), 16));
            }
        }

        byte[] bytes = new byte[out.size()];
        for (int i = 0; i < out.size(); i++) {
            bytes[i] = out.get(i);
        }
        return bytes;
    }

    private static int u16le(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8);
    }
}