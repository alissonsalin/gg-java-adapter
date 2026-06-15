package oracle.goldengate.custom.transform;

import oracle.goldengate.datasource.meta.ColumnMetaData;
import oracle.goldengate.datasource.meta.TableMetaData;
import oracle.goldengate.datasource.transform.annotations.Converter;
import oracle.goldengate.datasource.transform.interfaces.DataConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Converter(id = "ggStringTruncator", description = "Truncate string values to 4000 chars")
public class GGStringTruncatingConverter implements DataConverter {
    private static final int STRING_VALUE_MAX_LENGTH = 4000;
    private static final Logger LOG = LoggerFactory.getLogger(GGStringTruncatingConverter.class);

    private static String columnName(ColumnMetaData columnMetaData) {
        return columnMetaData == null ? "<null>" : String.valueOf(columnMetaData.getColumnName());
    }

    @Override
    public String convert(String originalData, TableMetaData tableMetaData, ColumnMetaData columnMetaData) {
        int len = originalData == null ? -1 : originalData.length();
        LOG.info("GG_TRUNCATE_CALL type=string col={} len={}", columnName(columnMetaData), len);
        if (originalData == null || originalData.length() <= STRING_VALUE_MAX_LENGTH) {
            return originalData;
        }

        LOG.info("GG_TRUNCATE_APPLY type=string col={} fromLen={} newLen={}", columnName(columnMetaData), len, STRING_VALUE_MAX_LENGTH);
        return originalData.substring(0, STRING_VALUE_MAX_LENGTH);
    }

    @Override
    public byte[] convert(byte[] originalData, TableMetaData tableMetaData, ColumnMetaData columnMetaData) {
        int len = originalData == null ? -1 : originalData.length;
        LOG.info("GG_TRUNCATE_CALL type=bytes col={} len={}", columnName(columnMetaData), len);
        if (originalData == null || originalData.length <= STRING_VALUE_MAX_LENGTH) {
            return originalData;
        }

        byte[] truncated = new byte[STRING_VALUE_MAX_LENGTH];
        System.arraycopy(originalData, 0, truncated, 0, STRING_VALUE_MAX_LENGTH);
        LOG.info("GG_TRUNCATE_APPLY type=bytes col={} fromLen={} newLen={}", columnName(columnMetaData), len, STRING_VALUE_MAX_LENGTH);
        return truncated;
    }
}
