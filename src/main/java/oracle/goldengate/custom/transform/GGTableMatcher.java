package oracle.goldengate.custom.transform;

import oracle.goldengate.datasource.meta.ColumnMetaData;
import oracle.goldengate.datasource.meta.TableMetaData;
import oracle.goldengate.datasource.transform.annotations.Matcher;
import oracle.goldengate.datasource.transform.interfaces.TargetMatcher;

@Matcher(id = "ggTableMatcher", description = "Match all tables and columns for conversion")
public class GGTableMatcher implements TargetMatcher {
    @Override
    public boolean matches(TableMetaData tableMetaData) {
        return tableMetaData != null;
    }

    @Override
    public boolean matches(ColumnMetaData columnMetaData) {
        return columnMetaData != null;
    }
}
