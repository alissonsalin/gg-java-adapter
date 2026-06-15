package com.gg.adapter.bigdata.transform;

import oracle.goldengate.datasource.meta.ColumnMetaData;
import oracle.goldengate.datasource.meta.TableMetaData;
import oracle.goldengate.datasource.transform.annotations.Converter;
import oracle.goldengate.datasource.transform.interfaces.DataConverter;

/**
 * Truncates string values to the project max length rule (4000 chars).
 */
@Converter(id = "ggStringTruncator", description = "Truncate string values to 4000 chars")
public class GGStringTruncatingConverter implements DataConverter {
    private static final int STRING_VALUE_MAX_LENGTH = 4000;

    private static String columnName(ColumnMetaData columnMetaData) {
        return columnMetaData == null ? "<null>" : String.valueOf(columnMetaData.getColumnName());
    }

    @Override
    public String convert(String originalData, TableMetaData tableMetaData, ColumnMetaData columnMetaData) {
        int len = originalData == null ? -1 : originalData.length();
        System.out.println("GG_TRUNCATE_CALL type=string col=" + columnName(columnMetaData) + " len=" + len);
        if (originalData == null || originalData.length() <= STRING_VALUE_MAX_LENGTH) {
            return originalData;
        }

        System.out.println("GG_TRUNCATE_APPLY type=string col=" + columnName(columnMetaData) + " newLen=" + STRING_VALUE_MAX_LENGTH);
        return originalData.substring(0, STRING_VALUE_MAX_LENGTH);
    }

    @Override
    public byte[] convert(byte[] originalData, TableMetaData tableMetaData, ColumnMetaData columnMetaData) {
        int len = originalData == null ? -1 : originalData.length;
        System.out.println("GG_TRUNCATE_CALL type=bytes col=" + columnName(columnMetaData) + " len=" + len);
        if (originalData == null || originalData.length <= STRING_VALUE_MAX_LENGTH) {
            return originalData;
        }

        byte[] truncated = new byte[STRING_VALUE_MAX_LENGTH];
        System.arraycopy(originalData, 0, truncated, 0, STRING_VALUE_MAX_LENGTH);
        System.out.println("GG_TRUNCATE_APPLY type=bytes col=" + columnName(columnMetaData) + " newLen=" + STRING_VALUE_MAX_LENGTH);
        return truncated;
    }
}
